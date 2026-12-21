package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.yomitan.YomitanDictionaryInfo
import com.example.data.yomitan.YomitanImportUiState
import com.example.ui.theme.FujiIndigo
import com.example.ui.theme.FujiIndigoDark
import com.example.ui.theme.MatchaGreen
import com.example.ui.theme.MatchaGreenDark
import com.example.ui.theme.SakuraCoral
import com.example.ui.theme.SoraBlue
import com.example.ui.theme.ToriiOrange
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YomitanDictionarySheet(
    dictionaries: List<YomitanDictionaryInfo>,
    importState: YomitanImportUiState,
    onPickZipUri: (android.net.Uri) -> Unit,
    onDeleteDictionary: (String) -> Unit,
    onClearImportStatus: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var dictPendingDelete by remember { mutableStateOf<YomitanDictionaryInfo?>(null) }

    val openZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onPickZipUri(uri)
        }
    }

    val isImporting = importState is YomitanImportUiState.Importing
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale("id", "ID")) }
    val totalEntriesAll = remember(dictionaries) { dictionaries.sumOf { it.totalEntries } }

    ModalBottomSheet(
        onDismissRequest = {
            if (!isImporting) {
                onClearImportStatus()
                onDismiss()
            }
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = FujiIndigo.copy(alpha = 0.14f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MenuBook,
                        contentDescription = null,
                        tint = FujiIndigo,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kamus Yomitan",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (dictionaries.isEmpty()) {
                            "Upload arsip kamus .zip (format Yomitan / Yomichan)"
                        } else {
                            "${dictionaries.size} kamus terpasang • ${numberFmt.format(totalEntriesAll)} entri"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Primary Upload CTA (zero-permission SAF document picker)
            Tactile3DButton(
                text = if (isImporting) "Sedang Mengimpor..." else "Upload File Kamus (.zip)",
                onClick = {
                    openZipLauncher.launch(
                        arrayOf(
                            "application/zip",
                            "application/x-zip-compressed",
                            "application/octet-stream"
                        )
                    )
                },
                enabled = !isImporting,
                leadingIcon = Icons.Filled.UploadFile,
                containerColor = FujiIndigo,
                shadowColor = FujiIndigoDark,
                modifier = Modifier.fillMaxWidth(),
                testTag = "yomitan_upload_zip_button"
            )

            // Live Import Status Banner
            when (importState) {
                is YomitanImportUiState.Importing -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SoraBlue.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, SoraBlue.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("yomitan_import_progress_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = importState.progress.stageLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = SoraBlue
                            )
                            LinearProgressIndicator(
                                color = SoraBlue,
                                trackColor = SoraBlue.copy(alpha = 0.18f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                            if (importState.progress.importedEntries > 0) {
                                Text(
                                    text = "${numberFmt.format(importState.progress.importedEntries)} entri diproses...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                is YomitanImportUiState.Success -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MatchaGreen.copy(alpha = 0.13f),
                        border = BorderStroke(1.dp, MatchaGreen.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("yomitan_import_success_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MatchaGreenDark,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Berhasil mengimpor ${importState.info.title}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MatchaGreenDark
                                )
                                Text(
                                    text = formatEntrySummary(importState.info, numberFmt),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                is YomitanImportUiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SakuraCoral.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, SakuraCoral.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("yomitan_import_error_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = SakuraCoral,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = importState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                YomitanImportUiState.Idle -> Unit
            }

            // Supported Format Guide
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.FolderZip,
                        contentDescription = null,
                        tint = ToriiOrange,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Format yang didukung",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "File .zip berisi index.json serta term_bank_*.json (termasuk structured-content seperti JMdict/Jitendex), kanji_bank_*.json, dan term_meta_bank_*.json (frekuensi & pitch). Disimpan offline di perangkat.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Installed Dictionaries List
            if (dictionaries.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                Text(
                    text = "Kamus Terpasang (${dictionaries.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                dictionaries.forEach { dict ->
                    InstalledDictionaryRow(
                        info = dict,
                        numberFmt = numberFmt,
                        deleteEnabled = !isImporting,
                        onDeleteClick = { dictPendingDelete = dict }
                    )
                }
            }

            Spacer(Modifier.height(22.dp))
        }
    }

    val pending = dictPendingDelete
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { dictPendingDelete = null },
            title = { Text("Hapus kamus?") },
            text = {
                Text(
                    "Kamus \"${pending.title}\" (${numberFmt.format(pending.totalEntries)} entri) akan dihapus dari perangkat ini. Flashcard yang sudah kamu simpan ke deck tidak akan terhapus."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteDictionary(pending.id)
                        dictPendingDelete = null
                    }
                ) {
                    Text("Hapus", color = SakuraCoral, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { dictPendingDelete = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun InstalledDictionaryRow(
    info: YomitanDictionaryInfo,
    numberFmt: NumberFormat,
    deleteEnabled: Boolean,
    onDeleteClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(FujiIndigo.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "v${info.format}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = FujiIndigo
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = info.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatEntrySummary(info, numberFmt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val metaLine = buildList {
                    if (info.revision.isNotBlank()) add("Rev ${info.revision}")
                    if (info.fileSizeBytes > 0L) add(formatByteSize(info.fileSizeBytes))
                    if (info.author.isNotBlank()) add(info.author)
                }.joinToString(" • ")
                if (metaLine.isNotBlank()) {
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onDeleteClick,
                enabled = deleteEnabled,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("yomitan_delete_${info.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Hapus kamus ${info.title}",
                    tint = SakuraCoral
                )
            }
        }
    }
}

private fun formatEntrySummary(info: YomitanDictionaryInfo, numberFmt: NumberFormat): String {
    val parts = buildList {
        if (info.termCount > 0) add("${numberFmt.format(info.termCount)} kosakata")
        if (info.kanjiCount > 0) add("${numberFmt.format(info.kanjiCount)} kanji")
        if (info.metaCount > 0) add("${numberFmt.format(info.metaCount)} info/frek")
    }
    return parts.ifEmpty { listOf("0 entri") }.joinToString(" • ")
}

private fun formatByteSize(bytes: Long): String {
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
        else -> String.format(Locale.US, "%.1f MB", bytes.toFloat() / (1024f * 1024f))
    }
}
