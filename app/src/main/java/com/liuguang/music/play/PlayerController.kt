package com.liuguang.music.play

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.liuguang.music.data.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlayerUiState(
    val connected: Boolean = false,
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val sleepEndAt: Long = 0L,
) {
    val current: Song? get() = queue.getOrNull(currentIndex)
}

/** 连接后台播放服务的控制器：对上层暴露可观察的播放状态 */
class PlayerController(private val context: Context, private val scope: CoroutineScope) {
    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private var controller: MediaController? = null
    private var connecting = false
    private var ticker: Job? = null
    private var sleepDeadline = 0L
    private var pendingPlay: PendingPlay? = null

    private data class PendingPlay(val songs: List<Song>, val index: Int, val shuffle: Boolean, val autoPlay: Boolean, val positionMs: Long)

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            sync(player)
        }
    }

    fun connect() {
        if (controller != null || connecting) return
        // Robolectric 单元测试环境里没有真实的媒体服务，跳过绑定避免测试挂起
        if (android.os.Build.FINGERPRINT.startsWith("robolectric")) return
        connecting = true
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            try {
                val c = future.get()
                controller = c
                connecting = false
                c.addListener(listener)
                sync(c)
                pendingPlay?.let { p ->
                    pendingPlay = null
                    playQueue(p.songs, p.index, p.shuffle, p.autoPlay, p.positionMs)
                }
                startTicker()
            } catch (e: Exception) {
                connecting = false
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun toMediaItem(song: Song): MediaItem = MediaItem.Builder()
        .setMediaId(song.id)
        .setUri(song.uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(song.title)
                .setArtist(song.artist)
                .setAlbumTitle(song.album)
                .apply { song.artUri?.let { setArtworkUri(Uri.parse(it)) } }
                .setExtras(Bundle().apply { putString(KEY_SONG, song.toJson()) })
                .build()
        )
        .build()

    private fun sync(p: Player) {
        val items = ArrayList<Song>(p.mediaItemCount)
        for (i in 0 until p.mediaItemCount) {
            val s = Song.fromJson(p.getMediaItemAt(i).mediaMetadata.extras?.getString(KEY_SONG))
            if (s != null) items.add(s)
        }
        val idx = if (items.isEmpty()) -1 else p.currentMediaItemIndex.coerceIn(0, items.size - 1)
        val dur = p.duration.takeIf { it > 0 && it != C.TIME_UNSET } ?: items.getOrNull(idx)?.durationMs ?: 0L
        _state.update {
            it.copy(
                connected = true, queue = items, currentIndex = idx,
                isPlaying = p.isPlaying, isBuffering = p.playbackState == Player.STATE_BUFFERING,
                positionMs = p.currentPosition.coerceAtLeast(0), durationMs = dur,
                bufferedMs = p.bufferedPosition, shuffle = p.shuffleModeEnabled, repeatMode = p.repeatMode,
                sleepEndAt = sleepDeadline,
            )
        }
    }

    private fun startTicker() {
        if (ticker != null) return
        ticker = scope.launch {
            while (isActive) {
                delay(200)
                val c = controller ?: continue
                if (sleepDeadline > 0 && SystemClock.elapsedRealtime() >= sleepDeadline) {
                    sleepDeadline = 0L
                    c.pause()
                    _state.update { it.copy(sleepEndAt = 0L) }
                }
                if (c.isPlaying) {
                    val d = c.duration.takeIf { it > 0 && it != C.TIME_UNSET } ?: _state.value.durationMs
                    _state.update {
                        it.copy(
                            positionMs = c.currentPosition.coerceIn(0, maxOf(0, d)), durationMs = d,
                            bufferedMs = c.bufferedPosition, sleepEndAt = sleepDeadline,
                        )
                    }
                } else if (_state.value.sleepEndAt != sleepDeadline) {
                    _state.update { it.copy(sleepEndAt = sleepDeadline) }
                }
            }
        }
    }

    fun playQueue(songs: List<Song>, startIndex: Int = 0, shuffle: Boolean = false, autoPlay: Boolean = true, startPositionMs: Long = 0L) {
        if (songs.isEmpty()) return
        val c = controller
        if (c == null) {
            connect()
            pendingPlay = PendingPlay(songs, startIndex, shuffle, autoPlay, startPositionMs)
            return
        }
        val idx = startIndex.coerceIn(0, songs.size - 1)
        c.setMediaItems(songs.map { toMediaItem(it) }, idx, startPositionMs)
        c.shuffleModeEnabled = shuffle
        c.prepare()
        if (autoPlay) c.play()
        sync(c)
    }

    fun togglePlayPause() {
        val c = controller ?: return
        if (c.isPlaying) {
            c.pause()
        } else {
            if (c.mediaItemCount == 0) return
            if (c.playbackState == Player.STATE_IDLE) c.prepare()
            if (c.playbackState == Player.STATE_ENDED) c.seekTo(0, 0)
            c.play()
        }
    }

    fun play() { controller?.let { if (it.mediaItemCount > 0) { if (it.playbackState == Player.STATE_IDLE) it.prepare(); it.play() } } }
    fun pause() { controller?.pause() }

    fun next() {
        val c = controller ?: return
        if (c.hasNextMediaItem()) c.seekToNextMediaItem() else { c.seekTo(0, 0); c.play() }
    }

    fun previous() {
        val c = controller ?: return
        if (c.currentPosition > 3000L) { c.seekTo(0L); return }
        if (c.hasPreviousMediaItem()) c.seekToPreviousMediaItem() else c.seekTo(0, 0)
    }

    fun seekTo(ms: Long) {
        val c = controller ?: return
        c.seekTo(ms.coerceAtLeast(0))
        _state.update { it.copy(positionMs = ms.coerceAtLeast(0)) }
    }

    fun toggleShuffle() {
        val c = controller ?: return
        c.shuffleModeEnabled = !c.shuffleModeEnabled
        sync(c)
    }

    fun setShuffle(enabled: Boolean) {
        val c = controller ?: return
        c.shuffleModeEnabled = enabled
        sync(c)
    }

    fun cycleRepeat() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        sync(c)
    }

    fun addNext(song: Song) {
        val c = controller ?: return
        val cur = c.currentMediaItemIndex
        val existing = (0 until c.mediaItemCount).indexOfFirst { c.getMediaItemAt(it).mediaId == song.id }
        when {
            existing == cur -> {}
            existing >= 0 -> c.moveMediaItem(existing, (cur + 1).coerceAtMost(c.mediaItemCount - 1))
            else -> c.addMediaItem((cur + 1).coerceIn(0, c.mediaItemCount), toMediaItem(song))
        }
        sync(c)
    }

    fun addToQueueEnd(songs: List<Song>) {
        val c = controller ?: return
        if (songs.isEmpty()) return
        val existingIds = (0 until c.mediaItemCount).map { c.getMediaItemAt(it).mediaId }.toSet()
        val newOnes = songs.filter { it.id !in existingIds }
        if (newOnes.isEmpty()) return
        c.addMediaItems(newOnes.map { toMediaItem(it) })
        sync(c)
    }

    fun jumpTo(index: Int) {
        val c = controller ?: return
        if (index !in 0 until c.mediaItemCount) return
        c.seekToDefaultPosition(index)
        c.play()
    }

    fun removeAt(index: Int) {
        val c = controller ?: return
        if (index !in 0 until c.mediaItemCount) return
        c.removeMediaItem(index)
        sync(c)
    }

    fun setSleepTimer(minutes: Int) {
        sleepDeadline = if (minutes <= 0) 0L else SystemClock.elapsedRealtime() + minutes * 60_000L
        _state.update { it.copy(sleepEndAt = sleepDeadline) }
    }

    companion object {
        const val KEY_SONG = "song_json"
    }
}