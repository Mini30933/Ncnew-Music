package com.liuguang.music

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.liuguang.music.data.AppSettings
import com.liuguang.music.data.FolderEntry
import com.liuguang.music.data.LibraryStore
import com.liuguang.music.data.MediaScanner
import com.liuguang.music.data.Playlist
import com.liuguang.music.data.Song
import com.liuguang.music.data.SortOrder
import com.liuguang.music.play.PlayerController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.random.Random

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val store = LibraryStore(app)
    val player = PlayerController(app, viewModelScope)

    private val _songs = MutableStateFlow(store.loadSongs())
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()
    private val _folders = MutableStateFlow(store.loadFolders())
    val folders: StateFlow<List<FolderEntry>> = _folders.asStateFlow()
    private val _playlists = MutableStateFlow(store.loadPlaylists())
    val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()
    private val _favorites = MutableStateFlow(store.loadFavorites())
    val favorites: StateFlow<Set<String>> = _favorites.asStateFlow()
    private val _settings = MutableStateFlow(store.loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()
    private val _playCounts = MutableStateFlow(store.loadPlayCounts())
    val playCounts: StateFlow<Map<String, Int>> = _playCounts.asStateFlow()
    private val _sortOrder = MutableStateFlow(store.loadSort())
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    /** 当前耗时操作提示（扫描进度等），null 表示空闲 */
    private val _busy = MutableStateFlow<String?>(null)
    val busy: StateFlow<String?> = _busy.asStateFlow()

    /** 一次性提示消息 */
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private var artJob: Job? = null
    private var lastRecordedId: String? = null

    init {
        player.connect()
        // 冷启动时恢复上次的播放队列和进度（不自动播放）
        viewModelScope.launch {
            player.state.map { it.connected }.distinctUntilChanged().filter { it }.first()
            restoreQueueIfEmpty()
        }
        // 队列变化后稍作停留再写入本地
        viewModelScope.launch {
            player.state.collectLatest { s ->
                delay(500)
                store.saveQueue(s.queue.map { it.id }, s.currentIndex, s.positionMs)
            }
        }
        // 播放次数统计
        viewModelScope.launch {
            player.state.collect { s ->
                val cur = s.current
                if (s.isPlaying && cur != null && cur.id != lastRecordedId) {
                    lastRecordedId = cur.id
                    val m = _playCounts.value.toMutableMap()
                    m[cur.id] = (m[cur.id] ?: 0) + 1
                    _playCounts.value = m
                    store.savePlayCounts(m)
                }
            }
        }
    }

    private fun restoreQueueIfEmpty() {
        if (player.state.value.queue.isNotEmpty()) return
        val (ids, idx, pos) = store.loadQueue()
        if (ids.isEmpty()) return
        val map = _songs.value.associateBy { it.id }
        val restored = ids.mapNotNull { map[it] }
        if (restored.isEmpty()) return
        val safeIdx = idx.coerceIn(0, ids.size - 1)
        val newIdx = ids.subList(0, safeIdx).count { map[it] != null }.coerceIn(0, restored.size - 1)
        player.playQueue(restored, newIdx, autoPlay = false, startPositionMs = pos)
    }

    /** 仅供自动化测试：直接注入曲库/歌单/文件夹数据（按 id 覆盖，可重复调用），跳过真实文件扫描 */
    @androidx.annotation.VisibleForTesting
    fun seedForTest(
        songs: List<Song> = emptyList(),
        folders: List<FolderEntry> = emptyList(),
        playlists: List<Playlist> = emptyList(),
        favorites: Set<String> = emptySet(),
        counts: Map<String, Int> = emptyMap(),
    ) {
        if (songs.isNotEmpty()) mergeSongs(songs)
        if (folders.isNotEmpty()) {
            val m = LinkedHashMap<String, FolderEntry>(); _folders.value.forEach { m[it.uri] = it }; folders.forEach { m[it.uri] = it }
            _folders.value = m.values.toList(); store.saveFolders(_folders.value)
        }
        if (playlists.isNotEmpty()) {
            val m = LinkedHashMap<String, Playlist>(); _playlists.value.forEach { m[it.id] = it }; playlists.forEach { m[it.id] = it }
            _playlists.value = m.values.toList(); store.savePlaylists(_playlists.value)
        }
        if (favorites.isNotEmpty()) { _favorites.value = _favorites.value + favorites; store.saveFavorites(_favorites.value) }
        if (counts.isNotEmpty()) { _playCounts.value = _playCounts.value + counts; store.savePlayCounts(_playCounts.value) }
    }

    /** 仅供自动化测试：清空全部本地数据与内存状态 */
    @androidx.annotation.VisibleForTesting
    fun resetForTest() {
        store.clearAll()
        _songs.value = emptyList(); _folders.value = emptyList(); _playlists.value = emptyList()
        _favorites.value = emptySet(); _playCounts.value = emptyMap(); _message.value = null; _busy.value = null
    }

    private fun persistSongs(list: List<Song>) {
        _songs.value = list
        store.saveSongs(list)
    }

    /** 合并歌曲；replacePrefix 不为空时先移除该来源（文件夹/媒体库）的旧歌曲，返回真正新增的数量 */
    private fun mergeSongs(newOnes: List<Song>, replacePrefix: String? = null): Int {
        val cur = _songs.value
        val filtered = if (replacePrefix != null) cur.filterNot { it.folderKey.startsWith(replacePrefix) } else cur
        val map = LinkedHashMap<String, Song>()
        filtered.forEach { map[it.id] = it }
        var added = 0
        for (s in newOnes) {
            if (!map.containsKey(s.id)) added++
            map[s.id] = s
        }
        persistSongs(map.values.toList())
        return added
    }

    // ---------------- 导入与扫描 ----------------

    fun importSongs(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _busy.value = "正在导入 ${uris.size} 首歌曲…"
            val list = withContext(Dispatchers.IO) {
                uris.mapNotNull { MediaScanner.readPicked(getApplication(), it) }
            }
            val added = mergeSongs(list)
            _busy.value = null
            _message.value = when {
                list.isEmpty() -> "没有识别到可播放的音频文件"
                added == 0 -> "这些歌曲已经在曲库里了"
                else -> "已导入 $added 首歌曲"
            }
            completeArtInBackground()
        }
    }

    fun addFolder(treeUri: Uri) {
        val application = getApplication<Application>()
        runCatching {
            application.contentResolver.takePersistableUriPermission(treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        viewModelScope.launch {
            _busy.value = "正在读取文件夹…"
            val key = treeUri.toString()
            val name = withContext(Dispatchers.IO) {
                runCatching { DocumentFile.fromTreeUri(application, treeUri)?.name }.getOrNull() ?: "文件夹"
            }
            val entry = FolderEntry(key, name, System.currentTimeMillis())
            _folders.value = _folders.value.filterNot { it.uri == key } + entry
            store.saveFolders(_folders.value)
            _busy.value = "正在扫描「$name」…"
            val list = withContext(Dispatchers.IO) {
                MediaScanner.scanTree(application, treeUri, name) { done, total ->
                    if (total > 0) _busy.value = "正在扫描「$name」 $done/$total"
                }
            }
            mergeSongs(list, replacePrefix = "$key|")
            _busy.value = null
            _message.value = if (list.isEmpty()) "「$name」里没有找到可播放的音频" else "已从「$name」添加 ${list.size} 首歌曲"
            completeArtInBackground()
        }
    }

    fun rescanFolder(entry: FolderEntry) {
        val application = getApplication<Application>()
        viewModelScope.launch {
            _busy.value = "正在重新扫描「${entry.name}」…"
            val list = withContext(Dispatchers.IO) {
                MediaScanner.scanTree(application, Uri.parse(entry.uri), entry.name) { done, total ->
                    if (total > 0) _busy.value = "正在重新扫描「${entry.name}」 $done/$total"
                }
            }
            mergeSongs(list, replacePrefix = "${entry.uri}|")
            _busy.value = null
            _message.value = "「${entry.name}」扫描完成，共 ${list.size} 首歌曲"
            completeArtInBackground()
        }
    }

    fun removeFolder(entry: FolderEntry) {
        val application = getApplication<Application>()
        runCatching { application.contentResolver.releasePersistableUriPermission(Uri.parse(entry.uri), Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        _folders.value = _folders.value.filterNot { it.uri == entry.uri }
        store.saveFolders(_folders.value)
        persistSongs(_songs.value.filterNot { it.folderKey.startsWith("${entry.uri}|") })
        _message.value = "已移除「${entry.name}」及其中的歌曲"
    }

    fun scanMediaStore() {
        viewModelScope.launch {
            _busy.value = "正在扫描本机音乐…"
            val list = withContext(Dispatchers.IO) { MediaScanner.scanMediaStore(getApplication()) }
            val added = mergeSongs(list, replacePrefix = "mediastore|")
            _busy.value = null
            _message.value = if (list.isEmpty()) "本机媒体库里没有找到音乐" else "找到 ${list.size} 首本机音乐（新增 $added 首）"
            completeArtInBackground()
        }
    }

    /** 后台逐个提取内嵌封面，提取到一张就马上刷新界面 */
    private fun completeArtInBackground() {
        if (artJob?.isActive == true) return
        artJob = viewModelScope.launch(Dispatchers.IO) {
            val targets = _songs.value.filter { it.artUri == null || it.artUri.startsWith("content://media/external/audio/albumart") }
            if (targets.isEmpty()) return@launch
            val pending = HashMap<String, String>()
            for (s in targets) {
                if (!isActive) break
                val art = MediaScanner.extractEmbeddedArt(getApplication(), s)
                if (art != null) {
                    pending[s.id] = art
                    if (pending.size >= 3) {
                        flushArt(pending); pending.clear()
                    }
                }
            }
            flushArt(pending)
        }
    }

    private fun flushArt(updates: Map<String, String>) {
        if (updates.isEmpty()) return
        persistSongs(_songs.value.map { s -> updates[s.id]?.let { s.copy(artUri = it) } ?: s })
    }

    // ---------------- 曲库管理 ----------------

    fun removeSong(song: Song) {
        persistSongs(_songs.value.filterNot { it.id == song.id })
        if (song.id in _favorites.value) {
            _favorites.value = _favorites.value - song.id
            store.saveFavorites(_favorites.value)
        }
        _message.value = "已从曲库移除「${song.title}」"
    }

    fun clearLibrary() {
        persistSongs(emptyList())
        _favorites.value = emptySet(); store.saveFavorites(emptySet())
        _folders.value = emptyList(); store.saveFolders(emptyList())
        _playlists.value = emptyList(); store.savePlaylists(emptyList())
        _message.value = "曲库已清空"
    }

    fun setSortOrder(order: SortOrder) {
        _sortOrder.value = order
        store.saveSort(order)
    }

    // ---------------- 收藏 / 歌单 ----------------

    fun toggleFavorite(songId: String) {
        val s = _favorites.value.toMutableSet()
        if (!s.add(songId)) s.remove(songId)
        _favorites.value = s
        store.saveFavorites(s)
    }

    fun createPlaylist(name: String): String? {
        val n = name.trim()
        if (n.isEmpty()) return null
        val pl = Playlist(UUID.randomUUID().toString(), n, emptyList(), System.currentTimeMillis())
        _playlists.value = _playlists.value + pl
        store.savePlaylists(_playlists.value)
        return pl.id
    }

    fun addToPlaylist(playlistId: String, songId: String) {
        var found = false
        _playlists.value = _playlists.value.map { pl ->
            if (pl.id == playlistId) {
                found = true
                if (songId in pl.songIds) pl else pl.copy(songIds = pl.songIds + songId)
            } else pl
        }
        store.savePlaylists(_playlists.value)
        val name = _playlists.value.firstOrNull { it.id == playlistId }?.name ?: ""
        _message.value = if (found) "已添加到「$name」" else "歌单不存在"
    }

    fun removeFromPlaylist(playlistId: String, songId: String) {
        _playlists.value = _playlists.value.map { pl ->
            if (pl.id == playlistId) pl.copy(songIds = pl.songIds - songId) else pl
        }
        store.savePlaylists(_playlists.value)
    }

    fun renamePlaylist(playlistId: String, name: String) {
        val n = name.trim()
        if (n.isEmpty()) return
        _playlists.value = _playlists.value.map { if (it.id == playlistId) it.copy(name = n) else it }
        store.savePlaylists(_playlists.value)
    }

    fun deletePlaylist(playlistId: String) {
        _playlists.value = _playlists.value.filterNot { it.id == playlistId }
        store.savePlaylists(_playlists.value)
        _message.value = "歌单已删除"
    }

    // ---------------- 设置 ----------------

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        store.saveSettings(next)
    }

    // ---------------- 播放操作 ----------------

    fun playSong(song: Song, context: List<Song>? = null, shuffle: Boolean = false) {
        val queue = (context ?: _songs.value).ifEmpty { listOf(song) }
        val idx = queue.indexOfFirst { it.id == song.id }.takeIf { it >= 0 } ?: 0
        player.playQueue(queue, idx, shuffle)
    }

    fun playAll(list: List<Song>, shuffle: Boolean = false, startIndex: Int = 0) {
        if (list.isEmpty()) {
            _message.value = "这里还没有歌曲"
            return
        }
        if (shuffle) player.playQueue(list, Random.nextInt(list.size), shuffle = true)
        else player.playQueue(list, startIndex.coerceIn(0, list.size - 1), shuffle = false)
    }

    fun consumeMessage() {
        _message.value = null
    }

    fun toast(msg: String) {
        _message.value = msg
    }
}