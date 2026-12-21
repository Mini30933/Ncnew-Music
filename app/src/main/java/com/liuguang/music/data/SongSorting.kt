package com.liuguang.music.data

/** 曲库排序（纯函数，可单测） */
fun sortSongs(songs: List<Song>, order: SortOrder): List<Song> = when (order) {
    SortOrder.TITLE -> songs.sortedBy { it.title.lowercase() }
    SortOrder.ARTIST -> songs.sortedWith(compareBy({ it.artist.lowercase() }, { it.album.lowercase() }, { it.trackNo }))
    SortOrder.ALBUM -> songs.sortedWith(compareBy({ it.album.lowercase() }, { it.trackNo }, { it.title.lowercase() }))
    SortOrder.DURATION -> songs.sortedByDescending { it.durationMs }
    SortOrder.DATE_ADDED -> songs.sortedByDescending { it.dateAdded }
    SortOrder.FOLDER -> songs.sortedWith(compareBy({ it.folder.lowercase() }, { it.trackNo }, { it.title.lowercase() }))
}

/** 一组歌曲的专辑/艺术家快速筛选 */
fun filterSongs(songs: List<Song>, query: String): List<Song> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return emptyList()
    return songs.filter {
        it.title.lowercase().contains(q) || it.artist.lowercase().contains(q) ||
            it.album.lowercase().contains(q) || it.folder.lowercase().contains(q)
    }
}