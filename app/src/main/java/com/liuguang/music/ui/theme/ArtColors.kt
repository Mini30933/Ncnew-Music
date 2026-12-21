package com.liuguang.music.ui.theme

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 播放页整套配色：由专辑封面取色得到，随歌曲切换而平滑过渡 */
data class ArtColors(
    val top: Color,
    val bottom: Color,
    val accent: Color,
    val onBg: Color,
    val onBgSecondary: Color,
    val chip: Color,
    val glowA: Color,
    val glowB: Color,
) {
    companion object {
        fun fromSeed(dominant: Color, second: Color, dark: Boolean): ArtColors {
            val hsv = FloatArray(3)
            android.graphics.Color.colorToHSV(dominant.toArgb(), hsv)
            hsv[1] = (hsv[1].coerceAtLeast(0.35f) * 0.92f).coerceIn(0f, 1f)
            hsv[2] = if (dark) 0.82f else 0.86f
            val d = Color(android.graphics.Color.HSVToColor(hsv))
            return if (dark) {
                val top = blend(d, Color.Black, 0.36f)
                val bottom = blend(blend(d, second, 0.22f), Color.Black, 0.84f)
                val accent = tone(d, 0.62f, 0.98f)
                ArtColors(
                    top = top, bottom = bottom, accent = accent,
                    onBg = Color.White, onBgSecondary = Color.White.copy(alpha = 0.72f),
                    chip = Color.White.copy(alpha = 0.13f),
                    glowA = blend(d, Color.White, 0.3f).copy(alpha = 0.5f),
                    glowB = blend(second, Color.White, 0.25f).copy(alpha = 0.42f),
                )
            } else {
                val top = blend(d, Color.White, 0.58f)
                val bottom = blend(blend(d, second, 0.3f), Color.White, 0.87f)
                val ink = blend(d, Color.Black, 0.82f)
                ArtColors(
                    top = top, bottom = bottom, accent = tone(d, 0.85f, 0.42f),
                    onBg = ink, onBgSecondary = ink.copy(alpha = 0.66f),
                    chip = Color.White.copy(alpha = 0.56f),
                    glowA = Color.White.copy(alpha = 0.5f),
                    glowB = blend(d, Color.White, 0.45f).copy(alpha = 0.38f),
                )
            }
        }
    }
}

private object ArtColorCache {
    private val cache = LruCache<String, Pair<Int, Int>>(48)

    fun get(context: Context, artUri: String): Pair<Int, Int>? {
        cache.get(artUri)?.let { return it }
        val bmp = runCatching {
            val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
            val input = if (artUri.startsWith("file://")) {
                Uri.parse(artUri).path?.let { java.io.File(it).inputStream() }
            } else {
                context.contentResolver.openInputStream(Uri.parse(artUri))
            }
            input?.use { BitmapFactory.decodeStream(it, null, opts) }
        }.getOrNull() ?: return null
        val result = runCatching {
            val palette = Palette.from(bmp).clearFilters().generate()
            val candidates = listOf(
                palette.dominantSwatch, palette.vibrantSwatch, palette.darkVibrantSwatch,
                palette.mutedSwatch, palette.lightVibrantSwatch,
            ).filterNotNull()
            if (candidates.isEmpty()) null else {
                val first = candidates[0].rgb
                val second = candidates.getOrNull(1)?.rgb ?: first
                first to second
            }
        }.getOrNull()
        runCatching { bmp.recycle() }
        if (result != null) cache.put(artUri, result)
        return result
    }
}

@Composable
fun rememberArtColors(artUri: String?): ArtColors {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    val fallback = remember(scheme.primary, scheme.tertiary, dark) { ArtColors.fromSeed(scheme.primary, scheme.tertiary, dark) }
    val pair by produceState<Pair<Color, Color>?>(initialValue = null, artUri) {
        value = if (artUri == null) null else withContext(Dispatchers.IO) {
            ArtColorCache.get(context, artUri)?.let { Color(it.first) to Color(it.second) }
        }
    }
    val target = if (pair != null) ArtColors.fromSeed(pair!!.first, pair!!.second, dark) else fallback
    val spec = spring<Color>(dampingRatio = 0.86f, stiffness = 110f)
    val top by animateColorAsState(target.top, spec, label = "artTop")
    val bottom by animateColorAsState(target.bottom, spec, label = "artBottom")
    val accent by animateColorAsState(target.accent, spec, label = "artAccent")
    val onBg by animateColorAsState(target.onBg, spec, label = "artOnBg")
    val onBgSecondary by animateColorAsState(target.onBgSecondary, spec, label = "artOnBgSec")
    val chip by animateColorAsState(target.chip, spec, label = "artChip")
    val glowA by animateColorAsState(target.glowA, spec, label = "artGlowA")
    val glowB by animateColorAsState(target.glowB, spec, label = "artGlowB")
    return ArtColors(top, bottom, accent, onBg, onBgSecondary, chip, glowA, glowB)
}