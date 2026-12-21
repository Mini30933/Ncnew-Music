package com.liuguang.music.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.liuguang.music.ui.motion.LocalMotionScale
import com.liuguang.music.ui.motion.pressScale
import com.liuguang.music.ui.theme.blend
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

// ---------------- 格式化工具 ----------------

fun formatTime(ms: Long): String {
    val total = ms.coerceAtLeast(0) / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

fun formatTotalDuration(ms: Long): String {
    val min = (ms / 60000).coerceAtLeast(0)
    return if (min >= 60) "${min / 60} 小时 ${min % 60} 分钟" else "$min 分钟"
}

fun formatBytes(bytes: Long): String = when {
    bytes >= 1L shl 30 -> "%.2f GB".format(bytes / (1L shl 30).toDouble())
    bytes >= 1L shl 20 -> "%.1f MB".format(bytes / (1L shl 20).toDouble())
    bytes >= 1L shl 10 -> "%.0f KB".format(bytes / (1L shl 10).toDouble())
    else -> "$bytes B"
}

// ---------------- 封面 ----------------

private val ArtGradientPairs = listOf(
    Color(0xFF6C4CFF) to Color(0xFF00C4E0),
    Color(0xFFFF5F8D) to Color(0xFF7C4DFF),
    Color(0xFFFF9A3C) to Color(0xFFEF4B6C),
    Color(0xFF11A683) to Color(0xFF3D7BFF),
    Color(0xFF8E5BFF) to Color(0xFFFF6FA5),
    Color(0xFF1E88E5) to Color(0xFF43CEA2),
)

fun artBrush(key: String?): Brush {
    val h = key?.hashCode() ?: 0
    val pair = ArtGradientPairs[((h xor (h ushr 16)) and 0x7fffffff) % ArtGradientPairs.size]
    return Brush.linearGradient(listOf(blend(pair.first, Color.White, 0.14f), pair.second))
}

/** 专辑封面：没有封面时显示按歌曲哈希取色的流光渐变 + 音符 */
@Composable
fun Artwork(
    artUri: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    shape: Shape = RoundedCornerShape(cornerRadius),
    noteTint: Color = Color.White.copy(alpha = 0.9f),
    iconFraction: Float = 0.36f,
) {
    Box(modifier.clip(shape).background(artBrush(artUri)), contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = noteTint, modifier = Modifier.fillMaxSize(iconFraction))
        if (artUri != null) {
            val ctx = LocalContext.current
            val request = remember(artUri) {
                ImageRequest.Builder(ctx).data(artUri).crossfade(280).build()
            }
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

// ---------------- 按钮 ----------------

/** 圆形图标按钮：按下缩到 0.82 再带回弹松开 */
@Composable
fun SpringIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    bgColor: Color? = null,
    size: Dp = 44.dp,
    iconSize: Dp = 24.dp,
    enabled: Boolean = true,
    pressedScale: Float = 0.8f,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(size)
            .pressScale(interaction, pressedScale)
            .clip(CircleShape)
            .background(bgColor ?: Color.Transparent)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = tint),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = 0.38f),
            modifier = Modifier.size(iconSize),
        )
    }
}

/** 胶囊按钮：按下回弹 + 水波纹 */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    height: Dp = 46.dp,
    horizontalPadding: Dp = 20.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .height(height)
            .pressScale(interaction, 0.9f)
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = contentColor),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = horizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, color = contentColor, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

// ---------------- 标题栏 / 分段控件 ----------------

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (action != null && onAction != null) {
            val interaction = remember { MutableInteractionSource() }
            Text(
                text = action,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .pressScale(interaction, 0.9f)
                    .clip(RoundedCornerShape(50))
                    .clickable(interactionSource = interaction, indication = ripple(bounded = false), role = Role.Button, onClick = onAction)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

/** 胶囊分段控件：选中项滑块式变色、放大，回弹切换 */
@Composable
fun SegmentedControl(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val motion = LocalMotionScale.current
    Surface(modifier = modifier, shape = RoundedCornerShape(50), color = scheme.surfaceContainerHighest) {
        Row(Modifier.padding(4.dp)) {
            options.forEachIndexed { i, label ->
                val sel = i == selected
                val bg by animateColorAsState(
                    if (sel) scheme.primary else Color.Transparent,
                    spring(dampingRatio = 0.72f, stiffness = 380f * motion), label = "segBg",
                )
                val fg by animateColorAsState(
                    if (sel) scheme.onPrimary else scheme.onSurfaceVariant,
                    spring(dampingRatio = 0.72f, stiffness = 380f * motion), label = "segFg",
                )
                val sc by animateFloatAsState(
                    if (sel) 1f else 0.95f,
                    spring(dampingRatio = 0.42f, stiffness = 520f * motion), label = "segScale",
                )
                val interaction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .graphicsLayer { scaleX = sc; scaleY = sc }
                        .clip(RoundedCornerShape(50))
                        .background(bg)
                        .clickable(interactionSource = interaction, indication = ripple(color = fg), role = Role.Tab, onClick = { onSelect(i) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1)
                }
            }
        }
    }
}

// ---------------- 动态小部件 ----------------

/** 正在播放的三条音量柱，暂停时平滑压低 */
@Composable
fun EqBars(isPlaying: Boolean, color: Color, modifier: Modifier = Modifier, barCount: Int = 3) {
    val transition = rememberInfiniteTransition(label = "eq")
    val phase by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "eqPhase",
    )
    val amp by animateFloatAsState(
        if (isPlaying) 1f else 0.3f,
        spring(dampingRatio = 0.6f, stiffness = 160f), label = "eqAmp",
    )
    Canvas(modifier) {
        val gap = size.width / barCount
        val w = gap * 0.52f
        for (i in 0 until barCount) {
            val wave = if (isPlaying) 0.32f + 0.68f * abs(sin((phase * 2f * PI + i * 1.9).toFloat())) else 1f
            val h = size.height * (0.3f + 0.7f * wave * amp).coerceIn(0.15f, 1f)
            drawRoundRect(
                color = color,
                topLeft = Offset(i * gap + (gap - w) / 2f, (size.height - h) / 2f),
                size = Size(w, h),
                cornerRadius = CornerRadius(w / 2f),
            )
        }
    }
}

/** 播放页的声波条：播放时连续起伏，暂停时收拢成一条低低的呼吸线 */
@Composable
fun WaveformStrip(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    barCount: Int = 46,
) {
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(
        initialValue = 0f, targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "wavePhase",
    )
    val amp by animateFloatAsState(
        if (isPlaying) 1f else 0.1f,
        spring(dampingRatio = 0.62f, stiffness = 90f), label = "waveAmp",
    )
    Canvas(modifier) {
        val gap = size.width / barCount
        val w = gap * 0.46f
        val cy = size.height / 2f
        for (i in 0 until barCount) {
            val env = sin(PI * (i + 0.5) / barCount).toFloat().coerceIn(0f, 1f)
            val wave = 0.32f + 0.68f * abs(sin(phase + i * 0.47f) * (0.72f + 0.28f * sin(phase * 0.7f + i * 0.23f)))
            val h = size.height * (0.1f + 0.9f * env * wave * amp).coerceIn(0.06f, 1f)
            drawRoundRect(
                color = color.copy(alpha = 0.55f),
                topLeft = Offset(i * gap + (gap - w) / 2f, cy - h / 2f),
                size = Size(w, h),
                cornerRadius = CornerRadius(w / 2f),
            )
        }
    }
}

/** 空曲库时的引导面板 */
@Composable
fun EmptyLibrary(
    onImport: () -> Unit,
    onAddFolder: () -> Unit,
    onScanLocal: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(if (compact) 110.dp else 164.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(scheme.primary.copy(alpha = 0.34f), scheme.primary.copy(alpha = 0.02f)),
                        center = center, radius = r,
                    ),
                    radius = r,
                )
                drawCircle(scheme.primary.copy(alpha = 0.22f), radius = r * 0.74f, style = Stroke(1.6.dp.toPx()))
                drawCircle(scheme.primary.copy(alpha = 0.36f), radius = r * 0.52f, style = Stroke(1.6.dp.toPx()))
            }
            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(if (compact) 34.dp else 46.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text("曲库还是空的", style = MaterialTheme.typography.titleLarge, color = scheme.onBackground)
        Spacer(Modifier.height(6.dp))
        Text(
            "导入歌曲、添加文件夹或扫描本机音乐\n让喜欢的旋律住进来",
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        PillButton("导入歌曲", onImport, icon = Icons.Rounded.Add)
        Spacer(Modifier.height(10.dp))
        Row {
            PillButton(
                "添加文件夹", onAddFolder, icon = Icons.Rounded.FolderOpen,
                containerColor = scheme.secondaryContainer, contentColor = scheme.onSecondaryContainer,
            )
            Spacer(Modifier.width(10.dp))
            PillButton(
                "扫描本机", onScanLocal, icon = Icons.Rounded.Refresh,
                containerColor = scheme.secondaryContainer, contentColor = scheme.onSecondaryContainer,
            )
        }
    }
}