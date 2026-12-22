package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * A single display segment for ruby/furigana rendering.
 * When [reading] is non-null, it is rendered directly above [text].
 */
data class FuriganaSegment(
    val text: String,
    val reading: String? = null
)

private data class SurfaceToken(
    val text: String,
    val isAnnotated: Boolean
)

/**
 * Segments [surface] + [reading] into aligned furigana segments without inventing
 * unverified per-kanji splits.
 *
 * Examples:
 * - "食べる", "たべる" -> [("食", "た"), ("べる", null)]
 * - "延長コード", "えんちょうコード" -> [("延長", "えんちょう"), ("コード", null)]
 * - "図書館", "としょかん" -> [("図書館", "としょかん")]
 * - "たべる", "たべる" -> [("たべる", null)]
 *
 * If literal anchors (kana/punctuation/symbols) cannot be aligned cleanly to [reading],
 * falls back safely to a single segment with the full reading above [surface].
 */
fun segmentFurigana(surface: String, reading: String): List<FuriganaSegment> {
    val trimmedSurface = surface.trim()
    val trimmedReading = reading.trim()

    if (trimmedSurface.isEmpty()) return emptyList()
    if (trimmedReading.isEmpty() || trimmedSurface == trimmedReading) {
        return listOf(FuriganaSegment(trimmedSurface, null))
    }

    val normalizedSurface = toHiragana(trimmedSurface)
    val normalizedReading = toHiragana(trimmedReading)
    if (normalizedSurface == normalizedReading) {
        return listOf(FuriganaSegment(trimmedSurface, null))
    }

    val tokens = tokenizeSurface(trimmedSurface)
    val hasAnnotated = tokens.any { it.isAnnotated }
    if (!hasAnnotated) {
        return listOf(FuriganaSegment(trimmedSurface, null))
    }

    if (tokens.size == 1 && tokens[0].isAnnotated) {
        return listOf(FuriganaSegment(trimmedSurface, trimmedReading))
    }

    val aligned = alignTokensToReading(
        tokens = tokens,
        originalReading = trimmedReading,
        normalizedReading = normalizedReading
    )

    return aligned ?: listOf(FuriganaSegment(trimmedSurface, trimmedReading))
}

private fun tokenizeSurface(surface: String): List<SurfaceToken> {
    val tokens = mutableListOf<SurfaceToken>()
    val current = StringBuilder()
    var currentIsAnnotated = isAnnotatedChar(surface[0])

    for (ch in surface) {
        val annotated = isAnnotatedChar(ch)
        if (annotated != currentIsAnnotated) {
            tokens.add(SurfaceToken(current.toString(), currentIsAnnotated))
            current.setLength(0)
            currentIsAnnotated = annotated
        }
        current.append(ch)
    }
    if (current.isNotEmpty()) {
        tokens.add(SurfaceToken(current.toString(), currentIsAnnotated))
    }
    return tokens
}

private fun isAnnotatedChar(ch: Char): Boolean {
    return ch in '\u4E00'..'\u9FFF' || // CJK Unified Ideographs
        ch in '\u3400'..'\u4DBF' ||    // CJK Extension A
        ch in '\uF900'..'\uFAFF' ||    // CJK Compatibility Ideographs
        ch == '\u3005' ||              // 々 (ideographic iteration mark)
        ch == '\u3006' ||              // 〆 (ideographic closing mark)
        ch == '\u3007' ||              // 〇 (ideographic number zero)
        ch in '0'..'9' ||              // ASCII digits (e.g. 1年 -> いちねん)
        ch in '\uFF10'..'\uFF19'       // Fullwidth digits
}

private fun toHiragana(text: String): String {
    val sb = StringBuilder(text.length)
    for (ch in text) {
        if (ch in '\u30A1'..'\u30F6') {
            sb.append((ch.code - 0x60).toChar())
        } else {
            sb.append(ch)
        }
    }
    return sb.toString()
}

private fun alignTokensToReading(
    tokens: List<SurfaceToken>,
    originalReading: String,
    normalizedReading: String
): List<FuriganaSegment>? {
    val tokenCount = tokens.size
    val readLen = normalizedReading.length

    val normalizedLiterals = Array(tokenCount) { idx ->
        if (tokens[idx].isAnnotated) "" else toHiragana(tokens[idx].text)
    }

    // Minimum reading characters required from token index i to the end.
    val minRemaining = IntArray(tokenCount + 1)
    for (i in tokenCount - 1 downTo 0) {
        minRemaining[i] = minRemaining[i + 1] + if (tokens[i].isAnnotated) 1 else normalizedLiterals[i].length
    }
    if (minRemaining[0] > readLen) return null

    // Memoize dead states to keep worst-case time bounded by O(tokenCount * readLen).
    val failed = Array(tokenCount + 1) { BooleanArray(readLen + 1) }
    val result = arrayOfNulls<FuriganaSegment>(tokenCount)

    fun dfs(tokenIdx: Int, readIdx: Int): Boolean {
        if (tokenIdx == tokenCount) return readIdx == readLen
        if (failed[tokenIdx][readIdx]) return false
        if (readIdx + minRemaining[tokenIdx] > readLen) {
            failed[tokenIdx][readIdx] = true
            return false
        }

        val token = tokens[tokenIdx]
        if (!token.isAnnotated) {
            val lit = normalizedLiterals[tokenIdx]
            if (normalizedReading.regionMatches(readIdx, lit, 0, lit.length)) {
                if (dfs(tokenIdx + 1, readIdx + lit.length)) {
                    result[tokenIdx] = FuriganaSegment(token.text, null)
                    return true
                }
            }
            failed[tokenIdx][readIdx] = true
            return false
        }

        val maxEnd = readLen - minRemaining[tokenIdx + 1]
        for (end in (readIdx + 1)..maxEnd) {
            if (dfs(tokenIdx + 1, end)) {
                result[tokenIdx] = FuriganaSegment(
                    text = token.text,
                    reading = originalReading.substring(readIdx, end)
                )
                return true
            }
        }

        failed[tokenIdx][readIdx] = true
        return false
    }

    return if (dfs(0, 0)) result.filterNotNull() else null
}

/**
 * Renders Japanese text with ruby/furigana positioned directly above each matching kanji run.
 * When [showFurigana] is false, renders plain [Text] with no reserved furigana space.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FuriganaText(
    text: String,
    reading: String,
    showFurigana: Boolean,
    textStyle: TextStyle,
    textColor: Color,
    furiganaColor: Color,
    modifier: Modifier = Modifier,
    furiganaFontSize: TextUnit = (textStyle.fontSize.value * 0.36f).coerceIn(11f, 20f).sp,
    furiganaFontWeight: FontWeight = FontWeight.SemiBold
) {
    if (!showFurigana) {
        Text(
            text = text,
            style = textStyle,
            color = textColor,
            textAlign = TextAlign.Center,
            modifier = modifier
        )
        return
    }

    val segments = remember(text, reading) {
        segmentFurigana(surface = text, reading = reading)
    }

    val hasAnyFurigana = segments.any { !it.reading.isNullOrBlank() }
    if (!hasAnyFurigana) {
        Text(
            text = text,
            style = textStyle,
            color = textColor,
            textAlign = TextAlign.Center,
            modifier = modifier
        )
        return
    }

    val furiganaStyle = remember(furiganaFontSize, furiganaFontWeight) {
        TextStyle(
            fontSize = furiganaFontSize,
            lineHeight = furiganaFontSize * 1.15f,
            fontWeight = furiganaFontWeight,
            platformStyle = PlatformTextStyle(includeFontPadding = false)
        )
    }

    val baseSegmentStyle = remember(textStyle) {
        textStyle.copy(
            platformStyle = PlatformTextStyle(includeFontPadding = false)
        )
    }

    val isSingleFallbackSegment = segments.size == 1
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Bottom),
        itemVerticalAlignment = Alignment.Bottom
    ) {
        segments.forEach { segment ->
            val hasReading = !segment.reading.isNullOrBlank()
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                modifier = if (hasReading) {
                    Modifier.padding(horizontal = 1.dp)
                } else {
                    Modifier
                }
            ) {
                if (hasReading) {
                    Text(
                        text = segment.reading!!,
                        style = furiganaStyle,
                        color = furiganaColor,
                        maxLines = if (isSingleFallbackSegment) Int.MAX_VALUE else 1,
                        softWrap = isSingleFallbackSegment,
                        textAlign = TextAlign.Center
                    )
                }
                Text(
                    text = segment.text,
                    style = baseSegmentStyle,
                    color = textColor,
                    maxLines = if (isSingleFallbackSegment) Int.MAX_VALUE else 1,
                    softWrap = isSingleFallbackSegment,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
