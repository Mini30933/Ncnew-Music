package com.liuguang.music.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.liuguang.music.data.Song
import com.liuguang.music.play.PlayerUiState
import com.liuguang.music.ui.components.Artwork
import com.liuguang.music.ui.components.SpringIconButton
import com.liuguang.music.ui.components.WaveformStrip
import com.liuguang.music.ui.components.formatTime
import com.liuguang.music.ui.motion.LocalMotionScale
import com.liuguang.music.ui.motion.breathingScale
import com.liuguang.music.ui.motion.popOnChange
import com.liuguang.music.ui.motion.pressScale
import com.liuguang.music.ui.theme.ArtColors
import com.liuguang.music.ui.theme.rememberArtColors
import kotlinx.coroutines.launch
import kotlin.math.abs
import androidx.compose.ui.draw.shadow

/**
 * 全屏播放页：封面随歌曲交叉弹入、背景随封面取色渐变、可下拉收起。
 * 页面位移（拖拽 + 弹出/收起）由外层容器统一施加，保证手势跟手不断层。
 */
@Composable
fun NowPlayingScreen(
    state: PlayerUiState,
    isFavorite: Boolean,
    dragOffset: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>,
    onDragDismiss: () -> Unit,
    onCollapse: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenSleep: () -> Unit,
    onOpenMore: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val motion = LocalMotionScale.current
    val song = state.current
    val palette = rememberArtColors(song?.artUri)
    val density = LocalDensity.current
    val dragThreshold = with(density) { 140.dp.toPx() }
    val scope = rememberCoroutineScope()
    val dragState = rememberDraggableState { delta ->
        scope.launch { dragOffset.snapTo((dragOffset.value + delta).coerceAtLeast(0f)) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.top, palette.bottom)))
            .draggable(
                state = dragState,
                orientation = Orientation.Vertical,
                onDragStopped = { velocity ->
                    if (dragOffset.value > dragThreshold || velocity > 1300f) {
                        onDragDismiss()
                    } else {
                        scope.launch { dragOffset.animateTo(0f, spring(dampingRatio = 0.58f, stiffness = 440f * motion)) }
                    }
                },
            ),
    ) {
        AuroraBackground(palette)

        if (song == null) {
            Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 22.dp)) {
                Box(Modifier.padding(top = 8.dp)) {
                    SpringIconButton(Icons.Rounded.KeyboardArrowDown, "收起", onCollapse, tint = palette.onBg, bgColor = palette.chip, size = 46.dp)
                }
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("还没有正在播放的歌曲", style = MaterialTheme.typography.titleLarge, color = palette.onBg)
                    Spacer(Modifier.height(6.dp))
                    Text("去曲库挑一首开始吧", style = MaterialTheme.typography.bodyMedium, color = palette.onBgSecondary)
                }
            }
            return@Box
        }

        Column(
            modifier = Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 24.dp),
        ) {
            // ---- 顶栏 ----
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                SpringIconButton(Icons.Rounded.KeyboardArrowDown, "收起播放页", onCollapse, tint = palette.onBg, bgColor = palette.chip, size = 46.dp)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("正在播放", style = MaterialTheme.typography.labelLarge, color = palette.onBg)
                    AnimatedContent(
                        targetState = song.folder.ifBlank { "本地音乐" },
                        transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(160)) },
                        label = "source",
                    ) { src ->
                        Text(src, style = MaterialTheme.typography.labelSmall, color = palette.onBgSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                SpringIconButton(Icons.Rounded.MoreVert, "更多", onOpenMore, tint = palette.onBg, bgColor = palette.chip, size = 46.dp)
            }

            Spacer(Modifier.height(10.dp))

            // ---- 封面 ----
            BoxWithConstraints(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                val side = minOf(maxWidth, maxHeight)
                AnimatedContent(
                    targetState = song,
                    transitionSpec = {
                        (
                            fadeIn(tween(360)) +
                                scaleIn(spring(dampingRatio = 0.72f, stiffness = 230f * motion), initialScale = 0.86f) +
                                slideInVertically(spring(dampingRatio = 0.74f, stiffness = 240f * motion)) { it / 14 }
                            ) togetherWith (
                            fadeOut(tween(220)) +
                                scaleOut(tween(280), targetScale = 1.05f)
                            )
                    },
                    contentKey = { it.id },
                    label = "artChange",
                ) { s ->
                    Box(
                        modifier = Modifier
                            .size(side)
                            .breathingScale(state.isPlaying && s.id == song.id)
                            // 用 Modifier.shadow 画圆角轮廓阴影；graphicsLayer 的 shadowElevation 在部分机型上会画出方形底影，
                            // 导致圆角封面四角多出四个"角"
                            .shadow(
                                elevation = 30.dp,
                                shape = RoundedCornerShape(34.dp),
                                clip = false,
                                ambientColor = palette.accent,
                                spotColor = palette.accent,
                            )
                            .clip(RoundedCornerShape(34.dp)),
                    ) {
                        Artwork(s.artUri, Modifier.fillMaxSize(), cornerRadius = 34.dp, iconFraction = 0.34f)
                        // 底部轻微暗角，让封面更有层次
                        Box(
                            Modifier.fillMaxSize().background(
                                Brush.verticalGradient(
                                    0.72f to Color.Transparent,
                                    1f to Color.Black.copy(alpha = 0.22f),
                                ),
                            ),
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // ---- 标题 + 收藏 ----
            Row(verticalAlignment = Alignment.CenterVertically) {
                AnimatedContent(
                    targetState = song,
                    modifier = Modifier.weight(1f),
                    transitionSpec = {
                        (
                            fadeIn(tween(280)) +
                                slideInVertically(spring(dampingRatio = 0.76f, stiffness = 300f * motion)) { it / 2 }
                            ) togetherWith (
                            fadeOut(tween(140)) +
                                slideOutVertically(tween(200)) { -it / 3 }
                            )
                    },
                    contentKey = { it.id },
                    label = "titleChange",
                ) { s ->
                    Column {
                        MarqueeTitle(s.title, palette.onBg)
                        Spacer(Modifier.height(3.dp))
                        Text(s.artist, style = MaterialTheme.typography.bodyLarge, color = palette.onBgSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.width(10.dp))
                val favInter = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .pressScale(favInter, 0.78f)
                        .clip(CircleShape)
                        .background(palette.chip)
                        .clickable(interactionSource = favInter, indication = ripple(color = palette.onBg), role = Role.Button, onClick = onToggleFavorite),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isFavorite) "取消收藏" else "收藏",
                        tint = if (isFavorite) Color(0xFFFF4D6D) else palette.onBg,
                        modifier = Modifier.size(24.dp).popOnChange(isFavorite, from = 0.45f),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // ---- 声波 + 进度条 ----
            WaveformStrip(state.isPlaying, palette.accent, Modifier.fillMaxWidth().height(26.dp))
            Spacer(Modifier.height(2.dp))
            SeekSection(
                positionMs = state.positionMs,
                durationMs = state.durationMs,
                bufferedMs = state.bufferedMs,
                isPlaying = state.isPlaying,
                accent = palette.accent,
                secondary = palette.onBgSecondary,
                onSeek = onSeek,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(8.dp))

            // ---- 播放控制 ----
            val playContent = if (palette.accent.luminance() > 0.45f) Color(0xFF17131E) else Color.White
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SpringIconButton(
                    icon = Icons.Rounded.Shuffle, contentDescription = "随机播放", onClick = onToggleShuffle,
                    tint = if (state.shuffle) palette.accent else palette.onBgSecondary,
                    bgColor = if (state.shuffle) palette.chip else null, size = 48.dp, iconSize = 23.dp,
                )
                Spacer(Modifier.weight(1f))
                SpringIconButton(
                    Icons.Rounded.SkipPrevious, "上一首", onPrevious,
                    tint = palette.onBg, size = 58.dp, iconSize = 40.dp, pressedScale = 0.76f,
                )
                Spacer(Modifier.width(10.dp))
                PlayPauseButton(state.isPlaying, onTogglePlay, palette.accent, playContent, size = 84.dp)
                Spacer(Modifier.width(10.dp))
                SpringIconButton(
                    Icons.Rounded.SkipNext, "下一首", onNext,
                    tint = palette.onBg, size = 58.dp, iconSize = 40.dp, pressedScale = 0.76f,
                )
                Spacer(Modifier.weight(1f))
                SpringIconButton(
                    icon = if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = when (state.repeatMode) {
                        Player.REPEAT_MODE_ONE -> "单曲循环"
                        Player.REPEAT_MODE_ALL -> "列表循环"
                        else -> "顺序播放"
                    },
                    onClick = onCycleRepeat,
                    tint = if (state.repeatMode != Player.REPEAT_MODE_OFF) palette.accent else palette.onBgSecondary,
                    bgColor = if (state.repeatMode != Player.REPEAT_MODE_OFF) palette.chip else null,
                    size = 48.dp, iconSize = 23.dp,
                )
            }

            Spacer(Modifier.height(14.dp))

            // ---- 底部三个快捷入口 ----
            Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionPill(Icons.Rounded.Subtitles, "歌词", onOpenLyrics, palette.chip, palette.onBg, Modifier.weight(1f))
                ActionPill(Icons.Rounded.QueueMusic, "队列", onOpenQueue, palette.chip, palette.onBg, Modifier.weight(1f))
                ActionPill(Icons.Rounded.Timer, "定时", onOpenSleep, palette.chip, palette.onBg, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AuroraBackground(palette: ArtColors) {
    val drift = rememberInfiniteTransition(label = "aurora")
    val dx by drift.animateFloat(
        0f, 1f, infiniteRepeatable(tween(9000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "auroraDx",
    )
    val dy by drift.animateFloat(
        1f, 0f, infiniteRepeatable(tween(11000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "auroraDy",
    )
    Canvas(Modifier.fillMaxSize()) {
        val c1 = Offset(size.width * (0.08f + 0.28f * dx), size.height * (0.06f + 0.12f * dy))
        val r1 = size.width * 0.98f
        drawCircle(Brush.radialGradient(listOf(palette.glowA, palette.glowA.copy(alpha = 0f)), center = c1, radius = r1), radius = r1, center = c1)
        val c2 = Offset(size.width * (0.96f - 0.3f * dy), size.height * (0.5f + 0.16f * dx))
        val r2 = size.width * 0.9f
        drawCircle(Brush.radialGradient(listOf(palette.glowB, palette.glowB.copy(alpha = 0f)), center = c2, radius = r2), radius = r2, center = c2)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MarqueeTitle(text: String, color: Color) {
    val style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 23.sp)
    if (text.length <= 12) {
        BasicText(text = text, style = style.copy(color = color), maxLines = 1, overflow = TextOverflow.Ellipsis)
    } else {
        BasicText(
            text = text,
            style = style.copy(color = color),
            maxLines = 1,
            modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
        )
    }
}

@Composable
private fun ActionPill(icon: ImageVector, text: String, onClick: () -> Unit, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .height(46.dp)
            .pressScale(interaction, 0.92f)
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .clickable(interactionSource = interaction, indication = ripple(color = fg), role = Role.Button, onClick = onClick)
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1)
    }
}

@Composable
private fun PlayPauseButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    size: androidx.compose.ui.unit.Dp,
) {
    val motion = LocalMotionScale.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        if (pressed) 0.84f else 1f,
        spring(dampingRatio = 0.36f, stiffness = 640f * motion), label = "playPress",
    )
    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = press; scaleY = press
            }
            .shadow(
                elevation = 20.dp,
                shape = CircleShape,
                clip = false,
                ambientColor = containerColor,
                spotColor = containerColor,
            )
            .clip(CircleShape)
            .background(containerColor)
            .clickable(interactionSource = interaction, indication = ripple(color = contentColor), role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = isPlaying,
            transitionSpec = {
                (
                    scaleIn(spring(dampingRatio = 0.42f, stiffness = 560f * motion), initialScale = 0.35f) +
                        fadeIn(tween(110))
                    ) togetherWith (
                    scaleOut(spring(dampingRatio = 0.5f, stiffness = 520f * motion), targetScale = 0.35f) +
                        fadeOut(tween(90))
                    )
            },
            label = "playIcon",
        ) { playing ->
            Icon(
                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (playing) "暂停" else "播放",
                tint = contentColor,
                modifier = Modifier
                    .size(size * 0.52f)
                    .graphicsLayer { translationX = if (playing) 0f else 2.5.dp.toPx() },
            )
        }
    }
}

/**
 * 进度条：平时按帧平滑推进（不是 5fps 的跳变）；按住拖动时滑块放大、轨道变粗，松手才真正跳转。
 */
@Composable
private fun SeekSection(
    positionMs: Long,
    durationMs: Long,
    bufferedMs: Long,
    isPlaying: Boolean,
    accent: Color,
    secondary: Color,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = LocalMotionScale.current
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val smoothPos by produceState(initialValue = positionMs, positionMs, isPlaying) {
        value = positionMs
        if (!isPlaying) return@produceState
        var base = positionMs
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                val dt = ((now - last) / 1_000_000L).coerceIn(0L, 250L)
                last = now
                base += dt
                value = if (durationMs > 0) base.coerceAtMost(durationMs) else base
            }
        }
    }
    val shownMs = dragFraction?.let { (it * durationMs).toLong() } ?: smoothPos
    val active = dragFraction != null
    val thumbScale by animateFloatAsState(if (active) 1.22f else 1f, spring(dampingRatio = 0.42f, stiffness = 560f * motion), label = "seekThumb")
    val barGrow by animateFloatAsState(if (active) 1.55f else 1f, spring(dampingRatio = 0.5f, stiffness = 520f * motion), label = "seekGrow")

    Column(modifier) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(32.dp)
                .pointerInput(durationMs) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        if (durationMs > 0) dragFraction = (down.position.x / w).coerceIn(0f, 1f)
                        var dragged = false
                        val slop = viewConfiguration.touchSlop
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) break
                            if (dragFraction != null && (dragged || abs(ch.position.x - down.position.x) > slop)) {
                                dragged = true
                                dragFraction = (ch.position.x / w).coerceIn(0f, 1f)
                            }
                            ch.consume()
                        }
                        val f = dragFraction
                        if (f != null && durationMs > 0) onSeek((f * durationMs).toLong())
                        dragFraction = null
                    }
                },
        ) {
            val w = size.width
            val cy = size.height / 2f
            val frac = if (durationMs > 0) (shownMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
            val buf = if (durationMs > 0) (bufferedMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
            val trackH = 5.dp.toPx() * barGrow
            val r = CornerRadius(trackH / 2f, trackH / 2f)
            drawRoundRect(accent.copy(alpha = 0.22f), Offset(0f, cy - trackH / 2f), Size(w, trackH), r)
            drawRoundRect(accent.copy(alpha = 0.45f), Offset(0f, cy - trackH / 2f), Size(w * buf, trackH), r)
            val filled = if (frac > 0f) (w * frac).coerceAtLeast(trackH) else 0f
            drawRoundRect(accent, Offset(0f, cy - trackH / 2f), Size(filled, trackH), r)
            val cx = (w * frac).coerceIn(10.dp.toPx(), w - 10.dp.toPx())
            val tr = 6.5.dp.toPx() * thumbScale
            drawCircle(accent.copy(alpha = 0.28f), radius = tr * 2.1f, center = Offset(cx, cy))
            drawCircle(accent, radius = tr * 1.4f, center = Offset(cx, cy))
            drawCircle(Color.White.copy(alpha = 0.92f), radius = tr * 0.42f, center = Offset(cx, cy))
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp)) {
            val timeStyle = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")
            Text(formatTime(shownMs), style = timeStyle, color = secondary)
            Spacer(Modifier.weight(1f))
            Text(formatTime(durationMs), style = timeStyle, color = secondary)
        }
    }
}