package com.liuguang.music.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liuguang.music.ui.motion.enterStagger
import com.liuguang.music.ui.motion.popIn
import com.liuguang.music.ui.motion.pressScale
import com.liuguang.music.ui.theme.blend

/** 贡献者信息：名字（哔哩哔哩账号）、角色标签、一句话、头像字与渐变色 */
data class Contributor(
    val name: String,
    val platform: String,
    val role: String,
    val tagline: String,
    val avatarText: String,
    val colors: List<Color>,
)

/** 两位贡献者（哔哩哔哩） */
val CONTRIBUTORS: List<Contributor> = listOf(
    Contributor(
        name = "@Mini30933",
        platform = "哔哩哔哩",
        role = "发起人 · 主创",
        tagline = "把脑海里的想法一个个变成能用的功能，让播放器好看也好用。",
        avatarText = "M",
        colors = listOf(Color(0xFF6C4CFF), Color(0xFF3A78FF), Color(0xFF00C4E0)),
    ),
    Contributor(
        name = "@小恩Saien_Official",
        platform = "哔哩哔哩",
        role = "联合创作者",
        tagline = "盯着每一个像素和每一帧动效，把细节打磨到顺滑为止。",
        avatarText = "恩",
        colors = listOf(Color(0xFFFF6FA5), Color(0xFFB06BFF), Color(0xFF6C7BFF)),
    ),
)

/** 贡献者专页：展示两位贡献者的卡片，带弹簧入场动效 */
@Composable
fun ContributorsContent(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 90.dp),
    ) {
        item {
            // 顶部致谢横幅
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = scheme.primaryContainer,
                modifier = Modifier.fillMaxWidth().enterStagger(0),
            ) {
                Column(Modifier.padding(horizontal = 22.dp, vertical = 24.dp)) {
                    Box(
                        Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(scheme.primary, scheme.tertiary))),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Favorite, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "谢谢你们让 Ncnew Music 变得更好",
                        style = MaterialTheme.typography.headlineSmall,
                        color = scheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "这个播放器的每一项功能、每一处动效，都离不开下面两位的付出。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onPrimaryContainer.copy(alpha = 0.8f),
                    )
                }
            }
        }

        itemsIndexedContributors()

        item {
            Spacer(Modifier.height(18.dp))
            Text(
                "感谢所有支持与反馈的朋友",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.itemsIndexedContributors() {
    CONTRIBUTORS.forEachIndexed { i, c ->
        item(key = "contributor_${c.name}") {
            Spacer(Modifier.height(16.dp))
            ContributorCard(c, index = i + 1)
        }
    }
}

@Composable
private fun ContributorCard(c: Contributor, index: Int) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val brush = remember(c.name) { Brush.linearGradient(c.colors) }
    Surface(
        shape = RoundedCornerShape(30.dp),
        color = scheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .enterStagger(index)
            .pressScale(interaction, 0.975f)
            .clip(RoundedCornerShape(30.dp))
            .clickable(interactionSource = interaction, indication = ripple(), onClick = {})
            .popIn(),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // 渐变头像 + 名字首字
                Box(
                    Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(brush),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        c.avatarText,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        c.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // 平台小标签
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(scheme.secondaryContainer)
                                .padding(horizontal = 10.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(c.platform, style = MaterialTheme.typography.labelSmall, color = scheme.onSecondaryContainer)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(c.role, style = MaterialTheme.typography.labelMedium, color = scheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Surface(shape = RoundedCornerShape(20.dp), color = scheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(c.tagline, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                }
            }
        }
    }
}