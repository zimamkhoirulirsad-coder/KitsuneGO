package com.example

import com.example.ui.components.FuriganaSegment
import com.example.ui.components.segmentFurigana
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FuriganaSegmentationTest {

    @Test
    fun mixedKanjiAndOkurigana_alignsFuriganaOnlyAboveKanji() {
        assertEquals(
            listOf(
                FuriganaSegment("食", "た"),
                FuriganaSegment("べる", null)
            ),
            segmentFurigana("食べる", "たべる")
        )

        assertEquals(
            listOf(
                FuriganaSegment("知", "し"),
                FuriganaSegment("り", null),
                FuriganaSegment("合", "あ"),
                FuriganaSegment("い", null)
            ),
            segmentFurigana("知り合い", "しりあい")
        )

        assertEquals(
            listOf(
                FuriganaSegment("食", "た"),
                FuriganaSegment("べ", null),
                FuriganaSegment("物", "もの")
            ),
            segmentFurigana("食べ物", "たべもの")
        )

        assertEquals(
            listOf(
                FuriganaSegment("お", null),
                FuriganaSegment("土産", "みやげ")
            ),
            segmentFurigana("お土産", "おみやげ")
        )

        assertEquals(
            listOf(
                FuriganaSegment("聞", "き"),
                FuriganaSegment("き", null),
                FuriganaSegment("取", "と"),
                FuriganaSegment("り", null)
            ),
            segmentFurigana("聞き取り", "ききとり")
        )

        assertEquals(
            listOf(
                FuriganaSegment("元気", "げんき"),
                FuriganaSegment("（な）", null)
            ),
            segmentFurigana("元気（な）", "げんき（な）")
        )

        assertEquals(
            listOf(
                FuriganaSegment("日本語", "にほんご"),
                FuriganaSegment("の", null),
                FuriganaSegment("勉強", "べんきょう")
            ),
            segmentFurigana("日本語の勉強", "にほんごのべんきょう")
        )
    }

    @Test
    fun pureKanji_keepsWholeKanjiRunWithoutFabricatingPerKanjiSplit() {
        assertEquals(
            listOf(FuriganaSegment("図書館", "としょかん")),
            segmentFurigana("図書館", "としょかん")
        )

        assertEquals(
            listOf(FuriganaSegment("先輩", "せんぱい")),
            segmentFurigana("先輩", "せんぱい")
        )

        assertEquals(
            listOf(FuriganaSegment("今日", "きょう")),
            segmentFurigana("今日", "きょう")
        )
    }

    @Test
    fun pureKana_returnsSingleSegmentWithoutFurigana() {
        assertEquals(
            listOf(FuriganaSegment("たべる", null)),
            segmentFurigana("たべる", "たべる")
        )

        assertEquals(
            listOf(FuriganaSegment("おかげさまで", null)),
            segmentFurigana("おかげさまで", "おかげさまで")
        )

        assertEquals(
            listOf(FuriganaSegment("コーヒー", null)),
            segmentFurigana("コーヒー", "コーヒー")
        )

        assertEquals(
            listOf(FuriganaSegment("カタカナ", null)),
            segmentFurigana("カタカナ", "かたかな")
        )
    }

    @Test
    fun mixedKatakanaAndKanji_annotatesOnlyKanjiRun() {
        assertEquals(
            listOf(
                FuriganaSegment("延長", "えんちょう"),
                FuriganaSegment("コード", null)
            ),
            segmentFurigana("延長コード", "えんちょうコード")
        )

        assertEquals(
            listOf(
                FuriganaSegment("延長", "えんちょう"),
                FuriganaSegment("コード", null)
            ),
            segmentFurigana("延長コード", "えんちょうこーど")
        )

        assertEquals(
            listOf(
                FuriganaSegment("ゴミ", null),
                FuriganaSegment("箱", "ばこ")
            ),
            segmentFurigana("ゴミ箱", "ごみばこ")
        )
    }

    @Test
    fun emptyOrSameReading_handlesGracefullyWithoutFurigana() {
        assertTrue(segmentFurigana("", "たべる").isEmpty())
        assertTrue(segmentFurigana("   ", "   ").isEmpty())

        assertEquals(
            listOf(FuriganaSegment("食べる", null)),
            segmentFurigana("食べる", "")
        )

        assertEquals(
            listOf(FuriganaSegment("食べる", null)),
            segmentFurigana("食べる", "   ")
        )

        assertEquals(
            listOf(FuriganaSegment("たべる", null)),
            segmentFurigana("たべる", "たべる")
        )
    }

    @Test
    fun digitsWithKanji_alignsCountersCleanly() {
        assertEquals(
            listOf(FuriganaSegment("1年", "いちねん")),
            segmentFurigana("1年", "いちねん")
        )

        assertEquals(
            listOf(
                FuriganaSegment("1", "いっ"),
                FuriganaSegment("か", null),
                FuriganaSegment("月", "げつ")
            ),
            segmentFurigana("1か月", "いっかげつ")
        )
    }

    @Test
    fun mismatchedReading_fallsBackSafelyToFullSegment() {
        assertEquals(
            listOf(FuriganaSegment("～になる（1年になる）", "～になる")),
            segmentFurigana("～になる（1年になる）", "～になる")
        )
    }
}
