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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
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
import com.example.ui.components.LiquidGlassBarContentClearance
import com.example.ui.components.lightweightLiquidGlass
import com.example.ui.components.liquidGlassRim
import com.example.ui.theme.FujiIndigo
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.SakuraCoral
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.ToriiOrange
import com.example.ui.theme.computeResponsiveMetrics
import com.example.ui.viewmodel.AnkiDashboardData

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
    scrollToTopTrigger: Int,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) listState.animateScrollToItem(0)
    }

    var query by remember { mutableStateOf("") }
    var selectedDeckId by remember { mutableStateOf<String?>(null) }
    var srsFilter by remember { mutableStateOf(BrowserSrsFilter.ALL) }
    var inspectedCard by remember { mutableStateOf<FlashcardItem?>(null) }
    var editingCard by remember { mutableStateOf<FlashcardItem?>(null) }
    var showAddCardSheet by remember { mutableStateOf(false) }

    val deckTitleMap = remember(data.decks) {
        data.decks.associate { it.id to it.title }
    }

    val filteredCards = remember(data.allCards, data.srsProgress, query, selectedDeckId, srsFilter) {
        val q = query.trim().lowercase()
        data.allCards.filter { card ->
            val deckOk = selectedDeckId == null || card.deckId == selectedDeckId
            if (!deckOk) return@filter false

            val progress = data.srsProgress[card.id]
            val state = progress?.state ?: CardSrsState.NEW
            val srsOk = when (srsFilter) {
                BrowserSrsFilter.ALL -> true
                BrowserSrsFilter.NEW -> state == CardSrsState.NEW
                BrowserSrsFilter.LEARNING -> state == CardSrsState.LEARNING
                BrowserSrsFilter.REVIEW -> state == CardSrsState.REVIEW
                BrowserSrsFilter.MASTERED -> state == CardSrsState.MASTERED
                BrowserSrsFilter.CUSTOM -> card.isCustom
            }
            if (!srsOk) return@filter false

            if (q.isEmpty()) true
            else {
                card.front.lowercase().contains(q) ||
                    card.reading.lowercase().contains(q) ||
                    card.romaji.lowercase().contains(q) ||
                    card.meaningId.lowercase().contains(q) ||
                    card.onyomi.lowercase().contains(q) ||
                    card.kunyomi.lowercase().contains(q) ||
                    card.tag.lowercase().contains(q)
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = computeResponsiveMetrics(maxWidth, maxHeight)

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
                        text = "Jelajah Kartu",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Menampilkan ${filteredCards.size} dari ${data.allCards.size} kartu",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MatchaGreen,
                    modifier = Modifier
                        .height(44.dp)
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

            // Instant Search Input with lightweight Liquid Glass pill surface
            val searchShape = remember { RoundedCornerShape(18.dp) }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Cari kanji, hiragana, romaji, atau arti...") },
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

            // Deck filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = metrics.horizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedDeckId == null,
                    onClick = { selectedDeckId = null },
                    label = { Text("Semua Deck") }
                )
                data.decks.forEach { deck ->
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
                        bottom = LiquidGlassBarContentClearance + navBarBottom + 20.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredCards, key = { it.id }) { card ->
                        val progress = data.srsProgress[card.id]
                        BrowserCardRow(
                            card = card,
                            deckTitle = deckTitleMap[card.deckId].orEmpty(),
                            progress = progress,
                            onClick = { inspectedCard = card }
                        )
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
    onResetSrs: () -> Unit,
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = deckTitle,
            style = MaterialTheme.typography.labelMedium,
            color = ToriiOrange
        )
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
