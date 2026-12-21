package com.example.data.anki

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val ANKI_PREFS_NAME = "kitsunego_anki_store"
private const val KEY_SRS_PROGRESS = "srs_progress_json"
private const val KEY_CUSTOM_DECKS = "custom_decks_json"
private const val KEY_CUSTOM_CARDS = "custom_cards_json"
private const val KEY_DAILY_REVIEWS = "daily_reviews_json"
private const val KEY_DAILY_CARD_GOAL = "daily_card_goal"
private const val KEY_CARD_FLAGS = "card_flags_json"
private const val KEY_BURIED_DATE = "buried_date_key"
private const val KEY_BURIED_IDS = "buried_card_ids_json"
private const val KEY_SELECTED_TRACK = "selected_study_track_id"

/**
 * Persistent local storage for Anki SM-2 scheduling state, custom user decks,
 * custom user flashcards, and daily review history (for the Anki calendar heatmap).
 *
 * All JSON parsing & serialization runs on a serialized background IO dispatcher
 * so UI startup, scrolling, and rapid flashcard grading remain 100% jank-free.
 */
class AnkiStorage(context: Context, userId: String = "default") {

    private val appContext = context.applicationContext
    private val safeUserKey = userId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(48).ifBlank { "default" }
    private val prefs by lazy {
        appContext.getSharedPreferences("${ANKI_PREFS_NAME}_$safeUserKey", Context.MODE_PRIVATE)
    }

    @Suppress("OPT_IN_USAGE")
    private val ioDispatcher = Dispatchers.IO.limitedParallelism(1)
    private val ioScope = CoroutineScope(SupervisorJob() + ioDispatcher)

    private val _srsProgress = MutableStateFlow<Map<String, CardSrsProgress>>(emptyMap())
    val srsProgress: StateFlow<Map<String, CardSrsProgress>> = _srsProgress.asStateFlow()

    private val _customDecks = MutableStateFlow<List<FlashcardDeck>>(emptyList())
    val customDecks: StateFlow<List<FlashcardDeck>> = _customDecks.asStateFlow()

    private val _customCards = MutableStateFlow<List<FlashcardItem>>(emptyList())
    val customCards: StateFlow<List<FlashcardItem>> = _customCards.asStateFlow()

    private val _dailyReviewHistory = MutableStateFlow<Map<String, Int>>(emptyMap())
    val dailyReviewHistory: StateFlow<Map<String, Int>> = _dailyReviewHistory.asStateFlow()

    private val _dailyCardGoal = MutableStateFlow(20)
    val dailyCardGoal: StateFlow<Int> = _dailyCardGoal.asStateFlow()

    private val _cardFlags = MutableStateFlow<Map<String, Int>>(emptyMap())
    val cardFlags: StateFlow<Map<String, Int>> = _cardFlags.asStateFlow()

    private val _buriedTodayIds = MutableStateFlow<Set<String>>(emptySet())
    val buriedTodayIds: StateFlow<Set<String>> = _buriedTodayIds.asStateFlow()

    private val _selectedTrackId = MutableStateFlow<String?>(null)
    val selectedTrackId: StateFlow<String?> = _selectedTrackId.asStateFlow()

    init {
        ioScope.launch {
            _srsProgress.value = loadSrsProgress()
            _customDecks.value = loadCustomDecks()
            _customCards.value = loadCustomCards()
            _dailyReviewHistory.value = loadDailyReviewHistory()
            _dailyCardGoal.value = prefs.getInt(KEY_DAILY_CARD_GOAL, 20).coerceIn(5, 200)
            _cardFlags.value = loadCardFlags()
            _buriedTodayIds.value = loadBuriedTodayIds()
            _selectedTrackId.value = prefs.getString(KEY_SELECTED_TRACK, null)
        }
    }

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun saveCardProgress(progress: CardSrsProgress) {
        val next = _srsProgress.value.toMutableMap()
        next[progress.cardId] = progress
        _srsProgress.value = next
        ioScope.launch { persistSrsProgress(next) }
    }

    fun restoreCardProgress(cardId: String, previous: CardSrsProgress?) {
        val next = _srsProgress.value.toMutableMap()
        if (previous == null) {
            next.remove(cardId)
        } else {
            next[cardId] = previous
        }
        _srsProgress.value = next
        ioScope.launch { persistSrsProgress(next) }
    }

    fun resetCardProgress(cardId: String) {
        val next = _srsProgress.value.toMutableMap()
        next.remove(cardId)
        _srsProgress.value = next
        ioScope.launch { persistSrsProgress(next) }
    }

    fun resetDeckProgress(cardIds: Collection<String>) {
        val next = _srsProgress.value.toMutableMap()
        cardIds.forEach { next.remove(it) }
        _srsProgress.value = next
        ioScope.launch { persistSrsProgress(next) }
    }

    fun incrementTodayReviewCount(delta: Int = 1) {
        val key = todayKey()
        val next = _dailyReviewHistory.value.toMutableMap()
        val updated = ((next[key] ?: 0) + delta).coerceAtLeast(0)
        next[key] = updated
        _dailyReviewHistory.value = next
        ioScope.launch { persistDailyHistory(next) }
    }

    fun setDailyCardGoal(goal: Int) {
        val clamped = goal.coerceIn(5, 200)
        _dailyCardGoal.value = clamped
        ioScope.launch { prefs.edit().putInt(KEY_DAILY_CARD_GOAL, clamped).apply() }
    }

    fun cycleCardFlag(cardId: String): Int {
        val next = _cardFlags.value.toMutableMap()
        val current = next[cardId] ?: 0
        val nextFlag = (current + 1) % 5 // 0=None, 1=Red, 2=Orange, 3=Green, 4=Blue
        if (nextFlag == 0) next.remove(cardId) else next[cardId] = nextFlag
        _cardFlags.value = next
        ioScope.launch { persistCardFlags(next) }
        return nextFlag
    }

    fun currentBuriedIds(): Set<String> {
        val savedDate = prefs.getString(KEY_BURIED_DATE, null)
        if (savedDate != null && savedDate != todayKey()) {
            _buriedTodayIds.value = emptySet()
            return emptySet()
        }
        return _buriedTodayIds.value
    }

    fun buryCardToday(cardId: String) {
        val today = todayKey()
        val next = currentBuriedIds() + cardId
        _buriedTodayIds.value = next
        ioScope.launch { persistBuriedTodayIds(today, next) }
    }

    fun unburyCardToday(cardId: String) {
        val today = todayKey()
        val next = currentBuriedIds() - cardId
        _buriedTodayIds.value = next
        ioScope.launch { persistBuriedTodayIds(today, next) }
    }

    fun setSelectedTrackId(trackId: String) {
        _selectedTrackId.value = trackId
        ioScope.launch { prefs.edit().putString(KEY_SELECTED_TRACK, trackId).apply() }
    }

    fun addOrUpdateCustomDeck(deck: FlashcardDeck) {
        val current = _customDecks.value.toMutableList()
        val idx = current.indexOfFirst { it.id == deck.id }
        if (idx >= 0) current[idx] = deck else current.add(0, deck)
        _customDecks.value = current
        ioScope.launch { persistCustomDecks(current) }
    }

    fun deleteCustomDeck(deckId: String) {
        val nextDecks = _customDecks.value.filterNot { it.id == deckId }
        val removedCardIds = _customCards.value.filter { it.deckId == deckId }.map { it.id }.toSet()
        val nextCards = _customCards.value.filterNot { it.deckId == deckId }
        _customDecks.value = nextDecks
        _customCards.value = nextCards
        ioScope.launch {
            persistCustomDecks(nextDecks)
            persistCustomCards(nextCards)
        }
        if (removedCardIds.isNotEmpty()) {
            resetDeckProgress(removedCardIds)
        }
    }

    fun addOrUpdateCustomCard(card: FlashcardItem) {
        val current = _customCards.value.toMutableList()
        val idx = current.indexOfFirst { it.id == card.id }
        if (idx >= 0) current[idx] = card else current.add(0, card)
        _customCards.value = current
        ioScope.launch { persistCustomCards(current) }
    }

    fun deleteCustomCard(cardId: String) {
        val nextCards = _customCards.value.filterNot { it.id == cardId }
        _customCards.value = nextCards
        ioScope.launch { persistCustomCards(nextCards) }
        resetCardProgress(cardId)
    }

    private fun loadSrsProgress(): Map<String, CardSrsProgress> {
        val raw = prefs.getString(KEY_SRS_PROGRESS, null) ?: return emptyMap()
        return runCatching {
            val arr = JSONArray(raw)
            val map = LinkedHashMap<String, CardSrsProgress>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.getString("cardId")
                val state = runCatching { CardSrsState.valueOf(o.optString("state", "NEW")) }
                    .getOrDefault(CardSrsState.NEW)
                map[id] = CardSrsProgress(
                    cardId = id,
                    state = state,
                    easeFactor = o.optDouble("easeFactor", 2.5).toFloat(),
                    intervalMinutes = o.optLong("intervalMinutes", 0L),
                    repetitions = o.optInt("repetitions", 0),
                    lapses = o.optInt("lapses", 0),
                    totalReviews = o.optInt("totalReviews", 0),
                    correctReviews = o.optInt("correctReviews", 0),
                    nextReviewAtMillis = o.optLong("nextReviewAtMillis", 0L),
                    lastReviewedAtMillis = o.optLong("lastReviewedAtMillis", 0L)
                )
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun persistSrsProgress(map: Map<String, CardSrsProgress>) {
        val arr = JSONArray()
        map.values.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("cardId", p.cardId)
                    put("state", p.state.name)
                    put("easeFactor", p.easeFactor.toDouble())
                    put("intervalMinutes", p.intervalMinutes)
                    put("repetitions", p.repetitions)
                    put("lapses", p.lapses)
                    put("totalReviews", p.totalReviews)
                    put("correctReviews", p.correctReviews)
                    put("nextReviewAtMillis", p.nextReviewAtMillis)
                    put("lastReviewedAtMillis", p.lastReviewedAtMillis)
                }
            )
        }
        prefs.edit().putString(KEY_SRS_PROGRESS, arr.toString()).apply()
    }

    private fun loadCustomDecks(): List<FlashcardDeck> {
        val raw = prefs.getString(KEY_CUSTOM_DECKS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val category = runCatching { DeckCategory.valueOf(o.optString("category", "CUSTOM")) }
                        .getOrDefault(DeckCategory.CUSTOM)
                    val accent = runCatching { DeckAccent.valueOf(o.optString("accent", "TORII")) }
                        .getOrDefault(DeckAccent.TORII)
                    add(
                        FlashcardDeck(
                            id = o.getString("id"),
                            title = o.getString("title"),
                            subtitle = o.optString("subtitle", ""),
                            category = category,
                            levelBadge = o.optString("levelBadge", "Custom"),
                            accent = accent,
                            isCustom = true
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistCustomDecks(decks: List<FlashcardDeck>) {
        val arr = JSONArray()
        decks.forEach { d ->
            arr.put(
                JSONObject().apply {
                    put("id", d.id)
                    put("title", d.title)
                    put("subtitle", d.subtitle)
                    put("category", d.category.name)
                    put("levelBadge", d.levelBadge)
                    put("accent", d.accent.name)
                }
            )
        }
        prefs.edit().putString(KEY_CUSTOM_DECKS, arr.toString()).apply()
    }

    private fun loadCustomCards(): List<FlashcardItem> {
        val raw = prefs.getString(KEY_CUSTOM_CARDS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val category = runCatching { DeckCategory.valueOf(o.optString("category", "KOTOBA")) }
                        .getOrDefault(DeckCategory.KOTOBA)
                    add(
                        FlashcardItem(
                            id = o.getString("id"),
                            deckId = o.getString("deckId"),
                            category = category,
                            front = o.getString("front"),
                            reading = o.optString("reading", ""),
                            romaji = o.optString("romaji", ""),
                            meaningId = o.getString("meaningId"),
                            onyomi = o.optString("onyomi", ""),
                            kunyomi = o.optString("kunyomi", ""),
                            strokes = o.optInt("strokes", 0),
                            exampleJp = o.optString("exampleJp", ""),
                            exampleReading = o.optString("exampleReading", ""),
                            exampleId = o.optString("exampleId", ""),
                            noteId = o.optString("noteId", ""),
                            tag = o.optString("tag", "Custom"),
                            isCustom = true
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistCustomCards(cards: List<FlashcardItem>) {
        val arr = JSONArray()
        cards.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("deckId", c.deckId)
                    put("category", c.category.name)
                    put("front", c.front)
                    put("reading", c.reading)
                    put("romaji", c.romaji)
                    put("meaningId", c.meaningId)
                    put("onyomi", c.onyomi)
                    put("kunyomi", c.kunyomi)
                    put("strokes", c.strokes)
                    put("exampleJp", c.exampleJp)
                    put("exampleReading", c.exampleReading)
                    put("exampleId", c.exampleId)
                    put("noteId", c.noteId)
                    put("tag", c.tag)
                }
            )
        }
        prefs.edit().putString(KEY_CUSTOM_CARDS, arr.toString()).apply()
    }

    private fun loadDailyReviewHistory(): Map<String, Int> {
        val raw = prefs.getString(KEY_DAILY_REVIEWS, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val map = LinkedHashMap<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.optInt(k, 0)
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun persistDailyHistory(map: Map<String, Int>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString(KEY_DAILY_REVIEWS, obj.toString()).apply()
    }

    private fun loadCardFlags(): Map<String, Int> {
        val raw = prefs.getString(KEY_CARD_FLAGS, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val map = LinkedHashMap<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optInt(k, 0)
                if (v in 1..4) map[k] = v
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun persistCardFlags(map: Map<String, Int>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> if (v in 1..4) obj.put(k, v) }
        prefs.edit().putString(KEY_CARD_FLAGS, obj.toString()).apply()
    }

    private fun loadBuriedTodayIds(): Set<String> {
        val savedDate = prefs.getString(KEY_BURIED_DATE, null)
        if (savedDate != todayKey()) return emptySet()
        val raw = prefs.getString(KEY_BURIED_IDS, null) ?: return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            buildSet(arr.length()) {
                for (i in 0 until arr.length()) add(arr.getString(i))
            }
        }.getOrDefault(emptySet())
    }

    private fun persistBuriedTodayIds(dateKey: String, ids: Set<String>) {
        val arr = JSONArray()
        ids.forEach { arr.put(it) }
        prefs.edit()
            .putString(KEY_BURIED_DATE, dateKey)
            .putString(KEY_BURIED_IDS, arr.toString())
            .apply()
    }
}
