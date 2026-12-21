package com.liuguang.music.data

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import java.io.File
import java.security.MessageDigest

/** 扫描/导入本地音频：SAF 文件夹树、系统文件选择、MediaStore 本机音乐 */
object MediaScanner {
    private val AUDIO_EXT = setOf("mp3", "flac", "wav", "m4a", "aac", "ogg", "opus", "mka", "mp4", "webm", "ts")

    fun isAudio(name: String, mime: String?): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        if (mime != null && mime.startsWith("audio/")) return true
        if (ext !in AUDIO_EXT) return false
        // mp4 / webm / ts 只有在系统识别为音频时才收录，避免把视频当歌
        return (ext == "mp3" || ext == "flac" || ext == "wav" || ext == "m4a" || ext == "aac" || ext == "ogg" || ext == "opus" || ext == "mka")
    }

    fun sha1(s: String): String {
        val md = MessageDigest.getInstance("SHA-1")
        return md.digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
    }

    private fun cleanTitle(name: String): String = name.substringBeforeLast('.').replace('_', ' ').trim().ifEmpty { "未知歌曲" }

    private fun saveArtBytes(context: Context, key: String, bytes: ByteArray): String? {
        return runCatching {
            val dir = File(context.filesDir, "art").apply { mkdirs() }
            val file = File(dir, sha1(key) + ".img")
            if (file.exists() && file.length() > 0) return Uri.fromFile(file).toString()
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            var sample = 1
            var maxSide = maxOf(opts.outWidth, opts.outHeight)
            while (maxSide / sample > 720) sample *= 2
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp: Bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null
            file.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 88, it) }
            bmp.recycle()
            Uri.fromFile(file).toString()
        }.getOrNull()
    }

    /** 读取单个音频 uri 的全部元数据；解析失败返回 null */
    fun readSong(
        context: Context,
        uri: Uri,
        fallbackName: String,
        folder: String,
        folderKey: String,
        dateAdded: Long,
        sizeBytes: Long,
        lyricsPath: String? = null,
    ): Song? {
        val mmr = MediaMetadataRetriever()
        return try {
            mmr.setDataSource(context, uri)
            val title = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.trim().takeUnless { it.isNullOrEmpty() } ?: cleanTitle(fallbackName)
            val artist = (mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?: mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST))?.trim().takeUnless { it.isNullOrEmpty() || it == "<unknown>" } ?: "未知艺术家"
            val album = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.trim().takeUnless { it.isNullOrEmpty() || it == "<unknown>" } ?: "未知专辑"
            val duration = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val track = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)?.substringBefore('/')?.trim()?.toIntOrNull() ?: 0
            val art = runCatching { mmr.embeddedPicture }.getOrNull()
            val artUri = if (art != null && art.isNotEmpty()) saveArtBytes(context, uri.toString(), art) else null
            Song(
                id = uri.toString(), uri = uri.toString(), title = title, artist = artist, album = album,
                durationMs = duration, folder = folder, folderKey = folderKey, artUri = artUri,
                lyricsPath = lyricsPath, dateAdded = dateAdded, sizeBytes = sizeBytes, trackNo = track,
            )
        } catch (e: Exception) {
            null
        } finally {
            runCatching { mmr.release() }
        }
    }

    /** 从单个文档 uri 导入（系统文件选择器多选） */
    fun readPicked(context: Context, uri: Uri, folder: String = "已导入歌曲", folderKey: String = "imported"): Song? {
        var name = "未知歌曲"; var size = 0L; var modified = 0L
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val ni = c.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                    val si = c.getColumnIndex(MediaStore.MediaColumns.SIZE)
                    val mi = c.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
                    if (ni >= 0) name = c.getString(ni) ?: name
                    if (si >= 0) size = c.getLong(si)
                    if (mi >= 0) modified = c.getLong(mi) * 1000
                }
            }
        }
        if (modified == 0L) modified = System.currentTimeMillis()
        return readSong(context, uri, name, folder, folderKey, modified, size)
    }

    /**
     * 递归扫描 SAF 文件夹树。同一目录下的同名 .lrc 会被缓存成歌词。
     */
    fun scanTree(context: Context, treeUri: Uri, rootName: String, onProgress: (Int, Int) -> Unit = { _, _ -> }): List<Song> {
        val root = DocumentFile.fromTreeUri(context, treeUri) ?: return emptyList()
        data class Doc(val file: DocumentFile, val rel: String)
        val audioDocs = ArrayList<Doc>()
        val lrcDocs = HashMap<String, DocumentFile>()
        val stack = ArrayDeque<Pair<DocumentFile, String>>()
        stack.add(root to "")
        while (stack.isNotEmpty()) {
            val (dir, rel) = stack.removeLast()
            val children = runCatching { dir.listFiles() }.getOrDefault(emptyArray())
            for (c in children) {
                val name = c.name ?: continue
                if (name.startsWith(".")) continue
                val childRel = if (rel.isEmpty()) name else "$rel/$name"
                if (c.isDirectory) {
                    stack.add(c to childRel)
                } else {
                    val ext = name.substringAfterLast('.', "").lowercase()
                    if (ext == "lrc") lrcDocs[childRel.substringBeforeLast('.')] = c
                    else if (isAudio(name, c.type)) audioDocs.add(Doc(c, childRel))
                }
            }
        }
        val lrcDir = File(context.filesDir, "lrc").apply { mkdirs() }
        val lrcPaths = HashMap<String, String>()
        lrcDocs.forEach { (key, doc) ->
            val f = File(lrcDir, sha1(doc.uri.toString()) + ".lrc")
            runCatching {
                context.contentResolver.openInputStream(doc.uri)?.use { ins -> f.outputStream().use { ins.copyTo(it) } }
            }
            if (f.exists() && f.length() > 0) lrcPaths[key] = f.absolutePath else runCatching { f.delete() }
        }
        val total = audioDocs.size
        val out = ArrayList<Song>(total)
        audioDocs.forEachIndexed { idx, d ->
            onProgress(idx + 1, total)
            val relDir = d.rel.substringBeforeLast('/', "")
            val base = d.rel.substringAfterLast('/').substringBeforeLast('.')
            val folder = if (relDir.isEmpty()) rootName else "$rootName/$relDir"
            val folderKey = "$treeUri|$relDir"
            val lrc = lrcPaths[if (relDir.isEmpty()) base else "$relDir/$base"]
            val song = readSong(
                context, d.file.uri, d.file.name ?: base, folder, folderKey,
                d.file.lastModified().takeIf { it > 0 } ?: System.currentTimeMillis(),
                d.file.length(), lrc,
            )
            if (song != null) out.add(song)
        }
        out.sortWith(compareBy<Song> { it.folder }.thenBy { it.trackNo.takeIf { t -> t > 0 } ?: Int.MAX_VALUE }.thenBy { it.title.lowercase() })
        return out
    }

    /** 扫描系统媒体库里的音乐（需要 READ_MEDIA_AUDIO / READ_EXTERNAL_STORAGE 权限） */
    fun scanMediaStore(context: Context): List<Song> {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        else MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = mutableListOf(
            MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM, MediaStore.Audio.Media.ALBUM_ID, MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DISPLAY_NAME, MediaStore.Audio.Media.DATE_ADDED, MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.TRACK, MediaStore.Audio.Media.IS_MUSIC,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) projection.add(MediaStore.Audio.Media.RELATIVE_PATH)
        else projection.add(MediaStore.Audio.Media.DATA)
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 8000"
        val out = ArrayList<Song>()
        runCatching {
            context.contentResolver.query(collection, projection.toTypedArray(), selection, null, "${MediaStore.Audio.Media.DATE_ADDED} DESC")?.use { c ->
                val iId = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val iTitle = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val iArtist = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val iAlbum = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val iAlbumId = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val iDur = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val iName = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val iDate = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val iSize = c.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val iTrack = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
                val iRel = c.getColumnIndex(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MediaStore.Audio.Media.RELATIVE_PATH else MediaStore.Audio.Media.DATA)
                while (c.moveToNext()) {
                    val id = c.getLong(iId)
                    val albumId = c.getLong(iAlbumId)
                    val uri = ContentUris.withAppendedId(collection, id)
                    val rel: String = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        c.getString(iRel).orEmpty().trim('/')
                    } else {
                        c.getString(iRel).orEmpty().substringBeforeLast('/').removePrefix("/storage/emulated/0/").trim('/')
                    }
                    val displayFolder = if (rel.isEmpty()) "内部存储" else "内部存储/$rel"
                    val folderKey = "mediastore|$rel"
                    val artUri = if (albumId > 0) ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId).toString() else null
                    out.add(
                        Song(
                            id = uri.toString(), uri = uri.toString(),
                            title = c.getString(iTitle)?.takeUnless { it.isBlank() || it == "<unknown>" } ?: cleanTitle(c.getString(iName).orEmpty()),
                            artist = c.getString(iArtist)?.takeUnless { it.isBlank() || it == "<unknown>" } ?: "未知艺术家",
                            album = c.getString(iAlbum)?.takeUnless { it.isBlank() || it == "<unknown>" } ?: "未知专辑",
                            durationMs = c.getLong(iDur),
                            folder = displayFolder, folderKey = folderKey, artUri = artUri,
                            dateAdded = c.getLong(iDate) * 1000L, sizeBytes = c.getLong(iSize),
                            trackNo = c.getInt(iTrack) % 1000,
                        )
                    )
                }
            }
        }
        return out
    }

    /** 后台补全封面：对还没有本地封面文件的歌曲，尝试提取内嵌封面 */
    fun extractEmbeddedArt(context: Context, song: Song): String? {
        if (song.artUri?.startsWith("file://") == true) return null
        val mmr = MediaMetadataRetriever()
        return try {
            mmr.setDataSource(context, Uri.parse(song.uri))
            val art = mmr.embeddedPicture ?: return null
            if (art.isEmpty()) null else saveArtBytes(context, song.uri, art)
        } catch (e: Exception) {
            null
        } finally {
            runCatching { mmr.release() }
        }
    }
}