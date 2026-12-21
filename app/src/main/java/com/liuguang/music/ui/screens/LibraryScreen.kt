package com.liuguang.music.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liuguang.music.data.LibTab
import com.liuguang.music.data.Playlist
import com.liuguang.music.data.Song
import com.liuguang.music.data.SortOrder
import com.liuguang.music.data.sortSongs
import com.liuguang.music.play.PlayerUiState
import com.liuguang.music.ui.Detail
import com.liuguang.music.ui.components.Artwork
import com.liuguang.music.ui.components.EmptyLibrary
import com.liuguang.music.ui.components.PillButton
import com.liuguang.music.ui.components.SegmentedControl
import com.liuguang.music.ui.components.SongRow
import com.liuguang.music.ui.components.SpringIconButton
import com.liuguang.music.ui.motion.LocalMotionScale
import com.liuguang.music.ui.motion.enterStagger
import com.liuguang.music.ui.motion.pressScale
import com.liuguang.music.ui.motion.M3
import com.liuguang.music.ui.motion.MotionBounce
import com.liuguang.music.ui.motion.MotionSpeed
import com.liuguang.music.ui.motion.sharedAxisXEnter
import com.liuguang.music.ui.motion.sharedAxisXExit

@Composable
fun LibraryScreen(
    songs: List<Song>,
    playlists: List<Playlist>,
    sortOrder: SortOrder,
    playerState: PlayerUiState,
    onOpenSearch: () -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onSongMenu: (Song) -> Unit,
    onOpenDetail: (Detail) -> Unit,
    onSortClick: () -> Unit,
    onNewPlaylist: () -> Unit,
    onPlaylistMenu: (Playlist) -> Unit,
    onImportSongs: () -> Unit,
    onAddFolder: () -> Unit,
    onScanLocal: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val topPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = remember { LibTab.entries.toList() }
    val motion = LocalMotionScale.current
    val albums = remember(songs) { songs.groupBy { it.album }.toList().sortedBy { it.first.lowercase() } }
    val artists = remember(songs, playerState.current?.id) {
        songs.groupBy { it.artist }.toList().sortedBy { it.first.lowercase() }
    }
    val sorted = remember(songs, sortOrder) { sortSongs(songs, sortOrder) }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = topPad + 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("曲库", style = MaterialTheme.typography.headlineLarge, color = scheme.onBackground)
                Text(
                    "${songs.size} 首歌曲 · ${albums.size} 张专辑 · ${artists.size} 位艺术家",
                    style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                )
            }
            SpringIconButton(Icons.Rounded.Search, "搜索", onOpenSearch, bgColor = scheme.surfaceContainerHigh, size = 44.dp)
        }
        Spacer(Modifier.height(14.dp))
        SegmentedControl(
            options = tabs.map { it.label },
            selected = tab,
            onSelect = { tab = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        )
        Spacer(Modifier.height(6.dp))
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                sharedAxisXEnter(dir, motion) togetherWith sharedAxisXExit(dir, motion)
            },
            label = "libTab",
            modifier = Modifier.weight(1f),
        ) { t ->
            if (songs.isEmpty() && t != LibTab.PLAYLISTS.ordinal) {
                Box(Modifier.fillMaxSize().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
                    EmptyLibrary(onImport = onImportSongs, onAddFolder = onAddFolder, onScanLocal = onScanLocal)
                }
            } else {
                when (tabs[t]) {
                    LibTab.SONGS -> SongsTab(sorted, sortOrder, playerState, onPlaySong, onSongMenu, onSortClick)
                    LibTab.ALBUMS -> AlbumsTab(albums, onOpenDetail)
                    LibTab.ARTISTS -> ArtistsTab(artists, onOpenDetail)
                    LibTab.PLAYLISTS -> PlaylistsTab(playlists, songs, onNewPlaylist, onOpenDetail, onPlaylistMenu)
                }
            }
        }
    }
}

@Composable
private fun SongsTab(
    songs: List<Song>,
    sortOrder: SortOrder,
    playerState: PlayerUiState,
    onPlaySong: (Song, List<Song>) -> Unit,
    onSongMenu: (Song) -> Unit,
    onSortClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 22.dp, end = 16.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("共 ${songs.size} 首", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            PillButton(
                text = sortOrder.label, onClick = onSortClick, icon = Icons.Rounded.Sort,
                containerColor = scheme.surfaceContainerHigh, contentColor = scheme.onSurface,
                height = 38.dp, horizontalPadding = 14.dp,
            )
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 220.dp),
        ) {
            itemsIndexed(songs, key = { _, s -> s.id }) { i, s ->
                SongRow(
                    song = s,
                    isCurrent = playerState.current?.id == s.id,
                    isPlaying = playerState.isPlaying,
                    onClick = { onPlaySong(s, songs) },
                    onMore = { onSongMenu(s) },
                    index = i,
                    modifier = Modifier.animateItem(M3.spatial(MotionSpeed.Default, MotionBounce.Subtle, 1f))
                        .enterStagger(i % 14, baseDelayMs = 20, maxIndex = 9),
                )
            }
        }
    }
}

@Composable
private fun AlbumsTab(albums: List<Pair<String, List<Song>>>, onOpenDetail: (Detail) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 220.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        itemsIndexed(albums, key = { _, a -> a.first }) { i, (album, list) ->
            val interaction = remember { MutableInteractionSource() }
            Column(
                modifier = Modifier
                    .animateItem(M3.spatial(MotionSpeed.Default, MotionBounce.Subtle, 1f))
                    .pressScale(interaction, 0.93f)
                    .clickable(interactionSource = interaction, indication = ripple(), onClick = { onOpenDetail(Detail.AlbumDetail(album)) })
                    .enterStagger(i % 10, baseDelayMs = 28)
                    .padding(horizontal = 2.dp, vertical = 2.dp),
            ) {
                Artwork(list.firstNotNullOfOrNull { it.artUri }, Modifier.fillMaxWidth().aspectRatio(1f), cornerRadius = 26.dp)
                Spacer(Modifier.height(8.dp))
                Text(album, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${list.first().artist} · ${list.size} 首", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ArtistsTab(artists: List<Pair<String, List<Song>>>, onOpenDetail: (Detail) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 220.dp),
    ) {
        itemsIndexed(artists, key = { _, a -> a.first }) { i, (artist, list) ->
            val interaction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .animateItem(M3.spatial(MotionSpeed.Default, MotionBounce.Subtle, 1f))
                    .fillMaxWidth()
                    .enterStagger(i % 12, baseDelayMs = 24)
                    .pressScale(interaction, 0.97f)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(interactionSource = interaction, indication = ripple(), onClick = { onOpenDetail(Detail.ArtistDetail(artist)) })
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Artwork(list.firstNotNullOfOrNull { it.artUri }, Modifier.size(54.dp), shape = RoundedCornerShape(50), iconFraction = 0.4f)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(artist, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${list.size} 首歌曲 · ${list.map { it.album }.distinct().size} 张专辑", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
                Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = null, tint = scheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun PlaylistsTab(
    playlists: List<Playlist>,
    songs: List<Song>,
    onNewPlaylist: () -> Unit,
    onOpenDetail: (Detail) -> Unit,
    onPlaylistMenu: (Playlist) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val songMap = remember(songs) { songs.associateBy { it.id } }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 220.dp),
    ) {
        item {
            val interaction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .animateItem(M3.spatial(MotionSpeed.Default, MotionBounce.Subtle, 1f))
                    .fillMaxWidth()
                    .pressScale(interaction, 0.97f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(scheme.primaryContainer.copy(alpha = 0.55f))
                    .clickable(interactionSource = interaction, indication = ripple(), onClick = onNewPlaylist)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(54.dp).clip(RoundedCornerShape(18.dp)).background(scheme.primary),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Add, contentDescription = null, tint = scheme.onPrimary) }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("新建歌单", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                    Text("把喜欢的歌整理到一起", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
            }
        }
        itemsIndexed(playlists, key = { _, p -> p.id }) { i, pl ->
            val existing = pl.songIds.mapNotNull { songMap[it] }
            val interaction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .animateItem(M3.spatial(MotionSpeed.Default, MotionBounce.Subtle, 1f))
                    .fillMaxWidth()
                    .enterStagger(i + 1, baseDelayMs = 28)
                    .pressScale(interaction, 0.97f)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(interactionSource = interaction, indication = ripple(), onClick = { onOpenDetail(Detail.PlaylistDetail(pl.id)) })
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val art = existing.firstNotNullOfOrNull { it.artUri }
                if (art != null) {
                    Artwork(art, Modifier.size(54.dp), cornerRadius = 18.dp)
                } else {
                    Box(
                        Modifier.size(54.dp).clip(RoundedCornerShape(18.dp)).background(scheme.tertiaryContainer),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = scheme.onTertiaryContainer) }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(pl.name, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${existing.size} 首歌曲", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
                SpringIconButton(Icons.Rounded.MoreVert, "歌单操作", { onPlaylistMenu(pl) }, tint = scheme.onSurfaceVariant, size = 38.dp, iconSize = 20.dp)
            }
        }
    }
}

