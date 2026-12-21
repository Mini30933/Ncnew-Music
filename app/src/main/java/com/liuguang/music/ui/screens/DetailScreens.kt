package com.liuguang.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liuguang.music.data.Playlist
import com.liuguang.music.data.Song
import com.liuguang.music.play.PlayerUiState
import com.liuguang.music.ui.Detail
import com.liuguang.music.ui.components.Artwork
import com.liuguang.music.ui.components.PillButton
import com.liuguang.music.ui.components.SongRow
import com.liuguang.music.ui.components.SpringIconButton
import com.liuguang.music.ui.components.formatTotalDuration
import com.liuguang.music.ui.motion.enterStagger
import com.liuguang.music.ui.motion.popIn
import com.liuguang.music.ui.theme.blend
import com.liuguang.music.ui.motion.M3
import com.liuguang.music.ui.motion.MotionBounce
import com.liuguang.music.ui.motion.MotionSpeed
import androidx.compose.ui.draw.shadow

@Composable
fun DetailScreen(
    detail: Detail,
    songs: List<Song>,
    playlists: List<Playlist>,
    favorites: Set<String>,
    playerState: PlayerUiState,
    onBack: () -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onPlayAll: (List<Song>, Boolean) -> Unit,
    onSongMenu: (Song, String?) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val topPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val list: List<Song> = remember(detail, songs, playlists, favorites) {
        when (detail) {
            is Detail.FolderDetail -> songs.filter {
                when {
                    detail.folderKey.startsWith("folder:") -> "folder:${it.folderKey}" == detail.folderKey
                    detail.folderKey.endsWith("|") -> it.folderKey.startsWith(detail.folderKey)
                    else -> it.folderKey == detail.folderKey
                }
            }.sortedWith(compareBy({ it.folder.lowercase() }, { it.trackNo.takeIf { t -> t > 0 } ?: Int.MAX_VALUE }, { it.title.lowercase() }))
            is Detail.AlbumDetail -> songs.filter { it.album == detail.album }
                .sortedWith(compareBy({ it.trackNo.takeIf { t -> t > 0 } ?: Int.MAX_VALUE }, { it.title.lowercase() }))
            is Detail.ArtistDetail -> songs.filter { it.artist == detail.artist }
                .sortedWith(compareBy({ it.album.lowercase() }, { it.trackNo.takeIf { t -> t > 0 } ?: Int.MAX_VALUE }, { it.title.lowercase() }))
            is Detail.PlaylistDetail -> {
                val pl = playlists.firstOrNull { it.id == detail.playlistId }
                val map = songs.associateBy { it.id }
                pl?.songIds?.mapNotNull { map[it] } ?: emptyList()
            }
            Detail.Favorites -> songs.filter { it.id in favorites }
            Detail.Contributors -> emptyList()
        }
    }
    val playlistId = (detail as? Detail.PlaylistDetail)?.playlistId

    Column(Modifier.fillMaxSize().background(scheme.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 16.dp, top = topPad + 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SpringIconButton(Icons.Rounded.ArrowBack, "返回", onBack, bgColor = scheme.surfaceContainerHigh, size = 46.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                text = when (detail) {
                    is Detail.FolderDetail -> "文件夹"
                    is Detail.AlbumDetail -> "专辑"
                    is Detail.ArtistDetail -> "艺术家"
                    is Detail.PlaylistDetail -> "歌单"
                    Detail.Favorites -> "我的收藏"
                    Detail.Contributors -> "贡献者"
                },
                style = MaterialTheme.typography.titleLarge, color = scheme.onBackground,
            )
        }

        if (detail is Detail.Contributors) {
            ContributorsContent()
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 120.dp),
        ) {
            item {
                Box(Modifier.fillMaxWidth().popIn(), contentAlignment = Alignment.Center) {
                    when (detail) {
                        is Detail.AlbumDetail -> {
                            val art = list.firstNotNullOfOrNull { it.artUri }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.size(196.dp).shadow(22.dp, RoundedCornerShape(32.dp), clip = false).clip(RoundedCornerShape(32.dp))) {
                                    Artwork(art, Modifier.fillMaxSize(), cornerRadius = 32.dp)
                                }
                                Spacer(Modifier.height(16.dp))
                                Text(detail.album, style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${list.firstOrNull()?.artist ?: "未知艺术家"} · ${list.size} 首 · ${formatTotalDuration(list.sumOf { it.durationMs })}",
                                    style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant,
                                )
                            }
                        }
                        is Detail.ArtistDetail -> {
                            val art = list.firstNotNullOfOrNull { it.artUri }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.size(148.dp).shadow(20.dp, CircleShape, clip = false).clip(CircleShape)) {
                                    Artwork(art, Modifier.fillMaxSize(), shape = CircleShape, iconFraction = 0.42f)
                                }
                                Spacer(Modifier.height(16.dp))
                                Text(detail.artist, style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface, textAlign = TextAlign.Center)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${list.size} 首歌曲 · ${list.map { it.album }.distinct().size} 张专辑",
                                    style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant,
                                )
                            }
                        }
                        is Detail.PlaylistDetail -> {
                            val pl = playlists.firstOrNull { it.id == detail.playlistId }
                            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                val art = list.firstNotNullOfOrNull { it.artUri }
                                if (art != null) {
                                    Box(Modifier.size(108.dp).shadow(16.dp, RoundedCornerShape(26.dp), clip = false).clip(RoundedCornerShape(26.dp))) {
                                        Artwork(art, Modifier.fillMaxSize(), cornerRadius = 26.dp)
                                    }
                                } else {
                                    Box(Modifier.size(108.dp).clip(RoundedCornerShape(26.dp)).background(Brush.linearGradient(listOf(scheme.tertiaryContainer, scheme.primaryContainer))), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = scheme.onTertiaryContainer, modifier = Modifier.size(46.dp))
                                    }
                                }
                                Spacer(Modifier.width(18.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(pl?.name ?: "歌单", style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(4.dp))
                                    Text("${list.size} 首歌曲 · ${formatTotalDuration(list.sumOf { it.durationMs })}", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                                }
                            }
                        }
                        Detail.Favorites -> {
                            Row(
                                Modifier.fillMaxWidth().height(148.dp).clip(RoundedCornerShape(32.dp))
                                    .background(Brush.linearGradient(listOf(scheme.primaryContainer, blend(scheme.primaryContainer, scheme.tertiaryContainer, 0.8f), scheme.tertiaryContainer)))
                                    .padding(horizontal = 22.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("我的收藏", style = MaterialTheme.typography.headlineSmall, color = scheme.onPrimaryContainer)
                                    Spacer(Modifier.height(4.dp))
                                    Text("${list.size} 首喜欢的歌 · ${formatTotalDuration(list.sumOf { it.durationMs })}", style = MaterialTheme.typography.bodyMedium, color = scheme.onPrimaryContainer.copy(alpha = 0.76f))
                                }
                                Box(Modifier.size(64.dp).clip(CircleShape).background(scheme.surface.copy(alpha = 0.45f)), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Favorite, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(34.dp).popIn())
                                }
                            }
                        }
                        is Detail.FolderDetail -> {
                            Surface(shape = RoundedCornerShape(32.dp), color = scheme.secondaryContainer.copy(alpha = 0.75f)) {
                                Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(62.dp).clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(scheme.primary, scheme.tertiary))), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = scheme.onPrimary, modifier = Modifier.size(32.dp))
                                    }
                                    Spacer(Modifier.width(16.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(detail.title, style = MaterialTheme.typography.titleLarge, color = scheme.onSecondaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (detail.subtitle.isNotBlank()) {
                                            Text(detail.subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onSecondaryContainer.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Spacer(Modifier.height(3.dp))
                                        Text("${list.size} 首歌曲 · ${formatTotalDuration(list.sumOf { it.durationMs })}", style = MaterialTheme.typography.bodyMedium, color = scheme.onSecondaryContainer.copy(alpha = 0.85f))
                                    }
                                }
                            }
                        }
                        Detail.Contributors -> {}
                    }
                }
            }

            item {
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton("播放全部", { onPlayAll(list, false) }, icon = Icons.Rounded.PlayArrow)
                    PillButton(
                        "随机播放", { onPlayAll(list, true) }, icon = Icons.Rounded.Shuffle,
                        containerColor = scheme.secondaryContainer, contentColor = scheme.onSecondaryContainer,
                    )
                }
                Spacer(Modifier.height(14.dp))
            }

            if (list.isEmpty()) {
                item {
                    Text(
                        "这里还没有歌曲", style = MaterialTheme.typography.titleMedium, color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                    )
                }
            } else {
                itemsIndexed(list, key = { _, s -> s.id }) { i, s ->
                    SongRow(
                        song = s,
                        isCurrent = playerState.current?.id == s.id,
                        isPlaying = playerState.isPlaying,
                        onClick = { onPlaySong(s, list) },
                        onMore = { onSongMenu(s, playlistId) },
                        index = i,
                        modifier = Modifier.animateItem(M3.spatial(MotionSpeed.Default, MotionBounce.Subtle, 1f))
                            .enterStagger(i % 12, baseDelayMs = 20, maxIndex = 9),
                    )
                }
            }
        }
    }
}

