package com.liuguang.music

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.media3.common.Player
import com.liuguang.music.data.AppSettings
import com.liuguang.music.data.FolderEntry
import com.liuguang.music.data.Playlist
import com.liuguang.music.data.Song
import com.liuguang.music.data.SortOrder
import com.liuguang.music.play.PlayerUiState
import com.liuguang.music.ui.Modal
import com.liuguang.music.ui.ModalController
import com.liuguang.music.ui.ModalLayer
import com.liuguang.music.ui.screens.NowPlayingScreen
import com.liuguang.music.ui.theme.LiuguangTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 直接组合渲染播放页与全部弹窗（含深色），输出 PNG 检查显示问题 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OverlayShowcaseTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shotDir: File by lazy {
        File(System.getProperty("shots.dir") ?: "build/test-shots").apply { mkdirs() }
    }

    private fun settle(ms: Long = 1200) {
        compose.mainClock.advanceTimeBy(ms)
        compose.waitForIdle()
    }

    private fun shot(name: String, ms: Long = 1000) {
        settle(ms)
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val w = view.width.coerceAtLeast(1)
        val h = view.height.coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        assertTrue("截图 $name 颜色数过少", pixels.toHashSet().size > 8)
        File(shotDir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun demoSongs(): List<Song> = listOf(
        Song("s1", "content://demo/1", "夜曲", "周杰伦", "十一月的萧邦", 226_000, "Music/周杰伦", "tree/0", dateAdded = 1_700_000_100_000, sizeBytes = 8_100_000, trackNo = 1),
        Song("s2", "content://demo/2", "晴天", "周杰伦", "叶惠美", 269_000, "Music/周杰伦", "tree/0", dateAdded = 1_700_000_090_000, sizeBytes = 9_600_000, trackNo = 2),
        Song("s3", "content://demo/3", "青花瓷", "周杰伦", "我很忙", 239_000, "Music/周杰伦", "tree/0", dateAdded = 1_700_000_080_000, sizeBytes = 8_500_000, trackNo = 3),
        Song("s4", "content://demo/4", "稻香", "周杰伦", "魔杰座", 223_000, "Music/华语", "tree/1", dateAdded = 1_700_000_070_000, sizeBytes = 8_000_000, trackNo = 4),
        Song("s5", "content://demo/5", "夜空中最亮的星", "逃跑计划", "世界", 252_000, "Music/华语", "tree/1", dateAdded = 1_700_000_060_000, sizeBytes = 9_000_000, trackNo = 5),
        Song("s6", "content://demo/6", "这是一首名字特别特别特别长的歌曲用来测试界面会不会溢出或者显示异常", "名字同样非常非常非常长的艺术家", "一张名字也特别长的专辑", 198_000, "Music/下载", "tree/2", dateAdded = 1_700_000_040_000, sizeBytes = 7_000_000, trackNo = 6),
    )

    private fun demoState(songs: List<Song>, lyrics: String? = null): PlayerUiState {
        val q = songs.mapIndexed { i, s -> if (i == 0 && lyrics != null) s.copy(lyricsPath = lyrics) else s }
        return PlayerUiState(
            connected = true, queue = q, currentIndex = 0, isPlaying = true, isBuffering = false,
            positionMs = 83_000, durationMs = 226_000, bufferedMs = 150_000,
            shuffle = false, repeatMode = Player.REPEAT_MODE_ALL, sleepEndAt = 0,
        )
    }

    private fun writeLyrics(): String {
        val f = File(compose.activity.cacheDir, "demo.lrc")
        f.writeText(
            """
            [ti:夜曲]
            [ar:周杰伦]
            [00:00.00]一群嗜血的蚂蚁 被腐肉所吸引
            [00:06.50]我面无表情 看孤独的风景
            [00:13.00]失去你 爱恨开始分明
            [00:19.50]失去你 还有什么事好关心
            [00:26.00]当鸽子不再象征和平
            [00:32.50]我终于被提醒 广场上喂食的是秃鹰
            [00:39.00]我用漂亮的押韵 形容被掠夺一空的爱情
            [00:46.00]啊 乌云开始遮蔽 夜色不干净
            [00:52.50]公园里 葬礼的回音 在漫天飞行
            [00:59.00]送你的白色玫瑰 在纯黑的环境凋零
            [01:05.50]乌鸦在树枝上诡异的很安静
            [01:12.00]静静听 我黑色的大衣 想温暖你
            [01:18.50]日渐冰冷的回忆 走过的走过的生命
            [01:25.00]啊 四周弥漫雾气 我在空旷的墓地
            [01:31.50]老去后还爱你
            [01:38.00]为你弹奏萧邦的夜曲 纪念我死去的爱情
            [01:44.50]跟夜风一样的声音 心碎的很好听
            [01:51.00]手在键盘敲很轻 我给的思念很小心
            """.trimIndent()
        )
        return f.absolutePath
    }

    private fun launchModals(dark: Boolean) {
        val songs = demoSongs()
        val lyrics = writeLyrics()
        val state = demoState(songs, lyrics)
        val playlists = listOf(
            Playlist("p1", "深夜循环", listOf("s1", "s5"), 1_700_000_000_000),
            Playlist("p2", "华语经典", listOf("s2", "s3", "s4"), 1_700_000_001_000),
        )
        val vm = ViewModelProvider(compose.activity)[AppViewModel::class.java]
        compose.runOnUiThread { vm.seedForTest(songs = songs, playlists = playlists) }
        val controller = ModalController()
        compose.setContent {
            LiuguangTheme(AppSettings(dynamicColor = false, darkMode = if (dark) 2 else 1)) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    ModalLayer(controller, vm, state, songs, playlists, setOf("s2"), SortOrder.TITLE, {})
                }
            }
        }
        settle(600)
        val prefix = if (dark) "d" else "l"
        fun step(m: Modal, name: String) {
            compose.runOnUiThread { controller.show(m) }
            shot("${prefix}_modal_$name", 900)
            compose.runOnUiThread { controller.dismiss() }
            settle(650)
        }
        step(Modal.SongMenu(songs[0]), "song_menu")
        step(Modal.AddToPlaylist(songs[0]), "add_to_playlist")
        step(Modal.Queue(), "queue")
        step(Modal.Lyrics, "lyrics")
        step(Modal.SortSheet, "sort")
        step(Modal.NewPlaylist(), "new_playlist")
        step(Modal.RenamePlaylist("p1", "深夜循环"), "rename_playlist")
        step(Modal.Confirm("移除歌曲", "将从曲库移除「夜曲」，不会删除手机里的原始文件。", "移除") {}, "confirm")
        step(Modal.PlaylistMenu("p1", "深夜循环"), "playlist_menu")
        step(Modal.SleepTimer, "sleep_timer")
        step(Modal.About, "about")
        step(Modal.FolderMenu(FolderEntry("content://tree/0", "周杰伦", 1_700_000_100_000)), "folder_menu")
        step(Modal.PlayerMore, "player_more")
    }

    @Test
    fun modals_light() = launchModals(dark = false)

    @Test
    fun modals_dark() = launchModals(dark = true)

    private fun launchPlayer(dark: Boolean, label: String, state: PlayerUiState? = null) {
        val songs = demoSongs()
        val st = state ?: demoState(songs, writeLyrics())
        // 播放态有一直呼吸/起伏的循环动画，测试里关闭自动时钟、手动推进帧后再截图
        compose.mainClock.autoAdvance = false
        compose.setContent {
            LiuguangTheme(AppSettings(dynamicColor = false, darkMode = if (dark) 2 else 1)) {
                Box(Modifier.fillMaxSize()) {
                    val drag = remember { Animatable(0f) }
                    NowPlayingScreen(
                        state = st, isFavorite = true, dragOffset = drag,
                        onDragDismiss = {}, onCollapse = {}, onToggleFavorite = {},
                        onOpenLyrics = {}, onOpenQueue = {}, onOpenSleep = {}, onOpenMore = {},
                        onTogglePlay = {}, onNext = {}, onPrevious = {}, onSeek = {},
                        onToggleShuffle = {}, onCycleRepeat = {},
                    )
                }
            }
        }
        shot("np_${label}_playing", 1600)
    }

    private fun launchPlayerPaused(dark: Boolean, label: String) {
        val songs = demoSongs()
        val st = demoState(songs, writeLyrics()).copy(isPlaying = false, positionMs = 130_000, shuffle = true, repeatMode = Player.REPEAT_MODE_ONE)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            LiuguangTheme(AppSettings(dynamicColor = false, darkMode = if (dark) 2 else 1)) {
                Box(Modifier.fillMaxSize()) {
                    val drag = remember { Animatable(0f) }
                    NowPlayingScreen(
                        state = st, isFavorite = false, dragOffset = drag,
                        onDragDismiss = {}, onCollapse = {}, onToggleFavorite = {},
                        onOpenLyrics = {}, onOpenQueue = {}, onOpenSleep = {}, onOpenMore = {},
                        onTogglePlay = {}, onNext = {}, onPrevious = {}, onSeek = {},
                        onToggleShuffle = {}, onCycleRepeat = {},
                    )
                }
            }
        }
        shot("np_${label}_paused", 1600)
    }

    @Test
    fun nowPlaying_light_playing() = launchPlayer(dark = false, label = "light")

    @Test
    fun nowPlaying_dark_playing() = launchPlayer(dark = true, label = "dark")

    @Test
    fun nowPlaying_light_paused() = launchPlayerPaused(dark = false, label = "light")

    @Test
    fun nowPlaying_dark_paused() = launchPlayerPaused(dark = true, label = "dark")

    @Test
    fun nowPlaying_empty() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            LiuguangTheme(AppSettings(dynamicColor = false, darkMode = 1)) {
                Box(Modifier.fillMaxSize()) {
                    val drag = remember { Animatable(0f) }
                    NowPlayingScreen(
                        state = PlayerUiState(), isFavorite = false, dragOffset = drag,
                        onDragDismiss = {}, onCollapse = {}, onToggleFavorite = {},
                        onOpenLyrics = {}, onOpenQueue = {}, onOpenSleep = {}, onOpenMore = {},
                        onTogglePlay = {}, onNext = {}, onPrevious = {}, onSeek = {},
                        onToggleShuffle = {}, onCycleRepeat = {},
                    )
                }
            }
        }
        shot("np_empty", 1200)
    }
}