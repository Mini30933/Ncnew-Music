package com.liuguang.music.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liuguang.music.data.Playlist
import com.liuguang.music.data.Song
import com.liuguang.music.play.PlayerUiState
import com.liuguang.music.ui.Detail
import com.liuguang.music.ui.components.Artwork
import com.liuguang.music.ui.components.EmptyLibrary
import com.liuguang.music.ui.components.PillButton
import com.liuguang.music.ui.components.SectionHeader
import com.liuguang.music.ui.components.SongRow
import com.liuguang.music.ui.components.SpringIconButton
import com.liuguang.music.ui.motion.LocalMotionScale
import com.liuguang.music.ui.motion.enterStagger
import com.liuguang.music.ui.motion.popIn
import com.liuguang.music.ui.motion.pressScale
import com.liuguang.music.ui.theme.blend
import com.liuguang.music.ui.motion.M3
import com.liuguang.music.ui.motion.MotionBounce
import com.liuguang.music.ui.motion.MotionSpeed
import androidx.compose.ui.draw.shadow

private fun greeting(): String {
    val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    return when {
        h < 5 -> "夜深了"
        h < 9 -> "早上好"
        h < 12 -> "上午好"
        h < 14 -> "中午好"
        h < 18 -> "下午好"
        else -> "晚上好"
    }
}

@Composable
fun HomeScreen(
    songs: List<Song>,
    playlists: List<Playlist>,
    favorites: Set<String>,
    playCounts: Map<String, Int>,
    playerState: PlayerUiState,
    onOpenPlayer: () -> Unit,
    onOpenSearch: () -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onPlayAll: (List<Song>, Boolean) -> Unit,
    onTogglePlay: () -> Unit,
    onSongMenu: (Song) -> Unit,
    onOpenDetail: (Detail) -> Unit,
    onOpenSettings: () -> Unit,
    onViewAllSongs: () -> Unit,
    onImportSongs: () -> Unit,
    onAddFolder: () -> Unit,
    onScanLocal: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val topPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val recent = remember(songs) { songs.sortedByDescending { it.dateAdded }.take(10) }
    val frequent = remember(songs, playCounts) {
        songs.sortedWith(compareByDescending<Song> { playCounts[it.id] ?: 0 }.thenBy { it.title.lowercase() }).take(6)
    }
    val hasHistory = playCounts.isNotEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = topPad + 14.dp, bottom = 220.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth().enterStagger(0), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(greeting(), style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                    Spacer(Modifier.height(2.dp))
                    Text("想听点什么？", style = MaterialTheme.typography.headlineLarge, color = scheme.onBackground)
                }
                SpringIconButton(
                    icon = Icons.Rounded.Tune, contentDescription = "设置", onClick = onOpenSettings,
                    bgColor = scheme.surfaceContainerHigh, tint = scheme.onSurface, size = 46.dp,
                )
            }
        }

        item {
            Spacer(Modifier.height(16.dp))
            SearchBar(onClick = onOpenSearch, modifier = Modifier.enterStagger(1))
        }

        item {
            Spacer(Modifier.height(18.dp))
            Box(Modifier.enterStagger(2)) {
                if (songs.isEmpty()) {
                    Surface(shape = RoundedCornerShape(32.dp), color = scheme.surfaceContainerLow) {
                        EmptyLibrary(
                            onImport = onImportSongs, onAddFolder = onAddFolder, onScanLocal = onScanLocal,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 28.dp),
                            compact = true,
                        )
                    }
                } else {
                    HeroCard(
                        songs = songs,
                        current = playerState.current,
                        isPlaying = playerState.isPlaying,
                        onOpen = { if (playerState.current != null) onOpenPlayer() else onPlayAll(songs, false) },
                        onToggle = {
                            if (playerState.current != null) onTogglePlay() else onPlayAll(songs, false)
                        },
                    )
                }
            }
        }

        if (songs.isNotEmpty()) {
            item {
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().enterStagger(3),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PillButton("全部播放", { onPlayAll(songs, false) }, Modifier.weight(1f), icon = Icons.Rounded.PlayArrow, horizontalPadding = 6.dp)
                    PillButton(
                        "随机播放", { onPlayAll(songs, true) }, Modifier.weight(1f), icon = Icons.Rounded.Shuffle,
                        containerColor = scheme.secondaryContainer, contentColor = scheme.onSecondaryContainer, horizontalPadding = 6.dp,
                    )
                    PillButton(
                        "我的收藏", { onOpenDetail(Detail.Favorites) }, Modifier.weight(1f), icon = Icons.Rounded.Favorite,
                        containerColor = scheme.tertiaryContainer, contentColor = scheme.onTertiaryContainer, horizontalPadding = 6.dp,
                    )
                }
            }

            item {
                Spacer(Modifier.height(16.dp))
                StatsStrip(songs, modifier = Modifier.enterStagger(4))
            }

            item {
                Spacer(Modifier.height(24.dp))
                SectionHeader(
                    "最近添加", subtitle = "新鲜入库的旋律",
                    action = "查看全部", onAction = onViewAllSongs,
                    modifier = Modifier.enterStagger(5),
                )
            }
            item {
                Spacer(Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    itemsIndexed(recent, key = { _, s -> s.id }) { i, s ->
                        RecentCard(
                            song = s,
                            isCurrent = playerState.current?.id == s.id,
                            isPlaying = playerState.isPlaying,
                            onClick = { onPlaySong(s, songs) },
                            modifier = Modifier.enterStagger(i, baseDelayMs = 34, maxIndex = 6),
                        )
                    }
                }
            }

            if (frequent.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(24.dp))
                    SectionHeader(
                        if (hasHistory) "常听歌曲" else "随便听听",
                        subtitle = if (hasHistory) "按你的播放次数排序" else "从曲库里挑几首",
                        modifier = Modifier.enterStagger(6),
                    )
                }
                itemsIndexed(frequent, key = { _, s -> "freq_${s.id}" }) { i, s ->
                    Spacer(Modifier.height(if (i == 0) 10.dp else 0.dp))
                    SongRow(
                        song = s,
                        isCurrent = playerState.current?.id == s.id,
                        isPlaying = playerState.isPlaying,
                        onClick = { onPlaySong(s, frequent) },
                        onMore = { onSongMenu(s) },
                        index = i,
                        modifier = Modifier.animateItem(M3.spatial(MotionSpeed.Default, MotionBounce.Subtle, 1f))
                            .enterStagger(i + 2),
                    )
                }
            }

            item {
                Spacer(Modifier.height(22.dp))
                SectionHeader(
                    "全部歌曲", subtitle = "共 ${songs.size} 首",
                    action = "播放全部", onAction = { onPlayAll(songs, false) },
                    modifier = Modifier.enterStagger(6),
                )
                Spacer(Modifier.height(8.dp))
            }
            itemsIndexed(songs.take(40), key = { _, s -> "home_${s.id}" }) { i, s ->
                SongRow(
                    song = s,
                    isCurrent = playerState.current?.id == s.id,
                    isPlaying = playerState.isPlaying,
                    onClick = { onPlaySong(s, songs) },
                    onMore = { onSongMenu(s) },
                    modifier = Modifier.animateItem(M3.spatial(MotionSpeed.Default, MotionBounce.Subtle, 1f))
                        .enterStagger(i, baseDelayMs = 22, maxIndex = 8),
                )
            }
            if (songs.size > 40) {
                item {
                    Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) {
                        PillButton(
                            "查看全部 ${songs.size} 首", onViewAllSongs, icon = Icons.Rounded.GraphicEq,
                            containerColor = scheme.secondaryContainer, contentColor = scheme.onSecondaryContainer,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchBar(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Surface(
        modifier = modifier.fillMaxWidth().height(54.dp).pressScale(interaction, 0.97f),
        shape = RoundedCornerShape(27.dp),
        color = scheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.fillMaxSize().clickable(interactionSource = interaction, indication = ripple(), role = androidx.compose.ui.semantics.Role.Button, onClick = onClick).padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Text("搜索歌曲、艺术家、专辑", style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun HeroCard(
    songs: List<Song>,
    current: Song?,
    isPlaying: Boolean,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val motion = LocalMotionScale.current
    val song = current ?: songs.firstOrNull() ?: return
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 0.972f else 1f, spring(dampingRatio = 0.5f, stiffness = 480f * motion), label = "heroPress")
    val glow = rememberInfiniteTransition(label = "heroGlow")
    val drift by glow.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(5200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "heroDrift",
    )
    val shape = RoundedCornerShape(32.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .graphicsLayer { scaleX = press; scaleY = press }
            .clip(shape)
            .background(Brush.linearGradient(listOf(scheme.primaryContainer, blend(scheme.primaryContainer, scheme.tertiaryContainer, 0.6f), scheme.tertiaryContainer)))
            .clickable(interactionSource = interaction, indication = ripple(color = scheme.onPrimaryContainer), onClick = onOpen),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(scheme.primary.copy(alpha = 0.22f), radius = size.height * 0.72f, center = Offset(size.width * (0.88f + 0.04f * drift), size.height * (0.16f - 0.08f * drift)))
            drawCircle(scheme.tertiary.copy(alpha = 0.28f), radius = size.height * 0.55f, center = Offset(size.width * (0.66f - 0.05f * drift), size.height * (0.98f + 0.04f * drift)))
            drawCircle(Color.White.copy(alpha = 0.12f), radius = size.height * 0.34f, center = Offset(size.width * (0.2f + 0.08f * drift), size.height * 0.05f))
        }
        Row(Modifier.fillMaxSize().padding(22.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(
                        if (current != null) "继续聆听" else "开始聆听",
                        style = MaterialTheme.typography.labelLarge, color = scheme.onPrimaryContainer.copy(alpha = 0.72f),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        song.title, style = MaterialTheme.typography.headlineSmall, color = scheme.onPrimaryContainer,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        song.artist, style = MaterialTheme.typography.bodyMedium, color = scheme.onPrimaryContainer.copy(alpha = 0.78f),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                PillButton(
                    text = if (isPlaying && current != null) "暂停" else "播放",
                    onClick = onToggle,
                    icon = if (isPlaying && current != null) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    containerColor = scheme.primary, contentColor = scheme.onPrimary,
                    height = 42.dp, horizontalPadding = 16.dp,
                )
            }
            Spacer(Modifier.width(14.dp))
            Box(
                Modifier
                    .size(118.dp)
                    .graphicsLayer { rotationZ = -4f + 8f * drift }
                    .shadow(18.dp, RoundedCornerShape(26.dp), clip = false)
                    .clip(RoundedCornerShape(26.dp)),
            ) {
                Artwork(song.artUri, Modifier.fillMaxSize(), cornerRadius = 26.dp)
            }
        }
    }
}

@Composable
private fun StatsStrip(songs: List<Song>, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val albums = remember(songs) { songs.map { it.album }.distinct().size }
    val artists = remember(songs) { songs.map { it.artist }.distinct().size }
    val totalMs = remember(songs) { songs.sumOf { it.durationMs } }
    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(26.dp), color = scheme.surfaceContainerLow) {
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            StatCell("歌曲", "${songs.size}", Modifier.weight(1f))
            StatDivider()
            StatCell("专辑", "$albums", Modifier.weight(1f))
            StatDivider()
            StatCell("艺术家", "$artists", Modifier.weight(1f))
            StatDivider()
            StatCell("总时长", com.liuguang.music.ui.components.formatTotalDuration(totalMs).replace(" ", ""), Modifier.weight(1.2f))
        }
    }
}

@Composable
private fun StatCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun StatDivider() {
    Box(Modifier.width(1.dp).height(26.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)))
}

@Composable
private fun RecentCard(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .width(140.dp)
            .pressScale(interaction, 0.93f)
            .clip(RoundedCornerShape(26.dp))
            .clickable(interactionSource = interaction, indication = ripple(), onClick = onClick),
    ) {
        Box {
            Artwork(song.artUri, Modifier.size(140.dp), cornerRadius = 26.dp)
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(9.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(scheme.primary.copy(alpha = 0.94f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (isCurrent && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null, tint = scheme.onPrimary, modifier = Modifier.size(21.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(song.title, style = MaterialTheme.typography.titleSmall, color = if (isCurrent) scheme.primary else scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(song.artist, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}