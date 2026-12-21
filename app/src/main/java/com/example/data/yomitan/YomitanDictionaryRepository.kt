package com.example.data.yomitan

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Coordinates background imports, deletions, and indexed queries for user-uploaded
 * Yomitan dictionaries stored locally in SQLite.
 */
class YomitanDictionaryRepository(context: Context) {

    private val dbHelper = YomitanDatabaseHelper(context.applicationContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _dictionaries = MutableStateFlow<List<YomitanDictionaryInfo>>(emptyList())
    val dictionaries: StateFlow<List<YomitanDictionaryInfo>> = _dictionaries.asStateFlow()

    private val _importState = MutableStateFlow<YomitanImportUiState>(YomitanImportUiState.Idle)
    val importState: StateFlow<YomitanImportUiState> = _importState.asStateFlow()

    init {
        refreshDictionaries()
    }

    fun refreshDictionaries() {
        scope.launch {
            val list = runCatching { dbHelper.listDictionaries() }.getOrDefault(emptyList())
            _dictionaries.value = list
        }
    }

    fun importDictionaryZip(uri: Uri) {
        if (_importState.value is YomitanImportUiState.Importing) return
        _importState.value = YomitanImportUiState.Importing(
            YomitanImportProgress(stageLabel = "Membuka arsip kamus .zip...")
        )
        scope.launch {
            val result = dbHelper.importFromUri(uri) { progress ->
                _importState.value = YomitanImportUiState.Importing(progress)
            }
            when (result) {
                is YomitanImportResult.Success -> {
                    _dictionaries.value = dbHelper.listDictionaries()
                    _importState.value = YomitanImportUiState.Success(result.info)
                }

                is YomitanImportResult.Error -> {
                    _importState.value = YomitanImportUiState.Error(result.message)
                }
            }
        }
    }

    fun deleteDictionary(dictId: String) {
        scope.launch {
            runCatching { dbHelper.deleteDictionary(dictId) }
            _dictionaries.value = runCatching { dbHelper.listDictionaries() }.getOrDefault(emptyList())
        }
    }

    fun clearImportStatus() {
        if (_importState.value !is YomitanImportUiState.Importing) {
            _importState.value = YomitanImportUiState.Idle
        }
    }

    suspend fun searchEntries(
        query: String,
        dictIdFilter: String? = null,
        limit: Int = 80
    ): List<YomitanDictionaryEntry> = withContext(Dispatchers.IO) {
        runCatching { dbHelper.search(query, dictIdFilter, limit) }.getOrDefault(emptyList())
    }
}
