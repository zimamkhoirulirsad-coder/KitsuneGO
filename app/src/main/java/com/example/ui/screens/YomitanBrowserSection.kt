package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.anki.DeckCategory
import com.example.data.anki.FlashcardItem
import com.example.data.audio.rememberJapaneseTtsPlayer
import com.example.data.yomitan.YomitanDictionaryEntry
import com.example.data.yomitan.YomitanDictionaryInfo
import com.example.data.yomitan.YomitanDictionaryRepository
import com.example.data.yomitan.YomitanEntryKind
import com.example.ui.components.Tactile3DButton
import com.example.ui.theme.FujiIndigo
import com.example.ui.theme.FujiIndigoDark
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.MatchaGreenDark
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.ToriiOrange
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YomitanBrowserSection(
    query: String,
    dictionaries: List<YomitanDictionaryInfo>,
    repository: YomitanDictionaryRepository,
    horizontalPadding: Dp,
    bottomPadding: Dp,
    useTwoColumns: Boolean,
    onOpenUploadManager: () -> Unit,
    onSaveEntryAsCard: (YomitanDictionaryEntry) -> Unit,
    onAskAiSensei: (FlashcardItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedDictId by remember(dictionaries) {
        mutableStateOf<String?>(null)
    }
    var results by remember { mutableStateOf<List<YomitanDictionaryEntry>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var inspectedEntry by remember { mutableStateOf<YomitanDictionaryEntry?>(null) }

    LaunchedEffect(dictionaries, query, selectedDictId) {
        if (dictionaries.isEmpty()) {
            results = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        isSearching = true
        if (query.trim().isNotEmpty()) {
            delay(80L)
        }
        results = repository.searchEntries(
            query = query,
            dictIdFilter = selectedDictId,
            limit = 80
        )
        isSearching = false
    }

    if (dictionaries.isEmpty()) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = FujiIndigo.copy(alpha = 0.12f),
                modifier = Modifier.size(80.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.MenuBook,
                        contentDescription = null,
                        tint = FujiIndigo,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Belum Ada Kamus Yomitan",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Upload file kamus .zip berformat Yomitan (seperti JMdict, Jitendex, atau kamus Jepang–Indonesia) untuk mencari arti kata secara offline dan langsung menjadikannya flashcard.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 420.dp)
            )
            Spacer(Modifier.height(20.dp))
            Tactile3DButton(
                text = "Upload Kamus Yomitan (.zip)",
                onClick = onOpenUploadManager,
                leadingIcon = Icons.Filled.UploadFile,
                containerColor = FujiIndigo,
                shadowColor = FujiIndigoDark,
                modifier = Modifier.widthIn(max = 320.dp),
                testTag = "yomitan_empty_upload_button"
            )
            Spacer(Modifier.height(bottomPadding / 2))
        }
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Dictionary Filter Chips
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item(key = "yomitan_filter_all") {
                FilterChip(
                    selected = selectedDictId == null,
                    onClick = { selectedDictId = null },
                    label = { Text("Semua Kamus (${dictionaries.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = FujiIndigo.copy(alpha = 0.16f),
                        selectedLabelColor = FujiIndigo
                    )
                )
            }
            items(dictionaries, key = { it.id }) { dict ->
                FilterChip(
                    selected = selectedDictId == dict.id,
                    onClick = { selectedDictId = if (selectedDictId == dict.id) null else dict.id },
                    label = { Text(dict.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = FujiIndigo.copy(alpha = 0.16f),
                        selectedLabelColor = FujiIndigo
                    )
                )
            }
        }

        if (isSearching && results.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = FujiIndigo, modifier = Modifier.size(32.dp))
            }
        } else if (results.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (query.isBlank()) {
                        "Ketik kata kanji, hiragana, atau arti untuk mencari di kamus Yomitan."
                    } else {
                        "Tidak ditemukan entri untuk \"$query\" di kamus Yomitan."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            val chunked = remember(results, useTwoColumns) {
                if (useTwoColumns) results.chunked(2) else emptyList()
            }
            LazyColumn(
                contentPadding = PaddingValues(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    top = 6.dp,
                    bottom = bottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (useTwoColumns) {
                    items(
                        items = chunked,
                        key = { pair -> pair.joinToString("_") { it.id.toString() } }
                    ) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { entry ->
                                Box(modifier = Modifier.weight(1f)) {
                                    YomitanEntryRow(
                                        entry = entry,
                                        onClick = { inspectedEntry = entry }
                                    )
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                } else {
                    items(items = results, key = { it.id }) { entry ->
                        YomitanEntryRow(
                            entry = entry,
                            onClick = { inspectedEntry = entry }
                        )
                    }
                }
            }
        }
    }

    val entryToInspect = inspectedEntry
    if (entryToInspect != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { inspectedEntry = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            YomitanEntryDetailSheet(
                entry = entryToInspect,
                onSaveAsCard = {
                    onSaveEntryAsCard(entryToInspect)
                    inspectedEntry = null
                },
                onAskAiSensei = {
                    val tempCard = entryToInspect.toTempFlashcard()
                    inspectedEntry = null
                    onAskAiSensei(tempCard)
                }
            )
        }
    }
}

@Composable
private fun YomitanEntryRow(
    entry: YomitanDictionaryEntry,
    onClick: () -> Unit
) {
    val badgeColor = when (entry.kind) {
        YomitanEntryKind.TERM -> FujiIndigo
        YomitanEntryKind.KANJI -> ToriiOrange
        YomitanEntryKind.META -> SoraBlue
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
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = entry.expression,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (entry.reading.isNotBlank() && entry.reading != entry.expression) {
                        Text(
                            text = entry.reading,
                            style = MaterialTheme.typography.bodySmall,
                            color = ToriiOrange,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = entry.glossary.replace("\n", " • "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.dictTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = badgeColor.copy(alpha = 0.14f)
            ) {
                Text(
                    text = entry.kind.labelId,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun YomitanEntryDetailSheet(
    entry: YomitanDictionaryEntry,
    onSaveAsCard: () -> Unit,
    onAskAiSensei: () -> Unit
) {
    val tts = rememberJapaneseTtsPlayer()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${entry.dictTitle} • ${entry.kind.labelId}",
                style = MaterialTheme.typography.labelMedium,
                color = FujiIndigo,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SoraBlue.copy(alpha = 0.14f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            val spoken = if (entry.kind == YomitanEntryKind.TERM && entry.reading.isNotBlank()) {
                                entry.reading
                            } else {
                                entry.expression
                            }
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
            text = entry.expression,
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onSurface
        )
        if (entry.reading.isNotBlank() && entry.reading != entry.expression) {
            Text(
                text = entry.reading,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = ToriiOrange
            )
        }
        if (entry.onyomi.isNotBlank() || entry.kunyomi.isNotBlank()) {
            Text(
                text = "Onyomi: ${entry.onyomi.ifBlank { "-" }}  •  Kunyomi: ${entry.kunyomi.ifBlank { "-" }}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = entry.glossary,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(14.dp)
            )
        }

        if (entry.tags.isNotBlank()) {
            Text(
                text = "Tag: ${entry.tags}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (entry.kind != YomitanEntryKind.META) {
            Tactile3DButton(
                text = "Jadikan Flashcard",
                onClick = onSaveAsCard,
                leadingIcon = Icons.Filled.Add,
                containerColor = MatchaGreen,
                shadowColor = MatchaGreenDark,
                modifier = Modifier.fillMaxWidth(),
                testTag = "yomitan_entry_save_card_button"
            )
        }

        Spacer(Modifier.height(22.dp))
    }
}

private fun YomitanDictionaryEntry.toTempFlashcard(): FlashcardItem = FlashcardItem(
    id = "yomitan_lookup_${id}",
    deckId = "yomitan_lookup",
    category = if (kind == YomitanEntryKind.KANJI) DeckCategory.KANJI else DeckCategory.KOTOBA,
    front = expression,
    reading = if (kind == YomitanEntryKind.KANJI) "" else reading,
    meaningId = glossary.lineSequence().firstOrNull().orEmpty().take(240),
    onyomi = onyomi,
    kunyomi = kunyomi,
    tag = dictTitle
)
