package com.example.data.curriculum

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal data class CurriculumPack(
    val levelId: String,
    val lessons: List<IrodoriLesson>,
    val kotobaCards: List<KotobaCard>,
    val kanjiCards: List<KanjiCard>,
    val kaiwaScenarios: List<KaiwaScenario>
)

internal object IrodoriCurriculumLoader {

    fun loadLevelFromAssets(context: Context, level: IrodoriLevel): CurriculumPack? {
        val fileName = when (level) {
            IrodoriLevel.STARTER -> "curriculum/irodori_starter.json"
            IrodoriLevel.A1 -> "curriculum/irodori_a1.json"
            IrodoriLevel.A2 -> "curriculum/irodori_a2.json"
        }
        return try {
            val raw = context.assets.open(fileName).bufferedReader().use { it.readText() }
            parsePack(JSONObject(raw))
        } catch (_: Exception) {
            null
        }
    }

    private fun parsePack(root: JSONObject): CurriculumPack {
        val levelId = root.optString("levelId", "STARTER")
        val lessonsArr = root.optJSONArray("lessons") ?: JSONArray()
        val kotobaArr = root.optJSONArray("kotobaCards") ?: JSONArray()
        val kanjiArr = root.optJSONArray("kanjiCards") ?: JSONArray()
        val kaiwaArr = root.optJSONArray("kaiwaScenarios") ?: JSONArray()

        val lessons = buildList(lessonsArr.length()) {
            for (i in 0 until lessonsArr.length()) {
                add(parseLesson(lessonsArr.getJSONObject(i), levelId))
            }
        }
        val kotoba = buildList(kotobaArr.length()) {
            for (i in 0 until kotobaArr.length()) {
                add(parseKotoba(kotobaArr.getJSONObject(i), levelId))
            }
        }
        val kanji = buildList(kanjiArr.length()) {
            for (i in 0 until kanjiArr.length()) {
                add(parseKanji(kanjiArr.getJSONObject(i), levelId))
            }
        }
        val kaiwa = buildList(kaiwaArr.length()) {
            for (i in 0 until kaiwaArr.length()) {
                add(parseKaiwa(kaiwaArr.getJSONObject(i), levelId))
            }
        }

        return CurriculumPack(
            levelId = levelId,
            lessons = lessons,
            kotobaCards = kotoba,
            kanjiCards = kanji,
            kaiwaScenarios = kaiwa
        )
    }

    private fun parseLesson(obj: JSONObject, defaultLevelId: String): IrodoriLesson {
        val unitsArr = obj.optJSONArray("units") ?: JSONArray()
        val units = buildList(unitsArr.length()) {
            for (i in 0 until unitsArr.length()) {
                add(parseUnit(unitsArr.getJSONObject(i)))
            }
        }
        val status = runCatching {
            LessonStatus.valueOf(obj.optString("status", "READY"))
        }.getOrDefault(LessonStatus.READY)

        return IrodoriLesson(
            id = obj.getString("id"),
            numberLabel = obj.getString("numberLabel"),
            titleJp = obj.getString("titleJp"),
            titleFurigana = obj.optString("titleFurigana", ""),
            titleId = obj.getString("titleId"),
            subtitleId = obj.optString("subtitleId", ""),
            levelTag = obj.optString("levelTag", ""),
            status = status,
            units = units,
            levelId = obj.optString("levelId", defaultLevelId)
        )
    }

    private fun parseUnit(obj: JSONObject): IrodoriUnit {
        val phrasesArr = obj.optJSONArray("phrases") ?: JSONArray()
        val phrases = buildList(phrasesArr.length()) {
            for (i in 0 until phrasesArr.length()) {
                add(parsePhrase(phrasesArr.getJSONObject(i)))
            }
        }
        val exArr = obj.optJSONArray("exercises") ?: JSONArray()
        val exercises = buildList(exArr.length()) {
            for (i in 0 until exArr.length()) {
                add(parseExercise(exArr.getJSONObject(i)))
            }
        }
        val accent = runCatching {
            UnitAccent.valueOf(obj.optString("accent", "TORII"))
        }.getOrDefault(UnitAccent.TORII)
        val layout = runCatching {
            StudyLayoutType.valueOf(obj.optString("studyLayout", "DIALOGUE"))
        }.getOrDefault(StudyLayoutType.DIALOGUE)

        return IrodoriUnit(
            id = obj.getString("id"),
            lessonId = obj.getString("lessonId"),
            order = obj.optInt("order", 1),
            audioTrack = obj.optString("audioTrack", ""),
            titleJp = obj.getString("titleJp"),
            titleFurigana = obj.optString("titleFurigana", ""),
            titleId = obj.getString("titleId"),
            canDoId = obj.optString("canDoId", ""),
            xpReward = obj.optInt("xpReward", 20),
            gemsReward = obj.optInt("gemsReward", 5),
            accent = accent,
            isBossReview = obj.optBoolean("isBossReview", false),
            pdfPageNumber = obj.optInt("pdfPageNumber", 1),
            studyLayout = layout,
            phrases = phrases,
            exercises = exercises
        )
    }

    private fun parsePhrase(obj: JSONObject): IrodoriPhrase = IrodoriPhrase(
        id = obj.getString("id"),
        lessonId = obj.getString("lessonId"),
        unitId = obj.getString("unitId"),
        japanese = obj.getString("japanese"),
        furigana = obj.optString("furigana", ""),
        romaji = obj.optString("romaji", ""),
        indonesian = obj.getString("indonesian"),
        speakerRole = obj.optString("speakerRole", "Pembicara"),
        usageNoteId = obj.optString("usageNoteId", ""),
        labelTag = obj.optString("labelTag", ""),
        sceneCueId = obj.optString("sceneCueId", "")
    )

    private fun parseExercise(obj: JSONObject): QuizExercise {
        val type = runCatching {
            ExerciseType.valueOf(obj.optString("type", "MULTIPLE_CHOICE_MEANING"))
        }.getOrDefault(ExerciseType.MULTIPLE_CHOICE_MEANING)

        val options = obj.optJSONArray("options")?.toStringList().orEmpty()
        val tokens = obj.optJSONArray("wordBankTokens")?.toStringList().orEmpty()
        val seq = obj.optJSONArray("correctSequence")?.toStringList().orEmpty()
        val pairsArr = obj.optJSONArray("matchPairs")
        val pairs = if (pairsArr != null) {
            buildList(pairsArr.length()) {
                for (i in 0 until pairsArr.length()) {
                    val p = pairsArr.getJSONObject(i)
                    add(
                        MatchPair(
                            id = p.getString("id"),
                            japanese = p.getString("japanese"),
                            reading = p.optString("reading", ""),
                            indonesian = p.getString("indonesian")
                        )
                    )
                }
            }
        } else {
            emptyList()
        }

        return QuizExercise(
            id = obj.getString("id"),
            type = type,
            promptId = obj.getString("promptId"),
            japaneseText = obj.optString("japaneseText", ""),
            furiganaText = obj.optString("furiganaText", ""),
            romajiText = obj.optString("romajiText", ""),
            audioJapanese = obj.optString("audioJapanese", ""),
            options = options,
            correctOption = obj.optString("correctOption", ""),
            wordBankTokens = tokens,
            correctSequence = seq,
            matchPairs = pairs,
            explanationId = obj.optString("explanationId", "")
        )
    }

    private fun parseKotoba(obj: JSONObject, defaultLevelId: String): KotobaCard = KotobaCard(
        id = obj.getString("id"),
        lessonId = obj.getString("lessonId"),
        japanese = obj.getString("japanese"),
        furigana = obj.optString("furigana", ""),
        romaji = obj.optString("romaji", ""),
        indonesian = obj.getString("indonesian"),
        categoryId = obj.optString("categoryId", ""),
        exampleJp = obj.optString("exampleJp", ""),
        exampleId = obj.optString("exampleId", ""),
        levelId = obj.optString("levelId", defaultLevelId)
    )

    private fun parseKanji(obj: JSONObject, defaultLevelId: String): KanjiCard = KanjiCard(
        id = obj.getString("id"),
        lessonId = obj.getString("lessonId"),
        character = obj.getString("character"),
        meaningId = obj.getString("meaningId"),
        onyomi = obj.optString("onyomi", "-"),
        kunyomi = obj.optString("kunyomi", "-"),
        strokes = obj.optInt("strokes", 1),
        mnemonicId = obj.optString("mnemonicId", ""),
        sampleWordJp = obj.optString("sampleWordJp", ""),
        sampleWordFurigana = obj.optString("sampleWordFurigana", ""),
        sampleWordId = obj.optString("sampleWordId", ""),
        levelId = obj.optString("levelId", defaultLevelId)
    )

    private fun parseKaiwa(obj: JSONObject, defaultLevelId: String): KaiwaScenario {
        val targets = obj.optJSONArray("targetPhrases")?.toStringList().orEmpty()
        val chipsArr = obj.optJSONArray("quickReplies") ?: JSONArray()
        val chips = buildList(chipsArr.length()) {
            for (i in 0 until chipsArr.length()) {
                val c = chipsArr.getJSONObject(i)
                add(
                    QuickReplyChip(
                        japanese = c.getString("japanese"),
                        romaji = c.optString("romaji", ""),
                        indonesian = c.optString("indonesian", "")
                    )
                )
            }
        }
        return KaiwaScenario(
            id = obj.getString("id"),
            lessonId = obj.getString("lessonId"),
            titleId = obj.getString("titleId"),
            subtitleId = obj.optString("subtitleId", ""),
            settingId = obj.optString("settingId", ""),
            senseiRoleId = obj.optString("senseiRoleId", ""),
            targetPhrases = targets,
            openingJapanese = obj.optString("openingJapanese", ""),
            openingFurigana = obj.optString("openingFurigana", ""),
            openingRomaji = obj.optString("openingRomaji", ""),
            openingIndonesian = obj.optString("openingIndonesian", ""),
            quickReplies = chips,
            levelId = obj.optString("levelId", defaultLevelId)
        )
    }

    private fun JSONArray.toStringList(): List<String> = buildList(length()) {
        for (i in 0 until length()) {
            add(getString(i))
        }
    }
}
