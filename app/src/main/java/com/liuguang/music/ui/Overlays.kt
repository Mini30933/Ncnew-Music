package com.liuguang.music.ui

import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.updateTransition
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import com.liuguang.music.AppViewModel
import com.liuguang.music.BuildConfig
import com.liuguang.music.data.FolderEntry
import com.liuguang.music.data.LrcParser
import com.liuguang.music.data.Playlist
import com.liuguang.music.data.Song
import com.liuguang.music.data.SortOrder
import com.liuguang.music.play.PlayerUiState
import com.liuguang.music.ui.components.ActionRow
import com.liuguang.music.ui.components.Artwork
import com.liuguang.music.ui.components.EqBars
import com.liuguang.music.ui.components.SpringIconButton
import com.liuguang.music.ui.components.formatTime
import com.liuguang.music.ui.motion.LocalMotionScale
import com.liuguang.music.ui.motion.popOnChange
import com.liuguang.music.ui.motion.pressScale
import com.liuguang.music.ui.theme.blend
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import com.liuguang.music.ui.motion.M3
import com.liuguang.music.ui.motion.MotionBounce
import com.liuguang.music.ui.motion.MotionSpeed

/** 所有弹窗与底部面板的类型定义 */
sealed interface Modal {
    data class SongMenu(val song: Song, val playlistId: String? = null) : Modal
    data class AddToPlaylist(val song: Song) : Modal
    data class Queue(val anchor: Long = 0) : Modal
    data object Lyrics : Modal
    data object SortSheet : Modal
    data class NewPlaylist(val pendingSongId: String? = null) : Modal
    data class RenamePlaylist(val id: String, val oldName: String) : Modal
    data class Confirm(val title: String, val text: String, val actionLabel: String, val onConfirm: () -> Unit) : Modal
    data class PlaylistMenu(val id: String, val name: String) : Modal
    data object SleepTimer : Modal
    data object About : Modal
    data class FolderMenu(val entry: FolderEntry) : Modal
    data object PlayerMore : Modal
}

/** 管理弹窗的显示内容与弹簧退场动画（内容保留到退场结束） */
@Stable
class ModalController {
    var current by mutableStateOf<Modal?>(null)
        private set
    var visible by mutableStateOf(false)
        private set
    var key by mutableIntStateOf(0)
        private set

    fun show(m: Modal) {
        current = m
        key++
        visible = true
    }

    fun dismiss() {
        visible = false
    }
}

@Composable
fun ModalLayer(
    controller: ModalController,
    vm: AppViewModel,
    state: PlayerUiState,
    songs: List<Song>,
    playlists: List<Playlist>,
    favorites: Set<String>,
    sortOrder: SortOrder,
    onOpenPlayer: () -> Unit,
) {
    val cur = controller.current ?: return
    val visible = controller.visible
    if (visible) {
        BackHandler { controller.dismiss() }
    }
    val dismiss: () -> Unit = { controller.dismiss() }
    val isSheet = when (cur) {
        is Modal.SongMenu, is Modal.AddToPlaylist, is Modal.Queue, Modal.Lyrics, is Modal.SortSheet,
        is Modal.PlaylistMenu, is Modal.FolderMenu, Modal.SleepTimer, Modal.PlayerMore -> true
        else -> false
    }
    if (isSheet) {
        val tall = cur is Modal.Queue || cur is Modal.Lyrics
        SheetHost(controller.key, visible, dismiss, tall) {
            when (cur) {
                is Modal.SongMenu -> SongMenuBody(cur, vm, controller, favorites, onOpenPlayer)
                is Modal.AddToPlaylist -> AddToPlaylistBody(cur, vm, controller, playlists, songs)
                is Modal.Queue -> QueueBody(vm, state)
                Modal.Lyrics -> LyricsBody(state.current, state)
                is Modal.SortSheet -> SortBody(sortOrder, vm, controller)
                is Modal.PlaylistMenu -> PlaylistMenuBody(cur, vm, controller)
                is Modal.FolderMenu -> FolderMenuBody(cur, vm, controller)
                Modal.SleepTimer -> SleepBody(vm, state, controller)
                Modal.PlayerMore -> PlayerMoreBody(vm, state, favorites, controller)
                else -> {}
            }
        }
    } else {
        DialogHost(controller.key, visible, dismiss) {
            when (cur) {
                is Modal.NewPlaylist -> NewPlaylistBody(cur, vm, controller)
                is Modal.RenamePlaylist -> RenamePlaylistBody(cur, vm, controller)
                is Modal.Confirm -> ConfirmBody(cur, controller)
                Modal.About -> AboutBody(controller)
                else -> {}
            }
        }
    }
}

// ======================= 弹窗/面板的弹簧容器 =======================

@Composable
private fun DialogHost(
    animationKey: Int,
    visible: Boolean,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    key(animationKey) {
        val motion = LocalMotionScale.current
        // 用 Animatable 从 0 起步：首次组合就能播入场动画（updateTransition 首次组合会直接停在目标值，看起来像"瞬间弹出"）
        val prog = remember { Animatable(0f) }
        LaunchedEffect(visible) {
            if (visible) prog.animateTo(1f, M3.spatial(MotionSpeed.Default, MotionBounce.Bouncy, motion))
            else prog.animateTo(0f, M3.spatial(MotionSpeed.Fast, MotionBounce.None, motion))
        }
        val p = prog.value
        val scrim = p.coerceIn(0f, 1f)
        if (visible || p > 0.001f) {
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier.fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.52f * scrim.coerceIn(0f, 1f)))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = visible, onClick = onDismiss),
                )
                Box(Modifier.fillMaxSize().padding(horizontal = 26.dp).imePadding(), contentAlignment = Alignment.Center) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 420.dp)
                            .graphicsLayer {
                                val q = p.coerceIn(0f, 1.3f)
                                alpha = p.coerceIn(0f, 1f)
                                val s = 0.86f + 0.14f * q
                                scaleX = s
                                scaleY = s
                                translationY = (1f - q) * 120.dp.toPx()
                            },
                        shape = RoundedCornerShape(32.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        tonalElevation = 6.dp,
                        shadowElevation = 28.dp,
                    ) {
                        Column(Modifier.padding(24.dp), content = content)
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetHost(
    animationKey: Int,
    visible: Boolean,
    onDismiss: () -> Unit,
    tall: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    key(animationKey) {
        val motion = LocalMotionScale.current
        val scheme = MaterialTheme.colorScheme
        // 同样用 Animatable 从 0 起步，保证每次打开都真的从屏幕底部升上来
        val prog = remember { Animatable(0f) }
        LaunchedEffect(visible) {
            if (visible) prog.animateTo(1f, M3.spatial(MotionSpeed.Default, MotionBounce.Subtle, motion))
            else prog.animateTo(0f, M3.spatial(MotionSpeed.Fast, MotionBounce.None, motion))
        }
        val p = prog.value
        val scrim = p.coerceIn(0f, 1f)
        val drag = remember { Animatable(0f) }
        val scope = rememberCoroutineScope()
        val dragThreshold = with(LocalDensity.current) { 110.dp.toPx() }
        val dragState = rememberDraggableState { d ->
            scope.launch { drag.snapTo((drag.value + d).coerceAtLeast(0f)) }
        }
        if (visible || p > 0.001f) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val hPx = constraints.maxHeight.toFloat()
                Box(
                    Modifier.fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.48f * scrim.coerceIn(0f, 1f)))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = visible, onClick = onDismiss),
                )
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .then(if (tall) Modifier.fillMaxHeight(0.88f) else Modifier)
                        .graphicsLayer { translationY = ((1f - p.coerceAtMost(1.02f)) * hPx + drag.value).coerceAtLeast(0f) },
                    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                    color = scheme.surfaceContainerHigh,
                    tonalElevation = 4.dp,
                    shadowElevation = 26.dp,
                ) {
                    Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .draggable(
                                    state = dragState,
                                    orientation = Orientation.Vertical,
                                    onDragStopped = { velocity ->
                                        if (drag.value > dragThreshold || velocity > 1100f) {
                                            onDismiss()
                                        } else {
                                            scope.launch { drag.animateTo(0f, spring(dampingRatio = 0.56f, stiffness = 440f * motion)) }
                                        }
                                    },
                                )
                                .padding(top = 12.dp, bottom = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(Modifier.size(width = 40.dp, height = 4.5.dp).clip(RoundedCornerShape(50)).background(scheme.outlineVariant))
                        }
                        content()
                    }
                }
            }
        }
    }
}

// ======================= 底部面板内容 =======================

@Composable
private fun SongMenuBody(m: Modal.SongMenu, vm: AppViewModel, controller: ModalController, favorites: Set<String>, onOpenPlayer: () -> Unit) {
    val song = m.song
    val scheme = MaterialTheme.colorScheme
    val fav = song.id in favorites
    Column(Modifier.padding(horizontal = 12.dp).padding(bottom = 14.dp)) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Artwork(song.artUri, Modifier.size(56.dp), cornerRadius = 18.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(song.title, style = MaterialTheme.typography.titleLarge, color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${song.artist} · ${song.album}", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(4.dp))
        ActionRow(Icons.Rounded.PlayArrow, "立即播放", {
            controller.dismiss(); vm.playSong(song); onOpenPlayer()
        })
        ActionRow(Icons.Rounded.QueueMusic, "下一首播放", {
            vm.player.addNext(song); vm.toast("已设为下一首播放"); controller.dismiss()
        })
        ActionRow(Icons.Rounded.PlaylistAdd, "添加到歌单", { controller.show(Modal.AddToPlaylist(song)) })
        ActionRow(if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, if (fav) "取消收藏" else "收藏", {
            vm.toggleFavorite(song.id); vm.toast(if (fav) "已取消收藏" else "已加入我的收藏"); controller.dismiss()
        })
        if (m.playlistId != null) {
            ActionRow(Icons.Rounded.Delete, "从歌单移除", {
                vm.removeFromPlaylist(m.playlistId, song.id); controller.dismiss()
            }, iconTint = scheme.error)
        }
        ActionRow(Icons.Rounded.Delete, "从曲库移除", {
            controller.show(
                Modal.Confirm("移除歌曲", "将从曲库移除「${song.title}」，不会删除手机里的原始文件。", "移除") { vm.removeSong(song) }
            )
        }, tint = scheme.error, iconTint = scheme.error)
    }
}

@Composable
private fun AddToPlaylistBody(m: Modal.AddToPlaylist, vm: AppViewModel, controller: ModalController, playlists: List<Playlist>, songs: List<Song>) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.padding(horizontal = 12.dp).padding(bottom = 16.dp)) {
        Text("添加到歌单", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface, modifier = Modifier.padding(start = 14.dp, top = 2.dp, bottom = 6.dp))
        Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
            ActionRow(Icons.Rounded.Add, "新建歌单", { controller.show(Modal.NewPlaylist(m.song.id)) })
            playlists.forEach { pl ->
                val count = pl.songIds.count { id -> songs.any { it.id == id } }
                val exists = m.song.id in pl.songIds
                ActionRow(
                    icon = if (exists) Icons.Rounded.Check else Icons.Rounded.QueueMusic,
                    text = pl.name, trailing = "$count 首",
                    onClick = { vm.addToPlaylist(pl.id, m.song.id); controller.dismiss() },
                )
            }
            if (playlists.isEmpty()) {
                Text(
                    "还没有歌单，点上面“新建歌单”创建一个吧",
                    style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun QueueBody(vm: AppViewModel, state: PlayerUiState) {
    val scheme = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    LaunchedEffect(Unit) {
        if (state.currentIndex >= 0) listState.scrollToItem((state.currentIndex - 1).coerceAtLeast(0))
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 20.dp, top = 2.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("播放队列", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface)
                Text(
                    if (state.queue.isEmpty()) "队列是空的" else "${state.queue.size} 首 · 正在播放第 ${state.currentIndex + 1} 首",
                    style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                )
            }
        }
        if (state.queue.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("播放点歌后，队列会出现在这里", style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 18.dp),
            ) {
                itemsIndexed(state.queue, key = { i, s -> "$i-${s.id}" }) { i, s ->
                    val cur = i == state.currentIndex
                    Row(
                        modifier = Modifier
                            .animateItem(M3.spatial(MotionSpeed.Default, MotionBounce.Subtle, 1f))
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (cur) scheme.primaryContainer.copy(alpha = 0.5f) else Color.Transparent)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = ripple(), onClick = { vm.player.jumpTo(i) })
                            .padding(start = 8.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.width(24.dp))
                        Artwork(s.artUri, Modifier.size(42.dp), cornerRadius = 13.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.title, style = MaterialTheme.typography.titleSmall, color = if (cur) scheme.primary else scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(s.artist, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (cur) EqBars(state.isPlaying, scheme.primary, Modifier.padding(horizontal = 6.dp).size(14.dp))
                        SpringIconButton(Icons.Rounded.Close, "移出队列", {
                            vm.player.removeAt(i); vm.toast("已移出播放队列")
                        }, tint = scheme.onSurfaceVariant, size = 32.dp, iconSize = 18.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun LyricsBody(song: Song?, state: PlayerUiState) {
    val scheme = MaterialTheme.colorScheme
    val lines = remember(song?.lyricsPath) {
        song?.lyricsPath?.let { p ->
            runCatching { LrcParser.parse(File(p).readText()) }.getOrDefault(emptyList())
        } ?: emptyList()
    }
    val activeIndex = remember(lines, state.positionMs) {
        if (lines.isEmpty()) -1 else LrcParser.indexAt(lines, state.positionMs)
    }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 24.dp, vertical = 2.dp)) {
            Text(song?.title ?: "歌词", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(song?.artist ?: "", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (lines.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(84.dp).clip(RoundedCornerShape(50)).background(scheme.primaryContainer.copy(alpha = 0.6f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Subtitles, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(38.dp))
                }
                Spacer(Modifier.height(16.dp))
                Text("暂无歌词", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface)
                Spacer(Modifier.height(6.dp))
                Text(
                    "把同名的 .lrc 歌词文件放到歌曲所在的文件夹里，重新添加或扫描该文件夹后就会自动匹配并滚动显示。",
                    style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center,
                )
            }
        } else {
            val listState = rememberLazyListState()
            LaunchedEffect(activeIndex) {
                if (activeIndex >= 0) listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 26.dp, vertical = 26.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                itemsIndexed(lines) { i, line ->
                    val isCur = i == activeIndex
                    val isPast = i < activeIndex
                    val color by animateColorAsState(
                        if (isCur) scheme.primary else scheme.onSurface.copy(alpha = if (isPast) 0.32f else 0.6f),
                        spring(dampingRatio = 0.8f, stiffness = 300f), label = "lrcColor",
                    )
                    val sc by animateFloatAsState(if (isCur) 1f else 0.95f, spring(dampingRatio = 0.5f, stiffness = 420f), label = "lrcScale")
                    Text(
                        text = line.text,
                        style = if (isCur) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                        color = color,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().graphicsLayer { scaleX = sc; scaleY = sc },
                    )
                }
            }
        }
    }
}

@Composable
private fun SortBody(sortOrder: SortOrder, vm: AppViewModel, controller: ModalController) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.padding(horizontal = 12.dp).padding(bottom = 16.dp)) {
        Text("排序方式", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface, modifier = Modifier.padding(start = 14.dp, top = 2.dp, bottom = 8.dp))
        SortOrder.entries.forEach { o ->
            val sel = o == sortOrder
            val interaction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pressScale(interaction, 0.97f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (sel) scheme.primaryContainer.copy(alpha = 0.5f) else Color.Transparent)
                    .clickable(interactionSource = interaction, indication = ripple(), onClick = { vm.setSortOrder(o); controller.dismiss() })
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(o.label, style = MaterialTheme.typography.titleMedium, color = if (sel) scheme.primary else scheme.onSurface, modifier = Modifier.weight(1f))
                if (sel) Icon(Icons.Rounded.Check, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(20.dp).popOnChange(sel))
            }
        }
    }
}

@Composable
private fun PlaylistMenuBody(m: Modal.PlaylistMenu, vm: AppViewModel, controller: ModalController) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.padding(horizontal = 12.dp).padding(bottom = 16.dp)) {
        Text(m.name, style = MaterialTheme.typography.titleLarge, color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 14.dp, top = 4.dp, bottom = 8.dp))
        ActionRow(Icons.Rounded.Edit, "重命名", { controller.show(Modal.RenamePlaylist(m.id, m.name)) })
        ActionRow(Icons.Rounded.Delete, "删除歌单", {
            controller.show(Modal.Confirm("删除歌单", "确定删除「${m.name}」吗？歌单里的歌曲仍会保留在曲库中。", "删除") { vm.deletePlaylist(m.id) })
        }, tint = scheme.error, iconTint = scheme.error)
    }
}

@Composable
private fun FolderMenuBody(m: Modal.FolderMenu, vm: AppViewModel, controller: ModalController) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.padding(horizontal = 12.dp).padding(bottom = 16.dp)) {
        Text(m.entry.name, style = MaterialTheme.typography.titleLarge, color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 14.dp, top = 4.dp, bottom = 8.dp))
        ActionRow(Icons.Rounded.Refresh, "重新扫描", { vm.rescanFolder(m.entry); controller.dismiss() })
        ActionRow(Icons.Rounded.Delete, "移除文件夹", {
            controller.show(Modal.Confirm("移除文件夹", "将移除「${m.entry.name}」及其中已加入曲库的歌曲，不会删除手机里的原文件。", "移除") { vm.removeFolder(m.entry) })
        }, tint = scheme.error, iconTint = scheme.error)
    }
}

@Composable
private fun SleepBody(vm: AppViewModel, state: PlayerUiState, controller: ModalController) {
    val scheme = MaterialTheme.colorScheme
    val remain = if (state.sleepEndAt > 0) (state.sleepEndAt - SystemClock.elapsedRealtime()).coerceAtLeast(0) else 0L
    val options = listOf(0 to "关闭定时", 10 to "10 分钟后暂停", 20 to "20 分钟后暂停", 30 to "30 分钟后暂停", 45 to "45 分钟后暂停", 60 to "60 分钟后暂停")
    Column(Modifier.padding(horizontal = 12.dp).padding(bottom = 16.dp)) {
        Column(Modifier.padding(start = 14.dp, top = 2.dp, bottom = 8.dp)) {
            Text("睡眠定时", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface)
            Text(if (remain > 0) "还有 ${formatTime(remain)} 自动暂停" else "到时间后自动暂停播放", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        }
        options.forEach { (min, label) ->
            val active = min == 0 && remain == 0L
            ActionRow(
                icon = if (min == 0) Icons.Rounded.Close else Icons.Rounded.Timer,
                text = label,
                trailing = if (active) "当前" else null,
                iconTint = if (min == 0) scheme.error else scheme.primary,
                onClick = {
                    vm.player.setSleepTimer(min)
                    vm.toast(if (min == 0) "已关闭睡眠定时" else "将在 $min 分钟后自动暂停")
                    controller.dismiss()
                },
            )
        }
    }
}

@Composable
private fun PlayerMoreBody(vm: AppViewModel, state: PlayerUiState, favorites: Set<String>, controller: ModalController) {
    val scheme = MaterialTheme.colorScheme
    val song = state.current
    Column(Modifier.padding(horizontal = 12.dp).padding(bottom = 16.dp)) {
        if (song == null) {
            Text("当前没有正在播放的歌曲", style = MaterialTheme.typography.titleMedium, color = scheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
            return@Column
        }
        val fav = song.id in favorites
        Text(song.title, style = MaterialTheme.typography.titleLarge, color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 14.dp, top = 4.dp, bottom = 8.dp))
        ActionRow(Icons.Rounded.Timer, "睡眠定时", { controller.show(Modal.SleepTimer) })
        ActionRow(if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, if (fav) "取消收藏" else "收藏这首歌", {
            vm.toggleFavorite(song.id); vm.toast(if (fav) "已取消收藏" else "已加入我的收藏"); controller.dismiss()
        })
        ActionRow(Icons.Rounded.Subtitles, "查看歌词", { controller.show(Modal.Lyrics) })
        ActionRow(Icons.Rounded.QueueMusic, "播放队列", { controller.show(Modal.Queue()) })
    }
}

// ======================= 对话框内容 =======================

@Composable
private fun NewPlaylistBody(m: Modal.NewPlaylist, vm: AppViewModel, controller: ModalController) {
    val scheme = MaterialTheme.colorScheme
    var name by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        delay(160)
        runCatching { focus.requestFocus() }
        keyboard?.show()
    }
    val submit: () -> Unit = {
        if (name.isNotBlank()) {
            val id = vm.createPlaylist(name)
            if (id != null && m.pendingSongId != null) vm.addToPlaylist(id, m.pendingSongId)
            controller.dismiss()
        }
    }
    Text("新建歌单", style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface)
    Spacer(Modifier.height(6.dp))
    Text("给这组喜欢的歌起个名字", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
    Spacer(Modifier.height(16.dp))
    DialogTextField(name, { name = it }, "歌单名称", focus, onDone = { submit() })
    Spacer(Modifier.height(20.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
        DialogButton("取消", primary = false) { controller.dismiss() }
        DialogButton("创建", primary = true, enabled = name.isNotBlank()) { submit() }
    }
}

@Composable
private fun RenamePlaylistBody(m: Modal.RenamePlaylist, vm: AppViewModel, controller: ModalController) {
    val scheme = MaterialTheme.colorScheme
    var name by remember { mutableStateOf(m.oldName) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        delay(160)
        runCatching { focus.requestFocus() }
        keyboard?.show()
    }
    val submit: () -> Unit = {
        vm.renamePlaylist(m.id, name)
        controller.dismiss()
    }
    Text("重命名歌单", style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface)
    Spacer(Modifier.height(16.dp))
    DialogTextField(name, { name = it }, "歌单名称", focus, onDone = { submit() })
    Spacer(Modifier.height(20.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
        DialogButton("取消", primary = false) { controller.dismiss() }
        DialogButton("保存", primary = true, enabled = name.isNotBlank()) { submit() }
    }
}

@Composable
private fun ConfirmBody(m: Modal.Confirm, controller: ModalController) {
    val scheme = MaterialTheme.colorScheme
    Text(m.title, style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface)
    Spacer(Modifier.height(10.dp))
    Text(m.text, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
    Spacer(Modifier.height(22.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
        DialogButton("取消", primary = false) { controller.dismiss() }
        DialogButton(m.actionLabel, primary = true) {
            controller.dismiss()
            m.onConfirm()
        }
    }
}

@Composable
private fun AboutBody(controller: ModalController) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val sha = remember { signingSha256(context) }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(72.dp).clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF6C4CFF), Color(0xFF3A78FF), Color(0xFF00C4E0)))),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color.White, modifier = Modifier.size(38.dp)) }
        Spacer(Modifier.height(12.dp))
        Text("Ncnew Music", style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface)
        Text("版本 ${BuildConfig.VERSION_NAME}（${BuildConfig.VERSION_CODE}）", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        Text(
            "Material You 风格的本地音乐播放器\n所有界面与弹窗均由弹簧物理动效驱动\n支持导入歌曲、添加文件夹、扫描本机音乐",
            style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Surface(shape = RoundedCornerShape(18.dp), color = scheme.surfaceContainerHighest, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text("APK 签名证书 SHA-256（固定不变）", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Text(
                    sha,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp, lineHeight = 15.sp),
                    color = scheme.onSurface,
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        DialogButton("知道了", primary = true) { controller.dismiss() }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun DialogTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    focusRequester: FocusRequester,
    onDone: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val keyboard = LocalSoftwareKeyboardController.current
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
        cursorBrush = SolidColor(scheme.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = {
            keyboard?.hide()
            onDone()
        }),
        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
        decorationBox = { inner ->
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(scheme.surfaceContainerHighest)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                if (value.isEmpty()) Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant)
                inner()
            }
        },
    )
}

@Composable
private fun DialogButton(text: String, primary: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) 0.92f else 1f, spring(dampingRatio = 0.4f, stiffness = 600f), label = "dialogBtnPress")
    val bg = if (primary) scheme.primary else Color.Transparent
    val fg = if (primary) scheme.onPrimary else scheme.primary
    Box(
        modifier = Modifier
            .height(44.dp)
            .graphicsLayer { scaleX = sc; scaleY = sc }
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(interactionSource = interaction, indication = ripple(color = fg), enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = if (enabled) fg else fg.copy(alpha = 0.4f))
    }
}