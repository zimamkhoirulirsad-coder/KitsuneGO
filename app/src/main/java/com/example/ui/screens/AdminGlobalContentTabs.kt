package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.anki.DeckAccent
import com.example.data.anki.DeckCategory
import com.example.data.firebase.CloudAnnouncement
import com.example.data.firebase.CloudGlobalCard
import com.example.data.firebase.CloudGlobalDeck
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.TactileCard
import com.example.ui.theme.FujiIndigo
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.MatchaGreenDark
import com.example.ui.theme.SakuraCoral
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.ToriiOrange
import com.example.ui.theme.ToriiOrangeDark

@Composable
fun AdminAnnouncementsTab(
    announcements: List<CloudAnnouncement>,
    horizontalPadding: Dp,
    onPublish: (title: String, message: String, accent: DeckAccent) -> Unit,
    onToggleActive: (CloudAnnouncement) -> Unit,
    onDelete: (announcementId: String) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "ann_header") {
            TactileCard(borderColor = ToriiOrange.copy(alpha = 0.5f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Campaign, contentDescription = null, tint = ToriiOrange, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pengumuman Global Lobi",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Text(
                            text = "Banner aktif langsung tampil real-time di halaman Lobi semua pengguna KitsuneGo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Tactile3DButton(
                    text = "Buat Pengumuman Baru",
                    onClick = { showCreateDialog = true },
                    leadingIcon = Icons.Filled.Add,
                    containerColor = ToriiOrange,
                    shadowColor = ToriiOrangeDark,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "admin_create_announcement_button"
                )
            }
        }

        if (announcements.isEmpty()) {
            item(key = "ann_empty") {
                TactileCard {
                    Text(
                        text = "Belum ada pengumuman. Klik tombol di atas untuk menyiarkan info ujian, event, atau materi baru.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(
                items = announcements,
                key = { it.announcementId.ifBlank { it.id } }
            ) { ann ->
                val accentColor = ann.accentEnum().primaryColor()
                val annId = ann.announcementId.ifBlank { ann.id }
                TactileCard(borderColor = if (ann.active) accentColor.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (ann.active) MatchaGreen.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = if (ann.active) "AKTIF" else "NONAKTIF",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (ann.active) MatchaGreenDark else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = ann.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = ann.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Switch(
                            checked = ann.active,
                            onCheckedChange = { onToggleActive(ann) }
                        )
                        IconButton(onClick = { onDelete(annId) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Hapus pengumuman", tint = SakuraCoral)
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateAnnouncementDialog(
            onDismiss = { showCreateDialog = false },
            onPublish = { title, msg, accent ->
                onPublish(title, msg, accent)
                showCreateDialog = false
            }
        )
    }
}

@Composable
fun AdminGlobalDecksTab(
    globalDecks: List<CloudGlobalDeck>,
    globalCards: List<CloudGlobalCard>,
    horizontalPadding: Dp,
    onCreateDeck: (title: String, subtitle: String, category: DeckCategory, levelBadge: String, accent: DeckAccent) -> Unit,
    onDeleteDeck: (deckId: String) -> Unit,
    onAddCard: (
        deckId: String,
        category: DeckCategory,
        front: String,
        reading: String,
        romaji: String,
        meaningId: String,
        exampleJp: String,
        exampleId: String,
        noteId: String
    ) -> Unit,
    onDeleteCard: (cardId: String) -> Unit
) {
    var showCreateDeckDialog by remember { mutableStateOf(false) }
    var addCardTargetDeck by remember { mutableStateOf<CloudGlobalDeck?>(null) }
    var expandedDeckId by remember { mutableStateOf<String?>(null) }

    val cardsByDeck = remember(globalCards) { globalCards.groupBy { it.deckId } }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "gd_header") {
            TactileCard(borderColor = MatchaGreen.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.LibraryBooks, contentDescription = null, tint = MatchaGreen, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Deck Resmi Global (${globalDecks.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Text(
                            text = "Terbitkan deck & kartu baru ke seluruh pengguna tanpa perlu update APK.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Tactile3DButton(
                    text = "Buat Deck Global Baru",
                    onClick = { showCreateDeckDialog = true },
                    leadingIcon = Icons.Filled.Add,
                    containerColor = MatchaGreen,
                    shadowColor = MatchaGreenDark,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "admin_create_global_deck_button"
                )
            }
        }

        if (globalDecks.isEmpty()) {
            item(key = "gd_empty") {
                TactileCard {
                    Text(
                        text = "Belum ada Deck Resmi Global. Buat deck pertamamu dan tambahkan kartu untuk langsung muncul di semua pengguna!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(
                items = globalDecks,
                key = { it.deckId.ifBlank { it.id } }
            ) { deck ->
                val deckId = deck.deckId.ifBlank { deck.id }
                val deckCards = cardsByDeck[deckId].orEmpty()
                val accentColor = (DeckAccent.entries.firstOrNull { it.name == deck.accent } ?: DeckAccent.MATCHA).primaryColor()
                val isExpanded = expandedDeckId == deckId

                TactileCard(borderColor = accentColor.copy(alpha = 0.55f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = accentColor.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = deck.levelBadge.ifBlank { "Resmi" },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = accentColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "${deckCards.size} kartu",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = deck.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            if (deck.subtitle.isNotBlank()) {
                                Text(
                                    text = deck.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteDeck(deckId) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Hapus Deck Global", tint = SakuraCoral)
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { addCardTargetDeck = deck },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Tambah Kartu")
                        }
                        OutlinedButton(
                            onClick = { expandedDeckId = if (isExpanded) null else deckId },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isExpanded) "Tutup Kartu" else "Lihat (${deckCards.size})")
                        }
                    }

                    if (isExpanded) {
                        Spacer(Modifier.height(8.dp))
                        if (deckCards.isEmpty()) {
                            Text(
                                text = "Belum ada kartu di deck ini.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                deckCards.forEach { card ->
                                    val cId = card.cardId.ifBlank { card.id }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${card.front} ${if (card.reading.isNotBlank()) "(${card.reading})" else ""}",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                                )
                                                Text(
                                                    text = card.meaningId,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDeleteCard(cId) },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Hapus kartu", tint = SakuraCoral, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDeckDialog) {
        CreateGlobalDeckDialog(
            onDismiss = { showCreateDeckDialog = false },
            onCreate = { title, subtitle, category, badge, accent ->
                onCreateDeck(title, subtitle, category, badge, accent)
                showCreateDeckDialog = false
            }
        )
    }

    val cardTarget = addCardTargetDeck
    if (cardTarget != null) {
        AddGlobalCardDialog(
            deckTitle = cardTarget.title,
            defaultCategory = DeckCategory.entries.firstOrNull { it.name == cardTarget.category } ?: DeckCategory.KOTOBA,
            onDismiss = { addCardTargetDeck = null },
            onSave = { cat, front, reading, romaji, meaning, exJp, exId, note ->
                onAddCard(
                    cardTarget.deckId.ifBlank { cardTarget.id },
                    cat,
                    front,
                    reading,
                    romaji,
                    meaning,
                    exJp,
                    exId,
                    note
                )
                addCardTargetDeck = null
            }
        )
    }
}

@Composable
private fun CreateAnnouncementDialog(
    onDismiss: () -> Unit,
    onPublish: (title: String, message: String, accent: DeckAccent) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var accent by remember { mutableStateOf(DeckAccent.TORII) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Siarkan Pengumuman Global", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul Pengumuman") },
                    placeholder = { Text("Misal: Tryout JLPT N5 Dibuka!") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Pesan ke Pengguna") },
                    placeholder = { Text("Ayo uji kesiapanmu di tab Latihan sekarang.") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Warna Banner:", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        DeckAccent.TORII to "Oranye",
                        DeckAccent.SORA to "Biru",
                        DeckAccent.MATCHA to "Hijau",
                        DeckAccent.FUJI to "Ungu",
                        DeckAccent.KOBAN to "Emas"
                    ).forEach { (acc, label) ->
                        FilterChip(
                            selected = accent == acc,
                            onClick = { accent = acc },
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onPublish(title, message, accent) },
                enabled = title.isNotBlank() && message.isNotBlank()
            ) {
                Text("Publikasikan", fontWeight = FontWeight.Bold, color = ToriiOrange)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun CreateGlobalDeckDialog(
    onDismiss: () -> Unit,
    onCreate: (title: String, subtitle: String, category: DeckCategory, badge: String, accent: DeckAccent) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var badge by remember { mutableStateOf("Resmi") }
    var category by remember { mutableStateOf(DeckCategory.IRODORI) }
    var accent by remember { mutableStateOf(DeckAccent.MATCHA) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Buat Deck Resmi Global", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Nama Deck") },
                    placeholder = { Text("Kosakata Tokutei Ginou") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("Deskripsi Singkat") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = badge,
                    onValueChange = { badge = it },
                    label = { Text("Label Level (mis. Resmi N5 / A2)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Kategori:", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(DeckCategory.IRODORI, DeckCategory.KOTOBA, DeckCategory.KANJI, DeckCategory.BUNPOU, DeckCategory.KANA).forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.labelId) }
                        )
                    }
                }
                Text("Warna Aksen:", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(DeckAccent.MATCHA, DeckAccent.TORII, DeckAccent.SORA, DeckAccent.FUJI, DeckAccent.KOBAN).forEach { acc ->
                        FilterChip(
                            selected = accent == acc,
                            onClick = { accent = acc },
                            label = { Text(acc.name.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(title, subtitle, category, badge, accent) },
                enabled = title.isNotBlank()
            ) {
                Text("Terbitkan", fontWeight = FontWeight.Bold, color = MatchaGreenDark)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun AddGlobalCardDialog(
    deckTitle: String,
    defaultCategory: DeckCategory,
    onDismiss: () -> Unit,
    onSave: (
        category: DeckCategory,
        front: String,
        reading: String,
        romaji: String,
        meaningId: String,
        exampleJp: String,
        exampleId: String,
        noteId: String
    ) -> Unit
) {
    var front by remember { mutableStateOf("") }
    var reading by remember { mutableStateOf("") }
    var romaji by remember { mutableStateOf("") }
    var meaningId by remember { mutableStateOf("") }
    var exampleJp by remember { mutableStateOf("") }
    var exampleId by remember { mutableStateOf("") }
    var noteId by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Kartu ke $deckTitle", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = front,
                    onValueChange = { front = it },
                    label = { Text("Teks Jepang (Kanji/Kana) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reading,
                    onValueChange = { reading = it },
                    label = { Text("Furigana / Hiragana") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = romaji,
                    onValueChange = { romaji = it },
                    label = { Text("Romaji") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = meaningId,
                    onValueChange = { meaningId = it },
                    label = { Text("Arti Bahasa Indonesia *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = exampleJp,
                    onValueChange = { exampleJp = it },
                    label = { Text("Contoh Kalimat Jepang") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = exampleId,
                    onValueChange = { exampleId = it },
                    label = { Text("Terjemahan Contoh") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = noteId,
                    onValueChange = { noteId = it },
                    label = { Text("Catatan Sensei (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(defaultCategory, front, reading, romaji, meaningId, exampleJp, exampleId, noteId) },
                enabled = front.isNotBlank() && meaningId.isNotBlank()
            ) {
                Text("Simpan Kartu", fontWeight = FontWeight.Bold, color = FujiIndigo)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
