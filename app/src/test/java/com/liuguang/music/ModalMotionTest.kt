package com.liuguang.music

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.media3.common.Player
import com.liuguang.music.data.AppSettings
import com.liuguang.music.data.Playlist
import com.liuguang.music.data.Song
import com.liuguang.music.data.SortOrder
import com.liuguang.music.play.PlayerUiState
import com.liuguang.music.ui.Modal
import com.liuguang.music.ui.ModalController
import com.liuguang.music.ui.ModalLayer
import com.liuguang.music.ui.theme.LiuguangTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 弹窗 / 底部面板的入场动效回归测试。
 *
 * 背景：v1.0.2 之前 ModalLayer 在没有弹窗时不参与组合，弹窗一 show 就直接以 visible=true 首次组合，
 * updateTransition 首次组合会停在目标值，于是"瞬间弹出"。v1.0.3 改为 Animatable 从 0 起步。
 * 这里用手动时钟在动画早期与结束各截一帧，断言内容确实是从屏幕下方升上来的。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ModalMotionTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capture(): Bitmap {
        val view = compose.activity.window.decorView
        val w = view.width.coerceAtLeast(1)
        val h = view.height.coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        return bmp
    }

    /** 找出第一行"有内容"的 y：纯色背景 + 遮罩只有 1~3 种颜色，出现 5 种以上说明到了面板/弹窗内容 */
    private fun contentTopRow(bmp: Bitmap): Int {
        val w = bmp.width
        val h = bmp.height
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        for (y in 0 until h) {
            val seen = HashSet<Int>()
            for (i in 0 until 64) {
                val x = (w * (i + 0.5) / 64).toInt().coerceIn(0, w - 1)
                seen.add(px[y * w + x])
            }
            if (seen.size >= 5) return y
        }
        return h
    }

    private fun diffRatio(a: Bitmap, b: Bitmap): Double {
        val w = a.width
        val h = a.height
        val pa = IntArray(w * h)
        val pb = IntArray(w * h)
        a.getPixels(pa, 0, w, 0, 0, w, h)
        b.getPixels(pb, 0, w, 0, 0, w, h)
        var diff = 0
        for (i in pa.indices) if (pa[i] != pb[i]) diff++
        return diff.toDouble() / pa.size
    }

    private fun setup(): ModalController {
        val songs = listOf(
            Song("s1", "content://demo/1", "夜曲", "周杰伦", "十一月的萧邦", 226_000, "Music/周杰伦", "tree/0", dateAdded = 1_700_000_100_000, sizeBytes = 8_100_000, trackNo = 1),
            Song("s2", "content://demo/2", "晴天", "周杰伦", "叶惠美", 269_000, "Music/周杰伦", "tree/0", dateAdded = 1_700_000_090_000, sizeBytes = 9_600_000, trackNo = 2),
        )
        val state = PlayerUiState(
            connected = true, queue = songs, currentIndex = 0, isPlaying = false, isBuffering = false,
            positionMs = 0, durationMs = 226_000, bufferedMs = 0,
            shuffle = false, repeatMode = Player.REPEAT_MODE_ALL, sleepEndAt = 0,
        )
        val vm = ViewModelProvider(compose.activity)[AppViewModel::class.java]
        compose.runOnUiThread { vm.seedForTest(songs = songs, playlists = listOf(Playlist("p1", "深夜循环", listOf("s1"), 1_700_000_000_000))) }
        val controller = ModalController()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            LiuguangTheme(AppSettings(dynamicColor = false, darkMode = 1)) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    ModalLayer(controller, vm, state, songs, listOf(Playlist("p1", "深夜循环", listOf("s1"), 1_700_000_000_000)), setOf("s2"), SortOrder.TITLE, {})
                }
            }
        }
        compose.mainClock.advanceTimeBy(200)
        return controller
    }

    private fun assertRisesFromBottom(modal: Modal, label: String) {
        val controller = setup()
        compose.runOnUiThread { controller.show(modal) }

        // 逐帧推进，直到内容第一次出现在屏幕里；记录它出现时的位置
        var firstY = -1
        var early: Bitmap? = null
        var elapsed = 0L
        while (elapsed < 900 && firstY < 0) {
            compose.mainClock.advanceTimeBy(16)
            elapsed += 16
            val bmp = capture()
            val y = contentTopRow(bmp)
            if (y < bmp.height * 0.98) {
                firstY = y
                early = bmp
            }
        }
        assertTrue("$label：弹窗内容始终没有出现", firstY >= 0 && early != null)

        compose.mainClock.advanceTimeBy(1_600)
        val settled = capture()
        val settledTop = contentTopRow(settled)
        val h = settled.height
        val moved = firstY - settledTop

        assertTrue("$label：入场过程中画面应有变化（现在几乎静止，说明没有入场动画）", diffRatio(early!!, settled) > 0.01)
        assertTrue("$label：结束时内容应已完整显示在屏幕内（top=$settledTop, 屏高=$h）", settledTop < h * 0.9)
        assertTrue("$label：内容第一次出现时应明显靠下、随后升到终点（首次 top=$firstY，结束 top=$settledTop，只移动了 $moved px）", moved > 120)
    }

    @Test
    fun sheet_rises_from_bottom() = assertRisesFromBottom(Modal.SleepTimer, "底部面板")

    @Test
    fun dialog_rises_from_bottom() = assertRisesFromBottom(Modal.About, "弹窗")
}
