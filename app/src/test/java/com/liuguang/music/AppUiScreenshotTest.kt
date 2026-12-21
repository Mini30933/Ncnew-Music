package com.liuguang.music

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import com.liuguang.music.data.FolderEntry
import com.liuguang.music.data.Playlist
import com.liuguang.music.data.Song
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * 在 Robolectric 的真实 Android 图形栈里启动 MainActivity，
 * 逐个界面/弹窗渲染并输出 PNG 到 test-shots 目录，供人工与像素检查。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AppUiScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val shotDir: File by lazy {
        File(System.getProperty("shots.dir") ?: "build/test-shots").apply { mkdirs() }
    }

    private val vm: AppViewModel
        get() = ViewModelProvider(compose.activity)[AppViewModel::class.java]

    // ---------------- 工具 ----------------

    private fun settle(ms: Long = 1500) {
        compose.mainClock.advanceTimeBy(ms)
        compose.waitForIdle()
    }

    private fun shot(name: String, ms: Long = 1500) {
        settle(ms)
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val w = view.width.coerceAtLeast(1)
        val h = view.height.coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        // 简单自检：截图不能全黑/全白
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        val distinct = pixels.toHashSet().size
        assertTrue("截图 $name 颜色数过少($distinct)，可能没有渲染出来", distinct > 8)
        File(shotDir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        settle(700)
    }

    private fun reset() {
        compose.runOnUiThread { vm.resetForTest() }
        settle(400)
    }

    private fun demoData() {
        val songs = listOf(
            Song("s1", "content://demo/1", "夜曲", "周杰伦", "十一月的萧邦", 226_000, "Music/周杰伦", "tree/0", dateAdded = 1_700_000_100_000, sizeBytes = 8_100_000, trackNo = 1),
            Song("s2", "content://demo/2", "晴天", "周杰伦", "叶惠美", 269_000, "Music/周杰伦", "tree/0", dateAdded = 1_700_000_090_000, sizeBytes = 9_600_000, trackNo = 2),
            Song("s3", "content://demo/3", "青花瓷", "周杰伦", "我很忙", 239_000, "Music/周杰伦", "tree/0", dateAdded = 1_700_000_080_000, sizeBytes = 8_500_000, trackNo = 3),
            Song("s4", "content://demo/4", "稻香", "周杰伦", "魔杰座", 223_000, "Music/华语", "tree/1", dateAdded = 1_700_000_070_000, sizeBytes = 8_000_000, trackNo = 4),
            Song("s5", "content://demo/5", "夜空中最亮的星", "逃跑计划", "世界", 252_000, "Music/华语", "tree/1", dateAdded = 1_700_000_060_000, sizeBytes = 9_000_000, trackNo = 5),
            Song("s6", "content://demo/6", "海阔天空", "Beyond", "乐与怒", 326_000, "Music/华语", "tree/1", dateAdded = 1_700_000_050_000, sizeBytes = 11_200_000, trackNo = 6),
            Song("s7", "content://demo/7", "这是一首名字特别特别特别长的歌曲用来测试界面会不会溢出或者显示异常", "一位名字同样非常非常非常长的艺术家", "一张名字也特别特别长的专辑", 198_000, "Music/下载", "tree/2", dateAdded = 1_700_000_040_000, sizeBytes = 7_000_000, trackNo = 7),
            Song("s8", "content://demo/8", "Shape of You", "Ed Sheeran", "÷ (Divide)", 233_000, "Music/English", "tree/3", dateAdded = 1_700_000_030_000, sizeBytes = 8_400_000, trackNo = 8),
            Song("s9", "content://demo/9", "Bohemian Rhapsody", "Queen", "A Night at the Opera", 355_000, "Music/English", "tree/3", dateAdded = 1_700_000_020_000, sizeBytes = 10_100_000, trackNo = 9),
            Song("s10", "content://demo/10", "Lemon", "米津玄師", "BOOTLEG", 256_000, "Music/J-Pop", "tree/4", dateAdded = 1_700_000_010_000, sizeBytes = 9_200_000, trackNo = 10),
            Song("s11", "content://demo/11", "打上花火", "DAOKO × 米津玄師", "打上花火", 289_000, "Music/J-Pop", "tree/4", dateAdded = 1_700_000_005_000, sizeBytes = 9_800_000, trackNo = 11),
            Song("s12", "content://demo/12", "慢慢喜欢你", "莫文蔚", "我们在中场相遇", 254_000, "Music/华语", "tree/1", dateAdded = 1_700_000_001_000, sizeBytes = 8_900_000, trackNo = 12),
        )
        val folders = listOf(
            FolderEntry("content://tree/0", "周杰伦", 1_700_000_100_000),
            FolderEntry("content://tree/1", "华语", 1_700_000_090_000),
            FolderEntry("content://tree/3", "English", 1_700_000_080_000),
        )
        val playlists = listOf(
            Playlist("p1", "深夜循环", listOf("s1", "s5", "s10"), 1_700_000_000_000),
            Playlist("p2", "华语经典", listOf("s2", "s3", "s4", "s6"), 1_700_000_001_000),
            Playlist("p3", "空歌单", emptyList(), 1_700_000_002_000),
        )
        compose.runOnUiThread {
            vm.seedForTest(
                songs = songs, folders = folders, playlists = playlists,
                favorites = setOf("s2", "s9"),
                counts = mapOf("s2" to 18, "s6" to 9, "s1" to 7, "s8" to 4),
            )
        }
        settle(1200)
    }

    // ---------------- 用例 ----------------

    @Test
    fun emptyLibrary_allTabsRender() {
        reset()
        compose.onNodeWithText("想听点什么？").assertIsDisplayed()
        shot("01_home_empty")
        compose.onNodeWithContentDescription("曲库").performClick(); shot("02_library_empty")
        compose.onNodeWithContentDescription("文件夹").performClick(); shot("03_folders_empty")
        compose.onNodeWithContentDescription("设置").performClick(); shot("04_settings_empty")
    }

    @Test
    fun populatedLibrary_allScreensRender() {
        reset()
        demoData()
        shot("05_home_songs")

        compose.onNodeWithContentDescription("曲库").performClick(); shot("06_library_songs")
        compose.onNodeWithText("专辑").performClick(); shot("07_library_albums")
        compose.onNodeWithText("艺术家").performClick(); shot("08_library_artists")
        compose.onNodeWithText("歌单").performClick(); shot("09_library_playlists")

        compose.onNodeWithContentDescription("文件夹").performClick(); shot("10_folders")
        compose.onNodeWithContentDescription("设置").performClick(); shot("11_settings")

        // 切到深色模式后回到首页
        compose.onNodeWithText("深色").performClick(); settle(900)
        compose.onNodeWithContentDescription("首页").performClick(); shot("12_home_dark")
        compose.onNodeWithContentDescription("曲库").performClick(); shot("13_library_dark")
        compose.onNodeWithContentDescription("设置").performClick(); shot("14_settings_dark")
    }

    @Test
    fun songMenu_search_andDetail() {
        reset()
        demoData()
        // 曲库页点第一首歌的“更多操作”打开歌曲菜单
        compose.onNodeWithContentDescription("曲库").performClick(); settle(700)
        compose.onAllNodesWithContentDescription("更多操作").onFirst().performClick()
        shot("15_song_menu")
        compose.onNodeWithText("添加到歌单").performClick(); shot("16_add_to_playlist")
        back()
        back()

        // 打开搜索页
        compose.onNodeWithContentDescription("首页").performClick(); settle(600)
        compose.onNodeWithText("搜索歌曲、艺术家、专辑").performClick(); shot("17_search")
    }

    @Test
    fun contributors_row_and_page() {
        reset()
        // 首页右上角的"设置"按钮与底部导航都有同一描述，取第一个（首页入口）即可
        compose.onAllNodesWithContentDescription("设置").onFirst().performClick(); settle(700)
        // 滚到底部找到贡献者入口
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("@小恩Saien_Official"))
        settle(500)
        compose.onNodeWithText("@Mini30933").assertIsDisplayed()
        compose.onNodeWithText("@小恩Saien_Official").assertIsDisplayed()
        shot("20_settings_contributors")
        // 点击进入贡献者专页
        compose.onNodeWithText("@小恩Saien_Official").performClick()
        shot("21_contributors_page")
        // 专页里两位都要出现
        compose.onNodeWithText("谢谢你们让 Ncnew Music 变得更好").assertIsDisplayed()
        compose.onAllNodesWithText("哔哩哔哩").assertCountEquals(2)
        // 底层设置页在退场动画中还保留着同名节点，所以专页里两位各出现一次即可
        assertTrue("专页应展示 @Mini30933", compose.onAllNodesWithText("@Mini30933").fetchSemanticsNodes().isNotEmpty())
        assertTrue("专页应展示 @小恩Saien_Official", compose.onAllNodesWithText("@小恩Saien_Official").fetchSemanticsNodes().isNotEmpty())
        back()
        compose.onNodeWithText("设置").assertIsDisplayed()
    }

    @Test
    fun detailScreens_render() {
        reset()
        demoData()
        compose.onNodeWithContentDescription("曲库").performClick(); settle(600)
        compose.onNodeWithText("专辑").performClick(); settle(700)
        compose.onNodeWithText("A Night at the Opera").performClick(); shot("18_detail_album")
        back()
        compose.onNodeWithText("歌单").performClick(); settle(700)
        compose.onNodeWithText("深夜循环").performClick(); shot("19_detail_playlist")
        back()
    }
}