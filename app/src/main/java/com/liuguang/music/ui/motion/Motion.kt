package com.liuguang.music.ui.motion

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** 全局动效强度（来自设置：标准 1.0 / 轻快 1.6），乘在弹簧刚度上 */
val LocalMotionScale = compositionLocalOf { 1f }

/** 全 App 统一的弹簧物理参数：阻尼比越小回弹越明显，刚度越大响应越快 */
object Springs {
    const val DAMP_PLAYFUL = 0.42f
    const val DAMP_BOUNCY = 0.58f
    const val DAMP_SMOOTH = 0.74f
    const val DAMP_SETTLE = 0.86f
    const val STIFF_POP = 620f
    const val STIFF_QUICK = 460f
    const val STIFF_MEDIUM = 320f
    const val STIFF_GENTLE = 220f
}

/** 按压回弹：按下迅速缩小，松手带着一点过冲弹回原尺寸 */
@Composable
fun Modifier.pressScale(interactionSource: InteractionSource, pressedScale: Float = 0.94f): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val s by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = Springs.DAMP_PLAYFUL, stiffness = Springs.STIFF_POP * LocalMotionScale.current),
        label = "pressScale",
    )
    return graphicsLayer {
        scaleX = s
        scaleY = s
    }
}

/** 列表条目入场：依次错峰，从下方带一点回弹地滑入并淡入 */
@Composable
fun Modifier.enterStagger(index: Int, baseDelayMs: Int = 26, maxIndex: Int = 9): Modifier {
    val progress = remember { Animatable(0f) }
    val motion = LocalMotionScale.current
    LaunchedEffect(Unit) {
        delay((minOf(index, maxIndex) * baseDelayMs / motion).toLong())
        progress.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 300f * motion, visibilityThreshold = 0.001f))
    }
    return graphicsLayer {
        val p = progress.value
        alpha = p.coerceIn(0f, 1f)
        val s = 0.9f + 0.1f * p
        scaleX = s
        scaleY = s
        translationY = (1f - p) * 64.dp.toPx()
    }
}

/** 某个值变化时“啵”地弹一下（收藏爱心、选中标记等） */
@Composable
fun Modifier.popOnChange(key: Any?, from: Float = 0.55f, bouncy: Boolean = true): Modifier {
    val scale = remember { Animatable(1f) }
    val first = remember { booleanArrayOf(true) }
    val motion = LocalMotionScale.current
    LaunchedEffect(key) {
        if (first[0]) {
            first[0] = false
            return@LaunchedEffect
        }
        scale.snapTo(from)
        scale.animateTo(
            1f,
            if (bouncy) spring(dampingRatio = 0.32f, stiffness = 480f * motion)
            else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 700f, visibilityThreshold = 0.001f),
        )
    }
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/** 从下方淡入上弹的通用入场（弹窗内容、卡片等） */
@Composable
fun Modifier.popIn(initialOffsetDp: Float = 36f): Modifier {
    val progress = remember { Animatable(0f) }
    val motion = LocalMotionScale.current
    LaunchedEffect(Unit) {
        progress.animateTo(1f, spring(dampingRatio = 0.66f, stiffness = 340f * motion, visibilityThreshold = 0.001f))
    }
    return graphicsLayer {
        val p = progress.value
        alpha = p.coerceIn(0f, 1f)
        scaleX = 0.86f + 0.14f * p
        scaleY = 0.86f + 0.14f * p
        translationY = (1f - p) * initialOffsetDp.dp.toPx()
    }
}

/** 轻微呼吸缩放（播放中封面用），暂停时平滑回到 1.0 */
@Composable
fun Modifier.breathingScale(active: Boolean, amplitude: Float = 0.018f, periodMs: Int = 3600): Modifier {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(active) {
        if (active) {
            while (true) {
                anim.animateTo(1f, tween(periodMs / 2))
                anim.animateTo(0f, tween(periodMs / 2))
            }
        } else {
            anim.animateTo(0f, spring(dampingRatio = Springs.DAMP_SETTLE, stiffness = 180f))
        }
    }
    return graphicsLayer {
        val s = 1f + amplitude * anim.value
        scaleX = s
        scaleY = s
    }
}

// ===================================================================
// Material 3（Google）动效 token：整套 App 的大位移都用这里的弹簧与曲线
// ===================================================================

/** 弹簧速度档位：数值来自 Material 3 Expressive 的 spatial / effects 弹簧 */
enum class MotionSpeed(val stiffness: Float) { Fast(1400f), Default(700f), Slow(300f) }

/** 回弹档位：None 完全不过冲（最稳），Subtle 带一点点回弹，Bouncy 明显弹一下 */
enum class MotionBounce(val damping: Float) { None(1f), Subtle(0.85f), Bouncy(0.62f) }

object M3 {
    /** 强调缓动（Google 标志性曲线：起步慢、收尾极快且无过冲） */
    val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
    val Standard = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val StandardDecelerate = CubicBezierEasing(0f, 0f, 0f, 1f)
    val StandardAccelerate = CubicBezierEasing(0.3f, 0f, 1f, 1f)

    const val SHORT = 150
    const val MEDIUM = 250
    const val LONG = 400

    /** 空间弹簧：位置 / 尺寸 / 形状变化用，允许按 bounce 决定是否过冲 */
    fun <T> spatial(
        speed: MotionSpeed = MotionSpeed.Default,
        bounce: MotionBounce = MotionBounce.Subtle,
        scale: Float = 1f,
    ): SpringSpec<T> = spring(dampingRatio = bounce.damping, stiffness = speed.stiffness * scale)

    /** 效果弹簧：颜色 / 透明度等不带过冲 */
    fun <T> effects(speed: MotionSpeed = MotionSpeed.Default, scale: Float = 1f): SpringSpec<T> =
        spring(dampingRatio = 1f, stiffness = speed.stiffness * scale)

    fun <T> emphasized(durationMs: Int = MEDIUM) = tween<T>(durationMs, easing = Emphasized)
}

/** 共享轴 X（Material 3 推荐的标签页 / 分区切换）：同向位移 + 淡入淡出 + 轻微缩放 */
fun sharedAxisXEnter(direction: Int, scale: Float): EnterTransition =
    fadeIn(tween(220, easing = M3.StandardDecelerate)) +
        slideInHorizontally(M3.spatial(MotionSpeed.Default, MotionBounce.None, scale)) { it * direction / 8 } +
        scaleIn(M3.spatial(MotionSpeed.Fast, MotionBounce.None, scale), initialScale = 0.96f)

fun sharedAxisXExit(direction: Int, scale: Float): ExitTransition =
    fadeOut(tween(120, easing = M3.StandardAccelerate)) +
        slideOutHorizontally(tween(200, easing = M3.StandardAccelerate)) { -it * direction / 12 }

/** 共享轴 Y：整层页面从下方托起（搜索页、迷你播放条） */
fun sharedAxisYEnter(scale: Float, fraction: Int = 8): EnterTransition =
    fadeIn(tween(220, easing = M3.StandardDecelerate)) +
        slideInVertically(M3.spatial(MotionSpeed.Default, MotionBounce.Subtle, scale)) { it / fraction }

fun sharedAxisYExit(fraction: Int = 12): ExitTransition =
    fadeOut(tween(130, easing = M3.StandardAccelerate)) +
        slideOutVertically(tween(200, easing = M3.StandardAccelerate)) { it / fraction }

/** 淡入淡出 + 缩放（内容替换：空态 <-> 列表） */
fun fadeThroughEnter(scale: Float): EnterTransition =
    fadeIn(tween(220, easing = M3.StandardDecelerate)) +
        scaleIn(M3.spatial(MotionSpeed.Fast, MotionBounce.Subtle, scale), initialScale = 0.94f)

fun fadeThroughExit(): ExitTransition = fadeOut(tween(120, easing = M3.StandardAccelerate))
