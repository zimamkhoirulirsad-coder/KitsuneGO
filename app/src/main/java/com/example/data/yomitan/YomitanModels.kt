package com.example.data.yomitan

import androidx.compose.runtime.Immutable

@Immutable
enum class YomitanEntryKind(val labelId: String) {
    TERM("Kosakata"),
    KANJI("Kanji"),
    META("Info")
}

@Immutable
data class YomitanIndexMetadata(
    val title: String,
    val revision: String = "",
    val format: Int = 3,
    val author: String = "",
    val description: String = "",
    val url: String = "",
    val attribution: String = ""
)

@Immutable
data class YomitanParsedEntry(
    val kind: YomitanEntryKind,
    val expression: String,
    val reading: String = "",
    val glossary: String = "",
    val tags: String = "",
    val onyomi: String = "",
    val kunyomi: String = "",
    val score: Int = 0
)

@Immutable
data class YomitanDictionaryInfo(
    val id: String,
    val title: String,
    val revision: String,
    val format: Int,
    val author: String,
    val description: String,
    val termCount: Int,
    val kanjiCount: Int,
    val metaCount: Int,
    val importedAtMillis: Long,
    val fileSizeBytes: Long
) {
    val totalEntries: Int get() = termCount + kanjiCount + metaCount
}

@Immutable
data class YomitanDictionaryEntry(
    val id: Long,
    val dictId: String,
    val dictTitle: String,
    val kind: YomitanEntryKind,
    val expression: String,
    val reading: String,
    val glossary: String,
    val tags: String,
    val onyomi: String,
    val kunyomi: String,
    val score: Int
)

@Immutable
data class YomitanImportProgress(
    val stageLabel: String,
    val processedFiles: Int = 0,
    val importedEntries: Int = 0
)

sealed interface YomitanImportResult {
    data class Success(val info: YomitanDictionaryInfo) : YomitanImportResult
    data class Error(val message: String) : YomitanImportResult
}

@Immutable
sealed interface YomitanImportUiState {
    data object Idle : YomitanImportUiState
    data class Importing(val progress: YomitanImportProgress) : YomitanImportUiState
    data class Success(val info: YomitanDictionaryInfo) : YomitanImportUiState
    data class Error(val message: String) : YomitanImportUiState
}
