package com.liuguang.music.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liuguang.music.data.FolderEntry
import com.liuguang.music.data.Song
import com.liuguang.music.ui.Detail
import com.liuguang.music.ui.components.Artwork
import com.liuguang.music.ui.components.EmptyLibrary
import com.liuguang.music.ui.components.SpringIconButton
import com.liuguang.music.ui.components.formatBytes
import com.liuguang.music.ui.motion.enterStagger
import com.liuguang.music.ui.motion.pressScale

@Composable
fun FoldersScreen(
    songs: List<Song>,
    folders: List<FolderEntry>,
    onAddFolder: () -> Unit,
    onImportSongs: () -> Unit,
    onScanLocal: () -> Unit,
    onOpenDetail: (Detail) -> Unit,
    onFolderMenu: (FolderEntry) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val topPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    // 本机音乐按目录分组
    val localGroups = remember(songs) {
        songs.filter { it.folderKey.startsWith("mediastore|") }
            .groupBy { it.folder }
            .toList()
            .sortedByDescending { it.second.size }
    }
    val imported = remember(songs) { songs.filter { it.folderKey == "imported" } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = topPad + 14.dp, bottom = 220.dp),
    ) {
        item {
            Column(Modifier.enterStagger(0)) {
                Text("文件夹", style = MaterialTheme.typography.headlineLarge, color = scheme.onBackground)
                Text("浏览手机里的本地音乐，按目录整理", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
        }

        if (songs.isEmpty() && folders.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(top = 24.dp), contentAlignment = Alignment.Center) {
                    EmptyLibrary(onImport = onImportSongs, onAddFolder = onAddFolder, onScanLocal = onScanLocal, compact = true)
                }
            }
        } else {
            item {
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FolderActionCard(
                        title = "添加文件夹", subtitle = "连子目录一起扫描",
                        icon = Icons.Rounded.FolderOpen, onClick = onAddFolder,
                        colors = listOf(scheme.primaryContainer, scheme.secondaryContainer),
                        modifier = Modifier.weight(1f).enterStagger(1),
                    )
                    FolderActionCard(
                        title = "导入歌曲", subtitle = "一次多选音频文件",
                        icon = Icons.Rounded.Add, onClick = onImportSongs,
                        colors = listOf(scheme.tertiaryContainer, scheme.primaryContainer),
                        modifier = Modifier.weight(1f).enterStagger(2),
                    )
                }
            }
            item {
                Spacer(Modifier.height(12.dp))
                val interaction = remember { MutableInteractionSource() }
                Surface(
                    modifier = Modifier.fillMaxWidth().enterStagger(3).pressScale(interaction, 0.975f),
                    shape = RoundedCornerShape(24.dp),
                    color = scheme.surfaceContainerHigh,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(interactionSource = interaction, indication = ripple(), onClick = onScanLocal).padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("扫描本机音乐", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                            Text("读取系统媒体库，自动整理本机所有音频", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        }
                        Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = null, tint = scheme.onSurfaceVariant)
                    }
                }
            }

            if (folders.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(24.dp))
                    SectionTitle("已添加的文件夹", "${folders.size} 个", Modifier.enterStagger(2))
                }
                itemsIndexed(folders, key = { _, f -> f.uri }) { i, entry ->
                    val list = remember(songs, entry.uri) { songs.filter { it.folderKey.startsWith("${entry.uri}|") } }
                    FolderCard(
                        name = entry.name,
                        subtitle = "${list.size} 首歌曲 · ${formatBytes(list.sumOf { it.sizeBytes })}",
                        artUri = list.firstNotNullOfOrNull { it.artUri },
                        accentColor = scheme.primary,
                        onClick = { onOpenDetail(Detail.FolderDetail("${entry.uri}|", entry.name, "已添加的文件夹")) },
                        onMore = { onFolderMenu(entry) },
                        modifier = Modifier.enterStagger(i + 2, baseDelayMs = 34),
                    )
                }
            }

            if (imported.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(24.dp))
                    SectionTitle("已导入的歌曲", "${imported.size} 首", Modifier.enterStagger(3))
                }
                item {
                    FolderCard(
                        name = "已导入歌曲",
                        subtitle = "${imported.size} 首歌曲 · ${formatBytes(imported.sumOf { it.sizeBytes })}",
                        artUri = imported.firstNotNullOfOrNull { it.artUri },
                        accentColor = scheme.tertiary,
                        onClick = { onOpenDetail(Detail.FolderDetail("imported", "已导入歌曲", "通过文件选择器导入")) },
                        modifier = Modifier.enterStagger(4, baseDelayMs = 34),
                    )
                }
            }

            if (localGroups.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(24.dp))
                    SectionTitle("本机音乐文件夹", "${localGroups.size} 个目录", Modifier.enterStagger(4))
                }
                itemsIndexed(localGroups, key = { _, g -> "local_${g.first}" }) { i, (path, list) ->
                    val name = path.substringAfterLast('/').ifBlank { "内部存储" }
                    FolderCard(
                        name = name,
                        subtitle = "$path · ${list.size} 首",
                        artUri = list.firstNotNullOfOrNull { it.artUri },
                        accentColor = scheme.secondary,
                        onClick = { onOpenDetail(Detail.FolderDetail("folder:${list.first().folderKey}", name, path)) },
                        modifier = Modifier.enterStagger(i + 4, baseDelayMs = 30, maxIndex = 8),
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String, badge: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(start = 4.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
        Text(badge, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun FolderActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    colors: List<Color>,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .height(132.dp)
            .pressScale(interaction, 0.95f)
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(colors))
            .clickable(interactionSource = interaction, indication = ripple(color = scheme.onPrimaryContainer), role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(scheme.surface.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(22.dp))
        }
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = scheme.onPrimaryContainer)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onPrimaryContainer.copy(alpha = 0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun FolderCard(
    name: String,
    subtitle: String,
    artUri: String?,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onMore: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Surface(
        modifier = modifier.fillMaxWidth().pressScale(interaction, 0.975f),
        shape = RoundedCornerShape(26.dp),
        color = scheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(interactionSource = interaction, indication = ripple(), onClick = onClick).padding(start = 12.dp, end = if (onMore != null) 4.dp else 14.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (artUri != null) {
                Box {
                    Artwork(artUri, Modifier.size(52.dp), cornerRadius = 17.dp)
                    Box(
                        Modifier.align(Alignment.BottomEnd).padding(3.dp).size(20.dp).clip(RoundedCornerShape(7.dp)).background(scheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.Folder, contentDescription = null, tint = accentColor, modifier = Modifier.size(13.dp)) }
                }
            } else {
                Box(Modifier.size(52.dp).clip(RoundedCornerShape(17.dp)).background(Brush.linearGradient(listOf(accentColor.copy(alpha = 0.9f), accentColor.copy(alpha = 0.55f)))), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (onMore != null) {
                SpringIconButton(Icons.Rounded.MoreVert, "文件夹操作", onMore, tint = scheme.onSurfaceVariant, size = 38.dp, iconSize = 20.dp)
            } else {
                Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = null, tint = scheme.onSurfaceVariant)
            }
        }
    }
}

