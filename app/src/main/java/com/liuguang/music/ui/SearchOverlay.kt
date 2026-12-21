package com.liuguang.music.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liuguang.music.data.Song
import com.liuguang.music.data.filterSongs
import com.liuguang.music.ui.components.Artwork
import com.liuguang.music.ui.components.SongRow
import com.liuguang.music.ui.components.SpringIconButton
import com.liuguang.music.ui.motion.enterStagger
import kotlinx.coroutines.delay
import com.liuguang.music.ui.motion.M3
import com.liuguang.music.ui.motion.MotionBounce
import com.liuguang.music.ui.motion.MotionSpeed

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SearchOverlay(
    songs: List<Song>,
    onClose: () -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onSongMenu: (Song) -> Unit,
    onOpenDetail: (Detail) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        delay(150)
        runCatching { focus.requestFocus() }
        keyboard?.show()
    }
    val close: () -> Unit = {
        keyboard?.hide()
        onClose()
    }
    BackHandler(onBack = close)

    val q = query.trim().lowercase()
    val results = remember(query, songs) { filterSongs(songs, query) }
    val albums = remember(q, songs) {
        if (q.isEmpty()) emptyList()
        else songs.filter { it.album != "未知专辑" && it.album.lowercase().contains(q) }.groupBy { it.album }.toList()
    }
    val artists = remember(q, songs) {
        if (q.isEmpty()) emptyList()
        else songs.filter { it.artist != "未知艺术家" && it.artist.lowercase().contains(q) }.groupBy { it.artist }.toList()
    }

    Column(Modifier.fillMaxSize().background(scheme.background).systemBarsPadding().imePadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 16.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SpringIconButton(Icons.Rounded.ArrowBack, "返回", close, bgColor = scheme.surfaceContainerHigh, size = 46.dp)
            Spacer(Modifier.width(10.dp))
            Surface(shape = RoundedCornerShape(27.dp), color = scheme.surfaceContainerHigh, modifier = Modifier.weight(1f).height(52.dp)) {
                Row(Modifier.fillMaxSize().padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text("搜索歌曲、艺术家、专辑", style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant, maxLines = 1)
                        }
                        BasicTextField(
                            value = query, onValueChange = { query = it }, singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
                            cursorBrush = SolidColor(scheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                            modifier = Modifier.fillMaxWidth().focusRequester(focus),
                        )
                    }
                    if (query.isNotEmpty()) {
                        SpringIconButton(Icons.Rounded.Close, "清空", { query = "" }, tint = scheme.onSurfaceVariant, size = 36.dp, iconSize = 18.dp)
                    }
                }
            }
        }

        if (q.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(92.dp).clip(RoundedCornerShape(50)).background(scheme.primaryContainer.copy(alpha = 0.6f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(40.dp))
                }
                Spacer(Modifier.height(16.dp))
                Text("搜点什么？", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface)
                Spacer(Modifier.height(6.dp))
                Text(
                    "输入歌名、艺术家或专辑的关键词\n曲库里的内容会立刻出现在这里",
                    style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyColumn(
                state = rememberLazyListState(),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 40.dp),
            ) {
                item {
                    ResultHeader("歌曲", "${results.size} 首")
                }
                if (results.isEmpty()) {
                    item {
                        Text(
                            "没有找到和“${query.trim()}”相关的歌曲",
                            style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        )
                    }
                }
                itemsIndexed(results.take(40), key = { _, s -> "sr_${s.id}" }) { i, s ->
                    SongRow(
                        song = s, isCurrent = false, isPlaying = false,
                        onClick = { onPlaySong(s, results) }, onMore = { onSongMenu(s) },
                        modifier = Modifier.animateItem(M3.spatial(MotionSpeed.Default, MotionBounce.Subtle, 1f))
                            .enterStagger(i % 10, baseDelayMs = 18),
                    )
                }
                if (albums.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(8.dp))
                        ResultHeader("专辑", "${albums.size} 张")
                    }
                    itemsIndexed(albums, key = { _, a -> "sa_${a.first}" }) { _, (album, list) ->
                        SearchGroupRow(
                            artUri = list.firstNotNullOfOrNull { it.artUri },
                            title = album, subtitle = "${list.first().artist} · ${list.size} 首", round = false,
                        ) { onOpenDetail(Detail.AlbumDetail(album)) }
                    }
                }
                if (artists.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(8.dp))
                        ResultHeader("艺术家", "${artists.size} 位")
                    }
                    itemsIndexed(artists, key = { _, a -> "ss_${a.first}" }) { _, (artist, list) ->
                        SearchGroupRow(
                            artUri = list.firstNotNullOfOrNull { it.artUri },
                            title = artist, subtitle = "${list.size} 首歌曲", round = true,
                        ) { onOpenDetail(Detail.ArtistDetail(artist)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultHeader(title: String, badge: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
        Text(badge, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SearchGroupRow(
    artUri: String?,
    title: String,
    subtitle: String,
    round: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(interactionSource = interaction, indication = ripple(), onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (round) Artwork(artUri, Modifier.size(46.dp), shape = RoundedCornerShape(50), iconFraction = 0.42f)
        else Artwork(artUri, Modifier.size(46.dp), cornerRadius = 14.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = null, tint = scheme.onSurfaceVariant)
    }
}