package com.liuguang.music

import com.liuguang.music.data.AppSettings
import com.liuguang.music.data.FolderEntry
import com.liuguang.music.data.LrcParser
import com.liuguang.music.data.Playlist
import com.liuguang.music.data.Song
import com.liuguang.music.data.SortOrder
import com.liuguang.music.data.filterSongs
import com.liuguang.music.data.sortSongs
import com.liuguang.music.ui.components.formatBytes
import com.liuguang.music.ui.components.formatTime
import com.liuguang.music.ui.components.formatTotalDuration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreLogicTest {

    private fun song(
        id: String, title: String, artist: String = "A", album: String = "Alb",
        dur: Long = 1000, folder: String = "F", folderKey: String = "k",
        added: Long = 0, track: Int = 0, size: Long = 0,
    ) = Song(
        id = id, uri = "content://$id", title = title, artist = artist, album = album,
        durationMs = dur, folder = folder, folderKey = folderKey, dateAdded = added, trackNo = track, sizeBytes = size,
    )

    // ---------------- LRC ----------------

    @Test
    fun lrc_parsesStandardLines() {
        val lines = LrcParser.parse("[00:12.34]第一句\n[01:02.5]第二句\n[00:01.00]开场")
        assertEquals(3, lines.size)
        assertEquals(1000L, lines[0].timeMs)
        assertEquals("开场", lines[0].text)
        assertEquals(12340L, lines[1].timeMs)
        assertEquals("第一句", lines[1].text)
        assertEquals(62500L, lines[2].timeMs)
        assertEquals("第二句", lines[2].text)
    }

    @Test
    fun lrc_parsesMultiTimestampAndThreeDigitFraction() {
        val lines = LrcParser.parse("[00:10.123][00:20.123]副歌\n[ar:歌手]\n[ti:标题]\n[00:30.00]   ")
        assertEquals(2, lines.size)
        assertEquals(10123L, lines[0].timeMs)
        assertEquals(20123L, lines[1].timeMs)
        assertTrue(lines.all { it.text == "副歌" })
    }

    @Test
    fun lrc_indexAtBoundaries() {
        val lines = LrcParser.parse("[00:05.00]a\n[00:10.00]b\n[00:15.00]c")
        assertEquals(-1, LrcParser.indexAt(lines, 4999))
        assertEquals(0, LrcParser.indexAt(lines, 5000))
        assertEquals(0, LrcParser.indexAt(lines, 9999))
        assertEquals(1, LrcParser.indexAt(lines, 10000))
        assertEquals(2, LrcParser.indexAt(lines, 999999))
        assertEquals(-1, LrcParser.indexAt(emptyList(), 1000))
    }

    // ---------------- 排序 / 搜索 ----------------

    @Test
    fun sortOrders() {
        val list = listOf(
            song("1", "b", artist = "Z", album = "B", dur = 300, added = 10, track = 2),
            song("2", "A", artist = "Y", album = "A", dur = 500, added = 30, track = 1),
            song("3", "c", artist = "X", album = "A", dur = 100, added = 20, track = 2),
        )
        assertEquals(listOf("2", "1", "3"), sortSongs(list, SortOrder.TITLE).map { it.id })
        assertEquals(listOf("3", "2", "1"), sortSongs(list, SortOrder.ARTIST).map { it.id })
        assertEquals(listOf("2", "3", "1"), sortSongs(list, SortOrder.ALBUM).map { it.id })
        assertEquals(listOf("2", "1", "3"), sortSongs(list, SortOrder.DURATION).map { it.id })
        assertEquals(listOf("2", "3", "1"), sortSongs(list, SortOrder.DATE_ADDED).map { it.id })
    }

    @Test
    fun filterIsCaseInsensitiveAndCoversAllFields() {
        val list = listOf(
            song("1", "晴天", artist = "周杰伦", album = "叶惠美", folder = "内部存储/Music/周杰伦"),
            song("2", "Hello", artist = "Adele", album = "25", folder = "内部存储/Music/Pop"),
        )
        assertEquals(listOf("1"), filterSongs(list, "周杰伦").map { it.id })
        assertEquals(listOf("2"), filterSongs(list, "hello").map { it.id })
        assertEquals(listOf("2"), filterSongs(list, "ADELE").map { it.id })
        assertEquals(listOf("2"), filterSongs(list, "pop").map { it.id })
        assertTrue(filterSongs(list, "   ").isEmpty())
        assertTrue(filterSongs(list, "不存在").isEmpty())
    }

    // ---------------- 持久化 JSON ----------------

    @Test
    fun songJsonRoundTrip() {
        val s = song("id1", "标题", artist = "歌手", album = "专辑", dur = 123456, folder = "f", folderKey = "k", added = 99, track = 3, size = 2048)
            .copy(artUri = "file:///art.img", lyricsPath = "/lrc/a.lrc")
        val back = Song.fromJson(s.toJson())
        assertEquals(s, back)
        val listBack = Song.listFromJson(Song.listToJson(listOf(s, song("id2", "x"))))
        assertEquals(2, listBack.size)
        assertEquals(s, listBack[0])
    }

    @Test
    fun songJsonHandlesNullOptionalFieldsAndGarbage() {
        val s = song("id1", "t")
        val back = Song.fromJson(s.toJson())
        assertNull(back!!.artUri)
        assertNull(back.lyricsPath)
        assertNull(Song.fromJson("not json"))
        assertNull(Song.fromJson(""))
        assertNull(Song.fromJson(null))
        assertTrue(Song.listFromJson("garbage").isEmpty())
    }

    @Test
    fun playlistAndFolderAndSettingsRoundTrip() {
        val pl = listOf(Playlist("p1", "我的歌单", listOf("a", "b", "c"), 123L))
        assertEquals(pl, Playlist.listFromJson(Playlist.listToJson(pl)))
        val folders = listOf(FolderEntry("content://tree/1", "音乐", 456L))
        assertEquals(folders, FolderEntry.listFromJson(FolderEntry.listToJson(folders)))
        val st = AppSettings(dynamicColor = false, seedIndex = 3, darkMode = 2, motionScale = 1.6f)
        assertEquals(st, AppSettings.fromJson(st.toJson()))
        assertEquals(AppSettings(), AppSettings.fromJson(null))
    }

    // ---------------- 格式化 ----------------

    @Test
    fun timeFormatting() {
        assertEquals("0:00", formatTime(0))
        assertEquals("0:00", formatTime(-500))
        assertEquals("0:05", formatTime(5999))
        assertEquals("1:01", formatTime(61_000))
        assertEquals("59:59", formatTime(3599_000))
        assertEquals("1:00:00", formatTime(3600_000))
        assertEquals("1:01:01", formatTime(3661_000))
        assertEquals("3 分钟", formatTotalDuration(180_000))
        assertEquals("1 小时 2 分钟", formatTotalDuration(3720_000))
        assertEquals("512 B", formatBytes(512))
        assertEquals("2 KB", formatBytes(2048))
        assertEquals("1.5 MB", formatBytes(1572864))
    }
}