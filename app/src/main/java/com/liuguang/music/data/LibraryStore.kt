package com.liuguang.music.data

import android.content.Context
import android.content.SharedPreferences

/** 本地持久化：曲库、文件夹、歌单、收藏、设置、队列、播放次数 */
class LibraryStore(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("liuguang_store", Context.MODE_PRIVATE)

    /** 清空全部本地数据（测试用） */
    fun clearAll() = prefs.edit().clear().apply()

    fun loadSongs(): List<Song> = Song.listFromJson(prefs.getString(K_SONGS, null))
    fun saveSongs(list: List<Song>) = prefs.edit().putString(K_SONGS, Song.listToJson(list)).apply()

    fun loadFolders(): List<FolderEntry> = FolderEntry.listFromJson(prefs.getString(K_FOLDERS, null))
    fun saveFolders(list: List<FolderEntry>) = prefs.edit().putString(K_FOLDERS, FolderEntry.listToJson(list)).apply()

    fun loadPlaylists(): List<Playlist> = Playlist.listFromJson(prefs.getString(K_PLAYLISTS, null))
    fun savePlaylists(list: List<Playlist>) = prefs.edit().putString(K_PLAYLISTS, Playlist.listToJson(list)).apply()

    fun loadFavorites(): Set<String> = prefs.getStringSet(K_FAVORITES, emptySet())?.toSet() ?: emptySet()
    fun saveFavorites(set: Set<String>) = prefs.edit().putStringSet(K_FAVORITES, set).apply()

    fun loadSettings(): AppSettings = AppSettings.fromJson(prefs.getString(K_SETTINGS, null))
    fun saveSettings(s: AppSettings) = prefs.edit().putString(K_SETTINGS, s.toJson()).apply()

    fun loadQueue(): Triple<List<String>, Int, Long> {
        val ids = prefs.getString(K_QUEUE_IDS, "").orEmpty().split("\n").filter { it.isNotBlank() }
        return Triple(ids, prefs.getInt(K_QUEUE_INDEX, 0), prefs.getLong(K_QUEUE_POS, 0L))
    }
    fun saveQueue(ids: List<String>, index: Int, pos: Long) = prefs.edit()
        .putString(K_QUEUE_IDS, ids.joinToString("\n")).putInt(K_QUEUE_INDEX, index).putLong(K_QUEUE_POS, pos).apply()

    fun loadPlayCounts(): Map<String, Int> {
        val raw = prefs.getString(K_PLAY_COUNTS, null) ?: return emptyMap()
        return runCatching {
            val o = org.json.JSONObject(raw)
            o.keys().asSequence().associateWith { o.optInt(it, 0) }
        }.getOrDefault(emptyMap())
    }
    fun savePlayCounts(map: Map<String, Int>) {
        val o = org.json.JSONObject(); map.forEach { (k, v) -> o.put(k, v) }
        prefs.edit().putString(K_PLAY_COUNTS, o.toString()).apply()
    }

    fun loadSort(): SortOrder = runCatching { SortOrder.valueOf(prefs.getString(K_SORT, SortOrder.TITLE.name) ?: "TITLE") }.getOrDefault(SortOrder.TITLE)
    fun saveSort(s: SortOrder) = prefs.edit().putString(K_SORT, s.name).apply()

    fun loadLastOpenedFolder(): String? = prefs.getString(K_LAST_FOLDER, null)
    fun saveLastOpenedFolder(v: String?) = prefs.edit().putString(K_LAST_FOLDER, v).apply()

    companion object {
        private const val K_SONGS = "songs_v1"
        private const val K_FOLDERS = "folders_v1"
        private const val K_PLAYLISTS = "playlists_v1"
        private const val K_FAVORITES = "favorites_v1"
        private const val K_SETTINGS = "settings_v1"
        private const val K_QUEUE_IDS = "queue_ids_v1"
        private const val K_QUEUE_INDEX = "queue_index_v1"
        private const val K_QUEUE_POS = "queue_pos_v1"
        private const val K_PLAY_COUNTS = "play_counts_v1"
        private const val K_SORT = "sort_v1"
        private const val K_LAST_FOLDER = "last_folder_v1"
    }
}