package com.liuguang.music.ui

/** 全屏二级页面（相册 / 艺术家 / 文件夹 / 歌单 / 收藏） */
sealed interface Detail {
    data class FolderDetail(val folderKey: String, val title: String, val subtitle: String = "") : Detail
    data class AlbumDetail(val album: String) : Detail
    data class ArtistDetail(val artist: String) : Detail
    data class PlaylistDetail(val playlistId: String) : Detail
    data object Favorites : Detail
    data object Contributors : Detail
}