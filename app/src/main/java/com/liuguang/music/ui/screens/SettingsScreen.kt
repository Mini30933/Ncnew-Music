package com.liuguang.music.ui.screens

import android.os.Build
import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liuguang.music.BuildConfig
import com.liuguang.music.data.AppSettings
import com.liuguang.music.play.PlayerUiState
import com.liuguang.music.ui.components.SegmentedControl
import com.liuguang.music.ui.components.SpringIconButton
import com.liuguang.music.ui.components.formatTime
import com.liuguang.music.ui.motion.enterStagger
import com.liuguang.music.ui.motion.popOnChange
import com.liuguang.music.ui.motion.pressScale
import com.liuguang.music.ui.theme.SeedColors
import com.liuguang.music.ui.theme.blend
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Person

@Composable
fun SettingsScreen(
    settings: AppSettings,
    playerState: PlayerUiState,
    songCount: Int,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenSleep: () -> Unit,
    onOpenQueue: () -> Unit,
    onScanLocal: () -> Unit,
    onClearLibrary: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenContributors: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val topPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val sleepRemain = if (playerState.sleepEndAt > 0) (playerState.sleepEndAt - SystemClock.elapsedRealtime()).coerceAtLeast(0) else 0L

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = topPad + 14.dp, bottom = 220.dp),
    ) {
        item {
            Column(Modifier.enterStagger(0)) {
                Text("设置", style = MaterialTheme.typography.headlineLarge, color = scheme.onBackground)
                Text("让播放器更合你的口味", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
        }

        // 外观
        item {
            Spacer(Modifier.height(18.dp))
            SettingsCard(title = "外观", icon = Icons.Rounded.Palette, modifier = Modifier.enterStagger(1)) {
                SettingRow(
                    title = "动态取色",
                    subtitle = if (Build.VERSION.SDK_INT >= 31) "跟随壁纸配色（Material You）" else "需要 Android 12 及以上，已改用主题色",
                    icon = Icons.Rounded.Palette,
                    enabled = Build.VERSION.SDK_INT >= 31,
                ) {
                    Switch(
                        checked = settings.dynamicColor && Build.VERSION.SDK_INT >= 31,
                        enabled = Build.VERSION.SDK_INT >= 31,
                        onCheckedChange = { checked -> onUpdateSettings { it.copy(dynamicColor = checked) } },
                        colors = SwitchDefaults.colors(checkedTrackColor = scheme.primary),
                    )
                }
                if (!(settings.dynamicColor && Build.VERSION.SDK_INT >= 31)) {
                    Column(Modifier.padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 8.dp)) {
                        Text("主题色", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant, modifier = Modifier.padding(start = 3.dp, bottom = 8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(end = 6.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            SeedColors.forEachIndexed { i, sc ->
                                SeedDot(sc.name, sc.seed, settings.seedIndex == i) {
                                    onUpdateSettings { it.copy(seedIndex = i) }
                                }
                            }
                        }
                    }
                }
                Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Text("深色模式", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface, modifier = Modifier.padding(start = 3.dp, bottom = 10.dp))
                    SegmentedControl(
                        options = listOf("跟随系统", "浅色", "深色"),
                        selected = settings.darkMode.coerceIn(0, 2),
                        onSelect = { i -> onUpdateSettings { it.copy(darkMode = i) } },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 3.dp, bottom = 4.dp)) {
                        Text("动效节奏", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface, modifier = Modifier.weight(1f))
                        Icon(Icons.Rounded.Animation, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                    }
                    Text("所有界面与弹窗都由同一条弹簧曲线驱动", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, modifier = Modifier.padding(start = 3.dp, bottom = 10.dp))
                    SegmentedControl(
                        options = listOf("标准", "轻快"),
                        selected = if (settings.motionScale > 1.2f) 1 else 0,
                        onSelect = { i -> onUpdateSettings { it.copy(motionScale = if (i == 1) 1.6f else 1f) } },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // 播放
        item {
            Spacer(Modifier.height(16.dp))
            SettingsCard(title = "播放", icon = Icons.Rounded.GraphicEq, modifier = Modifier.enterStagger(2)) {
                SettingRow(
                    title = "睡眠定时",
                    subtitle = if (sleepRemain > 0) "还有 ${formatTime(sleepRemain)} 自动暂停" else "到点自动暂停播放",
                    icon = Icons.Rounded.Timer, onClick = onOpenSleep,
                ) {
                    Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = null, tint = scheme.onSurfaceVariant)
                }
                SettingRow(
                    title = "播放队列",
                    subtitle = if (playerState.queue.isEmpty()) "队列是空的" else "当前 ${playerState.currentIndex + 1} / ${playerState.queue.size} 首",
                    icon = Icons.Rounded.LibraryMusic, onClick = onOpenQueue,
                ) {
                    Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = null, tint = scheme.onSurfaceVariant)
                }
            }
        }

        // 曲库
        item {
            Spacer(Modifier.height(16.dp))
            SettingsCard(title = "曲库", icon = Icons.Rounded.LibraryMusic, modifier = Modifier.enterStagger(3)) {
                SettingRow(
                    title = "扫描本机音乐", subtitle = "重新读取系统媒体库里的音频",
                    icon = Icons.Rounded.Refresh, onClick = onScanLocal,
                ) { Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = null, tint = scheme.onSurfaceVariant) }
                SettingRow(
                    title = "清空曲库", subtitle = "当前共 $songCount 首歌曲，不会删除手机里的原文件",
                    icon = Icons.Rounded.Delete, tint = scheme.error, iconTint = scheme.error,
                    onClick = onClearLibrary,
                ) { Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = scheme.error.copy(alpha = 0.7f), modifier = Modifier.size(20.dp)) }
            }
        }

        // 关于
        item {
            Spacer(Modifier.height(16.dp))
            SettingsCard(title = "关于", icon = Icons.Rounded.Info, modifier = Modifier.enterStagger(4)) {
                SettingRow(
                    title = "Ncnew Music", subtitle = "版本 ${BuildConfig.VERSION_NAME}（${BuildConfig.VERSION_CODE}）",
                    icon = Icons.Rounded.Info, onClick = onOpenAbout,
                ) { Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = null, tint = scheme.onSurfaceVariant) }
            }
        }

        // 贡献者
        item {
            Spacer(Modifier.height(16.dp))
            SettingsCard(title = "贡献者", icon = Icons.Rounded.Favorite, modifier = Modifier.enterStagger(5)) {
                CONTRIBUTORS.forEach { c ->
                    SettingRow(
                        title = c.name,
                        subtitle = "${c.platform} · ${c.role}",
                        icon = Icons.Rounded.Person,
                        iconTint = c.colors.first(),
                        onClick = onOpenContributors,
                    ) { Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = null, tint = scheme.onSurfaceVariant) }
                }
            }
        }

        item {
            Spacer(Modifier.height(26.dp))
            Text(
                "Ncnew Music · 本地优先 · 无广告 · 无需联网\nMaterial You 风格 / Kotlin + Jetpack Compose",
                style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
        }
        Surface(shape = RoundedCornerShape(28.dp), color = scheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(6.dp)) { content() }
        }
    }
}

@Composable
private fun SettingRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val base = modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
    Row(
        modifier = (if (onClick != null) base.pressScale(interaction, 0.975f).clickable(interactionSource = interaction, indication = ripple(), enabled = enabled, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick) else base)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = if (enabled) iconTint else iconTint.copy(alpha = 0.4f), modifier = Modifier.size(23.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = tint)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        trailing()
    }
}

@Composable
private fun SeedDot(name: String, seed: Color, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val ring by animateFloatAsState(if (selected) 1f else 0f, spring(dampingRatio = 0.42f, stiffness = 420f), label = "seedRing")
    val interaction = remember { MutableInteractionSource() }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(end = 12.dp)) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .pressScale(interaction, 0.86f)
                .clip(CircleShape)
                .clickable(interactionSource = interaction, indication = ripple(color = Color.White), role = androidx.compose.ui.semantics.Role.RadioButton, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.matchParentSize()) {
                val r = size.minDimension / 2f * (0.84f + 0.16f * ring)
                drawCircle(seed.copy(alpha = ring), radius = r)
                drawCircle(scheme.surfaceContainerLow, radius = (r - 3.dp.toPx()).coerceAtLeast(0f))
            }
            Box(
                Modifier.size(32.dp).graphicsLayer { scaleX = 0.9f + 0.1f * ring; scaleY = 0.9f + 0.1f * ring }
                    .clip(CircleShape).background(Brush.linearGradient(listOf(blend(seed, Color.White, 0.3f), seed))),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp).popOnChange(selected))
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(name, style = MaterialTheme.typography.labelSmall, color = if (selected) scheme.onSurface else scheme.onSurfaceVariant)
    }
}

