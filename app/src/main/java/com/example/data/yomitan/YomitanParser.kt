package com.example.data.yomitan

import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure-Kotlin parser for Yomitan (and Yomichan) dictionary `.zip` JSON banks.
 * Supports:
 * - `index.json` (v1 / v3)
 * - `term_bank_*.json` including plain strings and nested `structured-content` objects
 * - `kanji_bank_*.json`
 * - `term_meta_bank_*.json` (frequency & pitch accent metadata)
 */
object YomitanParser {

    private const val MAX_CONTENT_DEPTH = 14
    private const val MAX_GLOSSARY_CHARS = 1800

    private val BLOCK_TAGS = setOf("div", "p", "li", "tr", "br", "h1", "h2", "h3", "h4", "table")

    private val TERM_BANK_REGEX = Regex("^term_bank_\\d+\\.json$", RegexOption.IGNORE_CASE)
    private val KANJI_BANK_REGEX = Regex("^kanji_bank_\\d+\\.json$", RegexOption.IGNORE_CASE)
    private val TERM_META_BANK_REGEX = Regex("^term_meta_bank_\\d+\\.json$", RegexOption.IGNORE_CASE)

    fun normalizeZipEntryName(rawName: String): String {
        val cleaned = rawName.replace('\\', '/').trimStart('/')
        return cleaned.substringAfterLast('/')
    }

    fun isSafeZipEntry(rawName: String): Boolean {
        if (rawName.isBlank()) return false
        val normalized = rawName.replace('\\', '/')
        if (normalized.contains("..") || normalized.startsWith("__MACOSX/")) return false
        return normalized.endsWith(".json", ignoreCase = true)
    }

    fun isIndexFile(entryName: String): Boolean =
        normalizeZipEntryName(entryName).equals("index.json", ignoreCase = true)

    fun isTermBankFile(entryName: String): Boolean =
        TERM_BANK_REGEX.matches(normalizeZipEntryName(entryName))

    fun isKanjiBankFile(entryName: String): Boolean =
        KANJI_BANK_REGEX.matches(normalizeZipEntryName(entryName))

    fun isTermMetaBankFile(entryName: String): Boolean =
        TERM_META_BANK_REGEX.matches(normalizeZipEntryName(entryName))

    fun parseIndex(jsonText: String): YomitanIndexMetadata {
        val obj = JSONObject(jsonText)
        val title = obj.optString("title").trim()
        if (title.isEmpty()) {
            throw IllegalArgumentException("File index.json tidak memiliki judul kamus (title).")
        }
        val format = when {
            obj.has("format") -> obj.optInt("format", 3)
            obj.has("version") -> obj.optInt("version", 3)
            else -> 3
        }
        return YomitanIndexMetadata(
            title = title.take(120),
            revision = obj.optString("revision").trim().take(64),
            format = format,
            author = obj.optString("author").trim().take(120),
            description = obj.optString("description").trim().take(400),
            url = obj.optString("url").trim().take(200),
            attribution = obj.optString("attribution").trim().take(400)
        )
    }

    fun parseTermBank(jsonText: String, onEntry: (YomitanParsedEntry) -> Unit): Int {
        val arr = JSONArray(jsonText)
        var count = 0
        for (i in 0 until arr.length()) {
            val row = arr.optJSONArray(i) ?: continue
            if (row.length() < 6) continue

            val expression = row.optString(0).trim()
            if (expression.isEmpty()) continue
            val reading = row.optString(1).trim()
            val defTags = row.optString(2).trim()
            val score = row.optInt(4, 0)
            val glossaryRaw = row.opt(5)
            val termTags = if (row.length() > 7) row.optString(7).trim() else ""

            val glossary = formatGlossary(glossaryRaw)
            if (glossary.isBlank()) continue

            val mergedTags = listOf(defTags, termTags)
                .filter { it.isNotBlank() }
                .joinToString(" ")
                .take(120)

            onEntry(
                YomitanParsedEntry(
                    kind = YomitanEntryKind.TERM,
                    expression = expression.take(120),
                    reading = reading.take(120),
                    glossary = glossary,
                    tags = mergedTags,
                    score = score
                )
            )
            count++
        }
        return count
    }

    fun parseKanjiBank(jsonText: String, onEntry: (YomitanParsedEntry) -> Unit): Int {
        val arr = JSONArray(jsonText)
        var count = 0
        for (i in 0 until arr.length()) {
            val row = arr.optJSONArray(i) ?: continue
            if (row.length() < 5) continue

            val character = row.optString(0).trim()
            if (character.isEmpty()) continue
            val onyomi = row.optString(1).trim().take(160)
            val kunyomi = row.optString(2).trim().take(160)
            val tags = row.optString(3).trim().take(120)
            val meaningsArr = row.optJSONArray(4)
            val meanings = buildList {
                if (meaningsArr != null) {
                    for (j in 0 until meaningsArr.length()) {
                        val m = meaningsArr.optString(j).trim()
                        if (m.isNotEmpty()) add(m)
                    }
                }
            }
            val statsText = if (row.length() > 5) {
                val statsObj = row.optJSONObject(5)
                if (statsObj != null) {
                    val strokes = statsObj.optString("strokes").trim()
                    val jlpt = statsObj.optString("jlpt").trim()
                    listOfNotNull(
                        strokes.takeIf { it.isNotBlank() }?.let { "$it goresan" },
                        jlpt.takeIf { it.isNotBlank() }?.let { "JLPT N$it" }
                    ).joinToString(" • ")
                } else ""
            } else ""

            val glossary = buildString {
                if (meanings.isNotEmpty()) append(meanings.joinToString("; "))
                if (statsText.isNotBlank()) {
                    if (isNotEmpty()) append("\n")
                    append(statsText)
                }
            }.ifBlank { "Entri kanji" }.take(MAX_GLOSSARY_CHARS)

            onEntry(
                YomitanParsedEntry(
                    kind = YomitanEntryKind.KANJI,
                    expression = character.take(16),
                    reading = listOf(onyomi, kunyomi).filter { it.isNotBlank() }.joinToString(" / ").take(160),
                    glossary = glossary,
                    tags = tags,
                    onyomi = onyomi,
                    kunyomi = kunyomi,
                    score = 0
                )
            )
            count++
        }
        return count
    }

    fun parseTermMetaBank(jsonText: String, onEntry: (YomitanParsedEntry) -> Unit): Int {
        val arr = JSONArray(jsonText)
        var count = 0
        for (i in 0 until arr.length()) {
            val row = arr.optJSONArray(i) ?: continue
            if (row.length() < 3) continue

            val expression = row.optString(0).trim()
            val mode = row.optString(1).trim().lowercase()
            val data = row.opt(2)
            if (expression.isEmpty() || mode.isEmpty() || data == null) continue

            var reading = ""
            val summary = when (mode) {
                "freq" -> when (data) {
                    is Number -> "Frekuensi: #$data"
                    is String -> "Frekuensi: $data"
                    is JSONObject -> {
                        reading = data.optString("reading").trim()
                        val freqVal = data.opt("frequency")
                        val formatted = when (freqVal) {
                            is JSONObject -> freqVal.optString("displayValue")
                                .ifBlank { freqVal.optString("value") }
                            else -> freqVal?.toString().orEmpty()
                        }
                        if (formatted.isNotBlank()) "Frekuensi: $formatted" else ""
                    }
                    else -> ""
                }
                "pitch" -> if (data is JSONObject) {
                    reading = data.optString("reading").trim()
                    val pitches = data.optJSONArray("pitches")
                    val posList = buildList {
                        if (pitches != null) {
                            for (j in 0 until pitches.length()) {
                                val pObj = pitches.optJSONObject(j) ?: continue
                                if (pObj.has("position")) {
                                    add("[${pObj.optInt("position")}]")
                                }
                            }
                        }
                    }
                    if (posList.isNotEmpty()) "Pitch Accent: ${posList.joinToString(" ")}" else ""
                } else ""
                else -> ""
            }

            if (summary.isBlank()) continue
            onEntry(
                YomitanParsedEntry(
                    kind = YomitanEntryKind.META,
                    expression = expression.take(120),
                    reading = reading.take(120),
                    glossary = summary.take(MAX_GLOSSARY_CHARS),
                    tags = mode,
                    score = 0
                )
            )
            count++
        }
        return count
    }

    internal fun formatGlossary(raw: Any?): String {
        val sb = StringBuilder()
        when (raw) {
            is JSONArray -> {
                var idx = 0
                for (i in 0 until raw.length()) {
                    if (sb.length >= MAX_GLOSSARY_CHARS) break
                    val partSb = StringBuilder()
                    extractStructuredContentText(raw.opt(i), partSb, depth = 0)
                    val cleaned = cleanupWhitespace(partSb.toString())
                    if (cleaned.isNotEmpty()) {
                        idx++
                        if (sb.isNotEmpty()) sb.append("\n")
                        if (raw.length() > 1) {
                            sb.append("$idx. ")
                        }
                        sb.append(cleaned)
                    }
                }
            }
            else -> extractStructuredContentText(raw, sb, depth = 0)
        }
        return cleanupWhitespace(sb.toString()).take(MAX_GLOSSARY_CHARS)
    }

    private fun extractStructuredContentText(node: Any?, out: StringBuilder, depth: Int) {
        if (node == null || node == JSONObject.NULL || depth > MAX_CONTENT_DEPTH || out.length >= MAX_GLOSSARY_CHARS) {
            return
        }
        when (node) {
            is String -> out.append(node)
            is Number, is Boolean -> out.append(node.toString())
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.length >= MAX_GLOSSARY_CHARS) break
                    extractStructuredContentText(node.opt(i), out, depth + 1)
                    if (i < node.length() - 1 && out.isNotEmpty()) {
                        val lastChar = out.last()
                        if (lastChar != ' ' && lastChar != '\n') out.append(' ')
                    }
                }
            }
            is JSONObject -> {
                val type = node.optString("type").trim()
                if (type == "image") return
                if (type == "text") {
                    out.append(node.optString("text"))
                    return
                }
                val tag = node.optString("tag").trim().lowercase()
                if (tag == "rt") {
                    // Keep furigana subtly in parentheses
                    val inner = StringBuilder()
                    extractStructuredContentText(node.opt("content"), inner, depth + 1)
                    val txt = inner.toString().trim()
                    if (txt.isNotEmpty()) out.append("($txt)")
                    return
                }
                val isBlock = tag in BLOCK_TAGS
                if (isBlock && out.isNotEmpty() && out.last() != '\n') {
                    out.append('\n')
                }
                if (node.has("content")) {
                    extractStructuredContentText(node.opt("content"), out, depth + 1)
                }
                if (isBlock && out.isNotEmpty() && out.last() != '\n') {
                    out.append('\n')
                }
            }
        }
    }

    private fun cleanupWhitespace(raw: String): String {
        return raw
            .replace("\r\n", "\n")
            .lines()
            .map { line -> line.replace(Regex("[ \t]{2,}"), " ").trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
    }
}
