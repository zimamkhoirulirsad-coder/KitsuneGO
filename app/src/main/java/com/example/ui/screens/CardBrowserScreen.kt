package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.anki.AnkiSrsEngine
import com.example.data.anki.CardSrsProgress
import com.example.data.anki.CardSrsState
import com.example.data.anki.DeckCategory
import com.example.data.anki.FlashcardItem
import com.example.data.audio.rememberJapaneseTtsPlayer
import com.example.data.yomitan.YomitanDictionaryInfo
import com.example.data.yomitan.YomitanDictionaryRepository
import com.example.data.yomitan.YomitanEntryKind
import com.example.data.yomitan.YomitanImportUiState
import com.example.ui.components.LocalBottomBarClearance
import com.example.ui.components.YomitanDictionarySheet
import com.example.ui.components.lightweightLiquidGlass
import com.example.ui.components.liquidGlassRim
import com.example.ui.theme.FujiIndigo
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.SakuraCoral
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.ToriiOrange
import com.example.ui.theme.computeResponsiveMetrics
import com.example.ui.viewmodel.AnkiDashboardData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private enum class BrowserSrsFilter(val label: String) {
    ALL("Semua"),
    NEW("Baru"),
    LEARNING("Belajar"),
    REVIEW("Ulasan"),
    MASTERED("Matang"),
    CUSTOM("Buatan Saya")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardBrowserScreen(
    data: AnkiDashboardData,
    onSaveCard: (
        existingId: String?,
        deckId: String,
        category: DeckCategory,
        front: String,
        reading: String,
        romaji: String,
        meaningId: String,
        onyomi: String,
        kunyomi: String,
        exampleJp: String,
        exampleId: String,
        noteId: String
    ) -> Unit,
    onDeleteCustomCard: (cardId: String) -> Unit,
    onResetCardSrs: (cardId: String) -> Unit,
    onAskAiSensei: (FlashcardItem) -> Unit = {},
    yomitanRepository: YomitanDictionaryRepository? = null,
    yomitanDictionaries: List<YomitanDictionaryInfo> = emptyList(),
    yomitanImportState: YomitanImportUiState = YomitanImportUiState.Idle,
    scrollToTopTrigger: Int,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = LocalBottomBarClearance.current
    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) listState.animateScrollToItem(0)
    }

    var query by remember { mutableStateOf("") }
    var selectedBrowserMode by remember { mutableStateOf(0) } // 0 = Kartu Deck, 1 = Kamus Yomitan
    var selectedDeckId by remember { mutableStateOf<String?>(null) }
    var srsFilter by remember { mutableStateOf(BrowserSrsFilter.ALL) }
    var inspectedCard by remember { mutableStateOf<FlashcardItem?>(null) }
    var editingCard by remember { mutableStateOf<FlashcardItem?>(null) }
    var showAddCardSheet by remember { mutableStateOf(false) }
    var showYomitanSheet by remember { mutableStateOf(false) }

    val deckTitleMap = remember(data.decks) {
        data.decks.associate { it.id to it.title }
    }

    // Off-main-thread debounced filtering for buttery-smooth typing across 1,198+ cards
    var filteredCards by remember { mutableStateOf(data.allCards) }
    LaunchedEffect(data.allCards, data.srsProgress, query, selectedDeckId, srsFilter) {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            delay(70L)
        }
        val basePool = if (selectedDeckId != null) {
            data.cardsByDeck[selectedDeckId].orEmpty()
        } else {
            data.allCards
        }
        filteredCards = withContext(Dispatchers.Default) {
            if (trimmed.isEmpty() && srsFilter == BrowserSrsFilter.ALL) {
                basePool
            } else {
                basePool.filter { card ->
                    val state = data.srsProgress[card.id]?.state ?: CardSrsState.NEW
                    val srsOk = when (srsFilter) {
                        BrowserSrsFilter.ALL -> true
                        BrowserSrsFilter.NEW -> state == CardSrsState.NEW
                        BrowserSrsFilter.LEARNING -> state == CardSrsState.LEARNING
                        BrowserSrsFilter.REVIEW -> state == CardSrsState.REVIEW
                        BrowserSrsFilter.MASTERED -> state == CardSrsState.MASTERED
                        BrowserSrsFilter.CUSTOM -> card.isCustom
                    }
                    if (!srsOk) return@filter false
                    if (trimmed.isEmpty()) true else card.matchesQuery(trimmed)
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val screenWidth = maxWidth
        val metrics = computeResponsiveMetrics(screenWidth, maxHeight)
        val useTwoColumns = screenWidth >= 680.dp
        val chunkedRows = remember(filteredCards, useTwoColumns) {
            if (useTwoColumns) filteredCards.chunked(2) else emptyList()
        }

        Column(
            modifier = Modifier
                .widthIn(max = metrics.contentMaxWidth)
                .fillMaxSize()
        ) {
            // Header + Add Card CTA
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = metrics.horizontalPadding, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (selectedBrowserMode == 0) "Jelajah Kartu" else "Kamus Yomitan",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (selectedBrowserMode == 0) {
                            "Menampilkan ${filteredCards.size} dari ${data.allCards.size} kartu"
                        } else {
                            if (yomitanDictionaries.isEmpty()) {
                                "Upload kamus .zip Yomitan untuk pencarian offline"
                            } else {
                                "${yomitanDictionaries.size} kamus terpasang"
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (yomitanRepository != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = FujiIndigo.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, FujiIndigo.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showYomitanSheet = true }
                                .testTag("browser_yomitan_manage_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Filled.MenuBook,
                                    contentDescription = "Kelola kamus Yomitan",
                                    tint = FujiIndigo,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (yomitanDictionaries.isEmpty()) "Upload" else "${yomitanDictionaries.size}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = FujiIndigo
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MatchaGreen,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .liquidGlassRim(RoundedCornerShape(14.dp))
                            .clickable { showAddCardSheet = true }
                            .testTag("browser_add_card_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Tambah kartu", tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Kartu",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Instant Search Input with lightweight Liquid Glass pill surface
            val searchShape = remember { RoundedCornerShape(18.dp) }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        if (selectedBrowserMode == 0) "Cari kanji, hiragana, romaji, atau arti..."
                        else "Cari kata, kanji, bacaan, atau arti di kamus..."
                    )
                },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Hapus pencarian")
                        }
                    }
                },
                singleLine = true,
                shape = searchShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedBorderColor = ToriiOrange.copy(alpha = 0.65f),
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = metrics.horizontalPadding)
                    .lightweightLiquidGlass(
                        shape = searchShape,
                        fallbackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                    )
                    .testTag("browser_search_input")
            )

            Spacer(Modifier.height(8.dp))

            // Mode Switcher: Kartu Deck vs Kamus Yomitan
            if (yomitanRepository != null) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = metrics.horizontalPadding)
                ) {
                    SegmentedButton(
                        selected = selectedBrowserMode == 0,
                        onClick = { selectedBrowserMode = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        icon = { Icon(Icons.Filled.Style, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("browser_mode_cards")
                    ) {
                        Text("Kartu Deck", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    SegmentedButton(
                        selected = selectedBrowserMode == 1,
                        onClick = { selectedBrowserMode = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        icon = { Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("browser_mode_yomitan")
                    ) {
                        Text(
                            text = if (yomitanDictionaries.isEmpty()) "Kamus Yomitan" else "Kamus (${yomitanDictionaries.size})",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            if (selectedBrowserMode == 1 && yomitanRepository != null) {
                YomitanBrowserSection(
                    query = query,
                    dictionaries = yomitanDictionaries,
                    repository = yomitanRepository,
                    horizontalPadding = metrics.horizontalPadding,
                    bottomPadding = bottomClearance + navBarBottom + 16.dp,
                    useTwoColumns = useTwoColumns,
                    onOpenUploadManager = { showYomitanSheet = true },
                    onSaveEntryAsCard = { entry ->
                        val targetDeckId = data.decks.firstOrNull { it.isCustom }?.id
                            ?: data.decks.firstOrNull()?.id
                            ?: return@YomitanBrowserSection
                        onSaveCard(
                            null,
                            targetDeckId,
                            if (entry.kind == YomitanEntryKind.KANJI) DeckCategory.KANJI else DeckCategory.KOTOBA,
                            entry.expression,
                            if (entry.kind == YomitanEntryKind.KANJI) "" else entry.reading,
                            "",
                            entry.glossary.lineSequence().firstOrNull().orEmpty().take(240),
                            entry.onyomi,
                            entry.kunyomi,
                            "",
                            "",
                            "Sumber kamus: ${entry.dictTitle}"
                        )
                    },
                    onAskAiSensei = onAskAiSensei,
                    modifier = Modifier.weight(1f)
                )
            } else {
                // Lazy Deck filter chips (avoids eagerly composing all 25 chips on frame 1)
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = metrics.horizontalPadding),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                item(key = "deck_filter_all") {
                    FilterChip(
                        selected = selectedDeckId == null,
                        onClick = { selectedDeckId = null },
                        label = { Text("Semua Deck") }
                    )
                }
                items(data.decks, key = { it.id }) { deck ->
                    FilterChip(
                        selected = selectedDeckId == deck.id,
                        onClick = { selectedDeckId = if (selectedDeckId == deck.id) null else deck.id },
                        label = { Text(deck.title, maxLines = 1) }
                    )
                }
            }

            // SRS status filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = metrics.horizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BrowserSrsFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = srsFilter == filter,
                        onClick = { srsFilter = filter },
                        label = { Text(filter.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ToriiOrange.copy(alpha = 0.16f),
                            selectedLabelColor = ToriiOrange
                        )
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            if (filteredCards.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tidak ada kartu yang cocok dengan filter pencarian.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(
                        start = metrics.horizontalPadding,
                        end = metrics.horizontalPadding,
                        top = 4.dp,
                        bottom = bottomClearance + navBarBottom + 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (useTwoColumns) {
                        items(
                            items = chunkedRows,
                            key = { pair -> pair.joinToString("_") { it.id } },
                            contentType = { "browser_card_pair" }
                        ) { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { card ->
                                    Box(modifier = Modifier.weight(1f)) {
                                        BrowserCardRow(
                                            card = card,
                                            deckTitle = deckTitleMap[card.deckId].orEmpty(),
                                            progress = data.srsProgress[card.id],
                                            onClick = { inspectedCard = card }
                                        )
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    } else {
                        items(
                            items = filteredCards,
                            key = { it.id },
                            contentType = { "browser_card" }
                        ) { card ->
                            BrowserCardRow(
                                card = card,
                                deckTitle = deckTitleMap[card.deckId].orEmpty(),
                                progress = data.srsProgress[card.id],
                                onClick = { inspectedCard = card }
                            )
                        }
                    }
                }
            }
            }
        }
    }

    val cardToInspect = inspectedCard
    if (cardToInspect != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { inspectedCard = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            CardDetailSheet(
                card = cardToInspect,
                deckTitle = deckTitleMap[cardToInspect.deckId].orEmpty(),
                progress = data.srsProgress[cardToInspect.id],
                onAskAiSensei = {
                    val target = cardToInspect
                    inspectedCard = null
                    onAskAiSensei(target)
                },
                onResetSrs = {
                    onResetCardSrs(cardToInspect.id)
                    inspectedCard = null
                },
                onEdit = if (cardToInspect.isCustom) {
                    {
                        editingCard = cardToInspect
                        inspectedCard = null
                    }
                } else null,
                onDelete = if (cardToInspect.isCustom) {
                    {
                        onDeleteCustomCard(cardToInspect.id)
                        inspectedCard = null
                    }
                } else null
            )
        }
    }

    val cardToEdit = editingCard
    if (showAddCardSheet || cardToEdit != null) {
        val targetDeck = if (cardToEdit != null) {
            data.decks.firstOrNull { it.id == cardToEdit.deckId } ?: data.decks.first()
        } else {
            data.decks.firstOrNull { it.id == selectedDeckId }
                ?: data.decks.firstOrNull { it.isCustom }
                ?: data.decks.first()
        }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                showAddCardSheet = false
                editingCard = null
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            AddEditCardSheetContent(
                deckTitle = targetDeck.title,
                defaultCategory = if (targetDeck.category == DeckCategory.CUSTOM) DeckCategory.KOTOBA else targetDeck.category,
                existingCard = cardToEdit,
                onSave = { category, front, reading, romaji, meaningId, onyomi, kunyomi, exJp, exId, note ->
                    onSaveCard(
                        cardToEdit?.id,
                        targetDeck.id,
                        category,
                        front,
                        reading,
                        romaji,
                        meaningId,
                        onyomi,
                        kunyomi,
                        exJp,
                        exId,
                        note
                    )
                    showAddCardSheet = false
                    editingCard = null
                },
                onCancel = {
                    showAddCardSheet = false
                    editingCard = null
                }
            )
        }
    }

    if (showYomitanSheet && yomitanRepository != null) {
        YomitanDictionarySheet(
            dictionaries = yomitanDictionaries,
            importState = yomitanImportState,
            onPickZipUri = { uri -> yomitanRepository.importDictionaryZip(uri) },
            onDeleteDictionary = { id -> yomitanRepository.deleteDictionary(id) },
            onClearImportStatus = { yomitanRepository.clearImportStatus() },
            onDismiss = { showYomitanSheet = false }
        )
    }
}

@Composable
private fun BrowserCardRow(
    card: FlashcardItem,
    deckTitle: String,
    progress: CardSrsProgress?,
    onClick: () -> Unit
) {
    val state = progress?.state ?: CardSrsState.NEW
    val (statusLabel, statusColor) = when (state) {
        CardSrsState.NEW -> "Baru" to SoraBlue
        CardSrsState.LEARNING -> "Belajar" to ToriiOrange
        CardSrsState.REVIEW -> AnkiSrsEngine.formatInterval(progress?.intervalMinutes ?: 0L) to MatchaGreen
        CardSrsState.MASTERED -> "Matang • ${AnkiSrsEngine.formatInterval(progress?.intervalMinutes ?: 0L)}" to FujiIndigo
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = card.front,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (card.reading.isNotBlank() && card.reading != card.front) {
                        Text(
                            text = card.reading,
                            style = MaterialTheme.typography.bodySmall,
                            color = ToriiOrange,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = card.meaningId,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (deckTitle.isNotBlank()) {
                    Text(
                        text = deckTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = statusColor.copy(alpha = 0.14f)
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = statusColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun CardDetailSheet(
    card: FlashcardItem,
    deckTitle: String,
    progress: CardSrsProgress?,
    onAskAiSensei: () -> Unit,
    onResetSrs: () -> Unit,
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?
) {
    val tts = rememberJapaneseTtsPlayer()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = deckTitle,
                style = MaterialTheme.typography.labelMedium,
                color = ToriiOrange,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SoraBlue.copy(alpha = 0.14f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            val spoken = if (card.reading.isNotBlank() && card.front.length == 1) card.reading else card.front
                            tts.speak(spoken)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.VolumeUp, contentDescription = "Putar suara", tint = SoraBlue, modifier = Modifier.size(16.dp))
                        Text("Dengar", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SoraBlue)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = FujiIndigo.copy(alpha = 0.15f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onAskAiSensei)
                        .testTag("browser_card_ai_sensei_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = "Tanya AI Sensei", tint = FujiIndigo, modifier = Modifier.size(16.dp))
                        Text("AI Sensei", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = FujiIndigo)
                    }
                }
            }
        }
        Text(
            text = card.front,
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onSurface
        )
        if (card.reading.isNotBlank() || card.romaji.isNotBlank()) {
            Text(
                text = listOf(card.reading, card.romaji).filter { it.isNotBlank() && it != card.front }.joinToString(" • "),
                style = MaterialTheme.typography.titleMedium,
                color = ToriiOrange
            )
        }
        Text(
            text = card.meaningId,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )

        if (card.onyomi.isNotBlank() || card.kunyomi.isNotBlank()) {
            Text(
                text = "Onyomi: ${card.onyomi.ifBlank { "-" }}  •  Kunyomi: ${card.kunyomi.ifBlank { "-" }}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (card.exampleJp.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(card.exampleJp, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    if (card.exampleId.isNotBlank()) {
                        Text(card.exampleId, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        if (card.noteId.isNotBlank()) {
            Text(
                text = "Catatan: ${card.noteId}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

        // SM-2 Stats summary
        val reviews = progress?.totalReviews ?: 0
        val accuracy = if (reviews > 0) ((progress!!.correctReviews * 100) / reviews) else 0
        val intervalLabel = AnkiSrsEngine.formatInterval(progress?.intervalMinutes ?: 0L)
        val easeLabel = String.format("%.2f", progress?.easeFactor ?: 2.5f)
        Text(
            text = "SRS: $intervalLabel • Diulas $reviews× • Akurasi $accuracy% • Ease $easeLabel",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (progress != null) {
                OutlinedButton(onClick = onResetSrs, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset SRS")
                }
            }
            if (onEdit != null) {
                OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit")
                }
            }
            if (onDelete != null) {
                OutlinedButton(onClick = onDelete, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = SakuraCoral, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Hapus", color = SakuraCoral)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
