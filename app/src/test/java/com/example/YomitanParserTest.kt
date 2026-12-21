package com.example

import com.example.data.yomitan.YomitanEntryKind
import com.example.data.yomitan.YomitanParsedEntry
import com.example.data.yomitan.YomitanParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class YomitanParserTest {

    @Test
    fun parseIndex_readsTitleRevisionAndFormat() {
        val json = """
            {
              "title": "JMdict (ID)",
              "format": 3,
              "revision": "2026-12-01",
              "author": "Komunitas Kitsune",
              "description": "Kamus Jepang-Indonesia format Yomitan"
            }
        """.trimIndent()
        val meta = YomitanParser.parseIndex(json)
        assertEquals("JMdict (ID)", meta.title)
        assertEquals(3, meta.format)
        assertEquals("2026-12-01", meta.revision)
        assertEquals("Komunitas Kitsune", meta.author)
    }

    @Test(expected = IllegalArgumentException::class)
    fun parseIndex_missingTitleThrows() {
        YomitanParser.parseIndex("""{"format": 3}""")
    }

    @Test
    fun parseTermBank_handlesPlainStringsAndStructuredContent() {
        val json = """
            [
              ["食べる", "たべる", "v1 vt", "v1", 100, ["makan", "menyantap"], 1, "news"],
              ["猫", "ねこ", "n", "", 90, [
                {
                  "type": "structured-content",
                  "content": [
                    {"tag": "div", "content": "kucing"},
                    {"tag": "li", "content": [{"tag": "ruby", "content": ["愛", {"tag": "rt", "content": "あい"}]}, "hewan peliharaan"]},
                    {"type": "image", "path": "cat.png"}
                  ]
                }
              ], 2, ""]
            ]
        """.trimIndent()

        val entries = mutableListOf<YomitanParsedEntry>()
        val count = YomitanParser.parseTermBank(json) { entries.add(it) }

        assertEquals(2, count)
        assertEquals("食べる", entries[0].expression)
        assertEquals("たべる", entries[0].reading)
        assertEquals(YomitanEntryKind.TERM, entries[0].kind)
        assertTrue(entries[0].glossary.contains("1. makan"))
        assertTrue(entries[0].glossary.contains("2. menyantap"))

        assertEquals("猫", entries[1].expression)
        assertTrue(entries[1].glossary.contains("kucing"))
        assertTrue(entries[1].glossary.contains("愛"))
        assertTrue(entries[1].glossary.contains("(あい)"))
        assertFalse(entries[1].glossary.contains("cat.png"))
    }

    @Test
    fun parseKanjiBank_extractsReadingsMeaningsAndStats() {
        val json = """
            [
              ["水", "スイ", "みず", "kyouiku", ["air", "hari Rabu"], {"strokes": "4", "jlpt": "5"}]
            ]
        """.trimIndent()
        val entries = mutableListOf<YomitanParsedEntry>()
        val count = YomitanParser.parseKanjiBank(json) { entries.add(it) }

        assertEquals(1, count)
        assertEquals(YomitanEntryKind.KANJI, entries[0].kind)
        assertEquals("水", entries[0].expression)
        assertEquals("スイ", entries[0].onyomi)
        assertEquals("みず", entries[0].kunyomi)
        assertTrue(entries[0].glossary.contains("air; hari Rabu"))
        assertTrue(entries[0].glossary.contains("4 goresan"))
        assertTrue(entries[0].glossary.contains("JLPT N5"))
    }

    @Test
    fun parseTermMetaBank_supportsFrequencyAndPitch() {
        val json = """
            [
              ["日本", "freq", {"reading": "にほん", "frequency": {"value": 12, "displayValue": "12★"}}],
              ["日本", "pitch", {"reading": "にほん", "pitches": [{"position": 2}]}]
            ]
        """.trimIndent()
        val entries = mutableListOf<YomitanParsedEntry>()
        val count = YomitanParser.parseTermMetaBank(json) { entries.add(it) }

        assertEquals(2, count)
        assertEquals(YomitanEntryKind.META, entries[0].kind)
        assertEquals("Frekuensi: 12★", entries[0].glossary)
        assertEquals("Pitch Accent: [2]", entries[1].glossary)
    }

    @Test
    fun zipSafetyAndBankDetection_workProperly() {
        assertTrue(YomitanParser.isSafeZipEntry("term_bank_1.json"))
        assertTrue(YomitanParser.isSafeZipEntry("nested/index.json"))
        assertFalse(YomitanParser.isSafeZipEntry("../evil.json"))
        assertFalse(YomitanParser.isSafeZipEntry("__MACOSX/._index.json"))
        assertFalse(YomitanParser.isSafeZipEntry("readme.txt"))

        assertTrue(YomitanParser.isIndexFile("nested/index.json"))
        assertTrue(YomitanParser.isTermBankFile("term_bank_12.json"))
        assertTrue(YomitanParser.isKanjiBankFile("kanji_bank_1.json"))
        assertTrue(YomitanParser.isTermMetaBankFile("term_meta_bank_3.json"))
    }
}
