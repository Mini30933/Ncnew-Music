package com.liuguang.music.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.liuguang.music.data.AppSettings
import com.liuguang.music.ui.motion.LocalMotionScale

/** 根据种子色生成一整套协调的明/暗配色（用于 Android 12 以下或关闭动态取色时） */
fun schemeFromSeed(seed: Color, dark: Boolean): ColorScheme {
    return if (dark) {
        val surface = blend(Color(0xFF131118), seed, 0.045f)
        darkColorScheme(
            primary = tone(seed, 0.62f, 0.96f),
            onPrimary = tone(seed, 0.55f, 0.15f),
            primaryContainer = tone(seed, 0.52f, 0.32f),
            onPrimaryContainer = tone(seed, 0.36f, 0.94f),
            inversePrimary = tone(seed, 0.6f, 0.42f),
            secondary = tone(seed, 0.28f, 0.84f),
            onSecondary = tone(seed, 0.22f, 0.18f),
            secondaryContainer = tone(seed, 0.3f, 0.3f),
            onSecondaryContainer = tone(seed, 0.2f, 0.93f),
            tertiary = tone(seed, 0.5f, 0.88f),
            onTertiary = tone(seed, 0.42f, 0.17f),
            tertiaryContainer = tone(seed, 0.42f, 0.31f),
            onTertiaryContainer = tone(seed, 0.3f, 0.93f),
            background = surface,
            onBackground = Color(0xFFECE6F0),
            surface = surface,
            onSurface = Color(0xFFECE6F0),
            surfaceVariant = blend(Color(0xFF25222E), seed, 0.07f),
            onSurfaceVariant = Color(0xFFCBC4D6),
            surfaceTint = tone(seed, 0.62f, 0.96f),
            inverseSurface = Color(0xFFECE6F0),
            inverseOnSurface = Color(0xFF312F38),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6),
            outline = Color(0xFF958F9F),
            outlineVariant = Color(0xFF46424F),
            scrim = Color.Black,
            surfaceBright = blend(Color(0xFF383540), seed, 0.06f),
            surfaceDim = blend(Color(0xFF0F0D14), seed, 0.04f),
            surfaceContainerLowest = blend(Color(0xFF0C0A11), seed, 0.04f),
            surfaceContainerLow = blend(Color(0xFF19161F), seed, 0.05f),
            surfaceContainer = blend(Color(0xFF1E1B25), seed, 0.055f),
            surfaceContainerHigh = blend(Color(0xFF282530), seed, 0.06f),
            surfaceContainerHighest = blend(Color(0xFF332F3B), seed, 0.065f),
        )
    } else {
        val surface = tone(seed, 0.3f, 0.985f)
        lightColorScheme(
            primary = tone(seed, 0.82f, 0.5f),
            onPrimary = Color.White,
            primaryContainer = tone(seed, 0.42f, 0.93f),
            onPrimaryContainer = tone(seed, 0.78f, 0.24f),
            inversePrimary = tone(seed, 0.6f, 0.88f),
            secondary = tone(seed, 0.34f, 0.46f),
            onSecondary = Color.White,
            secondaryContainer = tone(seed, 0.38f, 0.92f),
            onSecondaryContainer = tone(seed, 0.48f, 0.22f),
            tertiary = tone(seed, 0.56f, 0.48f),
            onTertiary = Color.White,
            tertiaryContainer = tone(seed, 0.48f, 0.92f),
            onTertiaryContainer = tone(seed, 0.56f, 0.22f),
            background = surface,
            onBackground = tone(seed, 0.32f, 0.11f),
            surface = surface,
            onSurface = tone(seed, 0.32f, 0.11f),
            surfaceVariant = tone(seed, 0.22f, 0.92f),
            onSurfaceVariant = tone(seed, 0.2f, 0.33f),
            surfaceTint = tone(seed, 0.82f, 0.5f),
            inverseSurface = tone(seed, 0.22f, 0.2f),
            inverseOnSurface = tone(seed, 0.2f, 0.95f),
            error = Color(0xFFB3261E),
            onError = Color.White,
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002),
            outline = tone(seed, 0.14f, 0.5f),
            outlineVariant = tone(seed, 0.18f, 0.78f),
            scrim = Color.Black,
            surfaceBright = tone(seed, 0.3f, 0.99f),
            surfaceDim = tone(seed, 0.28f, 0.89f),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = tone(seed, 0.3f, 0.965f),
            surfaceContainer = tone(seed, 0.3f, 0.945f),
            surfaceContainerHigh = tone(seed, 0.28f, 0.925f),
            surfaceContainerHighest = tone(seed, 0.26f, 0.9f),
        )
    }
}

@Composable
fun LiuguangTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val dark = when (settings.darkMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val seed = SeedColors.getOrElse(settings.seedIndex) { SeedColors[0] }.seed
    val scheme = remember(settings.dynamicColor, settings.seedIndex, dark) {
        if (settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            schemeFromSeed(seed, dark)
        }
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            (view.context as? Activity)?.window?.let { w ->
                val controller = WindowCompat.getInsetsController(w, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }
    }
    CompositionLocalProvider(LocalMotionScale provides settings.motionScale.coerceIn(0.5f, 2.5f)) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography, shapes = AppShapes, content = content)
    }
}