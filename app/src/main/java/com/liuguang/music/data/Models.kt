package com.liuguang.music.data

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

/** 一首歌的完整信息（曲库、播放队列、媒体通知共用同一份数据） */
@Immutable
data class Song(
    val id: String,
    val uri: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val folder: String,
    val folderKey: String,
    val artUri: String? = null,
    val lyricsPath: String? = null,
    val dateAdded: Long = 0L,
    val sizeBytes: Long = 0L,
    val trackNo: Int = 0,
) {
    fun toJson(): String = JSONObject().apply {
        put("id", id); put("uri", uri); put("title", title); put("artist", artist)
        put("album", album); put("durationMs", durationMs); put("folder", folder)
        put("folderKey", folderKey); put("artUri", artUri ?: JSONObject.NULL)
        put("lyricsPath", lyricsPath ?: JSONObject.NULL)
        put("dateAdded", dateAdded); put("sizeBytes", sizeBytes); put("trackNo", trackNo)
    }.toString()

    fun toJsonObject(): JSONObject = JSONObject(toJson())

    companion object {
        fun fromJson(json: String?): Song? {
            if (json.isNullOrBlank()) return null
            return runCatching {
                val o = JSONObject(json)
                Song(
                    id = o.getString("id"),
                    uri = o.getString("uri"),
                    title = o.optString("title", "未知歌曲"),
                    artist = o.optString("artist", "未知艺术家"),
                    album = o.optString("album", "未知专辑"),
                    durationMs = o.optLong("durationMs", 0L),
                    folder = o.optString("folder", ""),
                    folderKey = o.optString("folderKey", ""),
                    artUri = o.optString("artUri", "").ifBlank { null },
                    lyricsPath = o.optString("lyricsPath", "").ifBlank { null },
                    dateAdded = o.optLong("dateAdded", 0L),
                    sizeBytes = o.optLong("sizeBytes", 0L),
                    trackNo = o.optInt("trackNo", 0),
                )
            }.getOrNull()
        }

        fun listToJson(list: List<Song>): String = JSONArray().apply { list.forEach { put(it.toJsonObject()) } }.toString()

        fun listFromJson(json: String?): List<Song> {
            if (json.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(json)
                (0 until arr.length()).mapNotNull { fromJson(arr.optJSONObject(it)?.toString()) }
            }.getOrDefault(emptyList())
        }
    }
}

/** 用户通过系统文件夹选择器添加的文件夹（SAF 授权树） */
@Immutable
data class FolderEntry(val uri: String, val name: String, val addedAt: Long) {
    fun toJson(): String = JSONObject().apply { put("uri", uri); put("name", name); put("addedAt", addedAt) }.toString()

    companion object {
        fun listToJson(list: List<FolderEntry>): String = JSONArray().apply { list.forEach { put(JSONObject(it.toJson())) } }.toString()
        fun listFromJson(json: String?): List<FolderEntry> {
            if (json.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(json)
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    FolderEntry(o.getString("uri"), o.optString("name", "文件夹"), o.optLong("addedAt", 0L))
                }
            }.getOrDefault(emptyList())
        }
    }
}

@Immutable
data class Playlist(val id: String, val name: String, val songIds: List<String> = emptyList(), val createdAt: Long = 0L) {
    fun toJson(): String = JSONObject().apply {
        put("id", id); put("name", name); put("createdAt", createdAt)
        put("songIds", JSONArray().apply { songIds.forEach { put(it) } })
    }.toString()

    companion object {
        fun listToJson(list: List<Playlist>): String = JSONArray().apply { list.forEach { put(JSONObject(it.toJson())) } }.toString()
        fun listFromJson(json: String?): List<Playlist> {
            if (json.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(json)
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    val ids = o.optJSONArray("songIds") ?: JSONArray()
                    Playlist(
                        id = o.getString("id"), name = o.optString("name", "播放列表"),
                        songIds = (0 until ids.length()).map { ids.optString(it) },
                        createdAt = o.optLong("createdAt", 0L),
                    )
                }
            }.getOrDefault(emptyList())
        }
    }
}

@Immutable
data class AppSettings(
    val dynamicColor: Boolean = true,
    val seedIndex: Int = 0,
    val darkMode: Int = 0, // 0 跟随系统, 1 浅色, 2 深色
    val motionScale: Float = 1f, // 1 标准, 0.6 轻快
) {
    fun toJson(): String = JSONObject().apply {
        put("dynamicColor", dynamicColor); put("seedIndex", seedIndex)
        put("darkMode", darkMode); put("motionScale", motionScale.toDouble())
    }.toString()

    companion object {
        fun fromJson(json: String?): AppSettings {
            if (json.isNullOrBlank()) return AppSettings()
            return runCatching {
                val o = JSONObject(json)
                AppSettings(
                    dynamicColor = o.optBoolean("dynamicColor", true),
                    seedIndex = o.optInt("seedIndex", 0),
                    darkMode = o.optInt("darkMode", 0),
                    motionScale = o.optDouble("motionScale", 1.0).toFloat(),
                )
            }.getOrDefault(AppSettings())
        }
    }
}

enum class SortOrder(val label: String) {
    TITLE("按名称"), ARTIST("按艺术家"), ALBUM("按专辑"), DURATION("按时长"), DATE_ADDED("按添加时间"), FOLDER("按文件夹")
}

enum class LibTab(val label: String) { SONGS("歌曲"), ALBUMS("专辑"), ARTISTS("艺术家"), PLAYLISTS("歌单") }