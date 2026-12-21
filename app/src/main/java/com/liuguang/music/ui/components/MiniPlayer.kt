package com.liuguang.music.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liuguang.music.play.PlayerUiState

/** 悬浮迷你播放条：点开进入全屏播放页，底部进度条平滑跟随 */
@Composable
fun MiniPlayer(
    state: PlayerUiState,
    onExpand: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val song = state.current ?: return
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        if (pressed) 0.975f else 1f,
        spring(dampingRatio = 0.5f, stiffness = 560f), label = "miniPress",
    )
    val frac = if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
    val shownFrac by animateFloatAsState(frac, spring(dampingRatio = 1f, stiffness = 90f), label = "miniProg")

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(70.dp)
            .graphicsLayer { scaleX = press; scaleY = press }
            .clickable(interactionSource = interaction, indication = ripple(), onClick = onExpand),
        shape = RoundedCornerShape(28.dp),
        color = scheme.surfaceContainerHigh,
        tonalElevation = 4.dp,
        shadowElevation = 14.dp,
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(start = 11.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Artwork(song.artUri, Modifier.size(46.dp), cornerRadius = 15.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(song.title, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(song.artist, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                SpringIconButton(
                    icon = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (state.isPlaying) "暂停" else "播放",
                    onClick = onToggle,
                    size = 44.dp, iconSize = 28.dp,
                )
                SpringIconButton(
                    icon = Icons.Rounded.SkipNext,
                    contentDescription = "下一首",
                    onClick = onNext,
                    tint = scheme.onSurfaceVariant,
                    size = 40.dp, iconSize = 24.dp,
                )
            }
            Box(
                Modifier
                    .padding(horizontal = 18.dp)
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(scheme.outlineVariant.copy(alpha = 0.45f)),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(shownFrac.coerceIn(0f, 1f))
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(scheme.primary),
                )
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}