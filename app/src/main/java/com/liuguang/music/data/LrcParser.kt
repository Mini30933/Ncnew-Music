package com.liuguang.music.data

import androidx.compose.runtime.Immutable

@Immutable
data class LrcLine(val timeMs: Long, val text: String)

/** LRC 歌词解析（纯 Kotlin，可在 JVM 单测） */
object LrcParser {
    private val tagRegex = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")

    fun parse(raw: String): List<LrcLine> {
        val out = ArrayList<LrcLine>()
        raw.lineSequence().forEach { line ->
            val matches = tagRegex.findAll(line).toList()
            if (matches.isEmpty()) return@forEach
            val text = tagRegex.replace(line, "").trim()
            if (text.isEmpty()) return@forEach
            matches.forEach { m ->
                val min = m.groupValues[1].toLongOrNull() ?: return@forEach
                val sec = m.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = m.groupValues[3]
                val frac = when (fracRaw.length) {
                    0 -> 0L
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10
                    else -> fracRaw.take(3).toLongOrNull() ?: 0L
                }
                out.add(LrcLine(min * 60_000 + sec * 1_000 + frac, text))
            }
        }
        out.sortBy { it.timeMs }
        return out
    }

    /** 找到当前播放时间对应的歌词行下标，没有则返回 -1 */
    fun indexAt(lines: List<LrcLine>, positionMs: Long): Int {
        var lo = 0; var hi = lines.size - 1; var ans = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (lines[mid].timeMs <= positionMs) { ans = mid; lo = mid + 1 } else hi = mid - 1
        }
        return ans
    }
}