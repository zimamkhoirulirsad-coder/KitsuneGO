package com.example.data.yomitan

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.net.Uri
import android.provider.OpenableColumns
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.UUID
import java.util.zip.ZipInputStream

private const val DB_NAME = "kitsunego_yomitan_dicts.db"
private const val DB_VERSION = 1
private const val MAX_SINGLE_JSON_BYTES = 48 * 1024 * 1024 // 48 MB uncompressed safety guard per JSON bank

/**
 * Local SQLite store for user-uploaded Yomitan dictionary `.zip` archives.
 * Uses compiled SQLite statements inside a single transaction for fast imports
 * and indexed exact/prefix/substring lookup with zero extra Gradle dependencies.
 */
class YomitanDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    private val appContext = context.applicationContext

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS dictionaries (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                revision TEXT NOT NULL DEFAULT '',
                format INTEGER NOT NULL DEFAULT 3,
                author TEXT NOT NULL DEFAULT '',
                description TEXT NOT NULL DEFAULT '',
                term_count INTEGER NOT NULL DEFAULT 0,
                kanji_count INTEGER NOT NULL DEFAULT 0,
                meta_count INTEGER NOT NULL DEFAULT 0,
                imported_at INTEGER NOT NULL,
                file_size_bytes INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS entries (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                dict_id TEXT NOT NULL,
                kind TEXT NOT NULL,
                expression TEXT NOT NULL,
                reading TEXT NOT NULL DEFAULT '',
                glossary TEXT NOT NULL,
                tags TEXT NOT NULL DEFAULT '',
                onyomi TEXT NOT NULL DEFAULT '',
                kunyomi TEXT NOT NULL DEFAULT '',
                score INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_entries_dict_id ON entries(dict_id)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_entries_expr ON entries(expression)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_entries_reading ON entries(reading)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS entries")
        db.execSQL("DROP TABLE IF EXISTS dictionaries")
        onCreate(db)
    }

    fun listDictionaries(): List<YomitanDictionaryInfo> {
        val db = readableDatabase
        val result = mutableListOf<YomitanDictionaryInfo>()
        db.rawQuery(
            """
            SELECT id, title, revision, format, author, description,
                   term_count, kanji_count, meta_count, imported_at, file_size_bytes
            FROM dictionaries
            ORDER BY imported_at DESC
            """.trimIndent(),
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(
                    YomitanDictionaryInfo(
                        id = cursor.getString(0),
                        title = cursor.getString(1),
                        revision = cursor.getString(2),
                        format = cursor.getInt(3),
                        author = cursor.getString(4),
                        description = cursor.getString(5),
                        termCount = cursor.getInt(6),
                        kanjiCount = cursor.getInt(7),
                        metaCount = cursor.getInt(8),
                        importedAtMillis = cursor.getLong(9),
                        fileSizeBytes = cursor.getLong(10)
                    )
                )
            }
        }
        return result
    }

    fun deleteDictionary(dictId: String) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("entries", "dict_id = ?", arrayOf(dictId))
            db.delete("dictionaries", "id = ?", arrayOf(dictId))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun search(
        query: String,
        dictIdFilter: String? = null,
        limit: Int = 80
    ): List<YomitanDictionaryEntry> {
        val trimmed = query.trim()
        val db = readableDatabase
        val args = mutableListOf<String>()
        val sql = if (trimmed.isEmpty()) {
            buildString {
                append(
                    """
                    SELECT e.id, e.dict_id, d.title, e.kind, e.expression, e.reading,
                           e.glossary, e.tags, e.onyomi, e.kunyomi, e.score
                    FROM entries e
                    INNER JOIN dictionaries d ON d.id = e.dict_id
                    """.trimIndent()
                )
                if (!dictIdFilter.isNullOrBlank()) {
                    append(" WHERE e.dict_id = ?")
                    args.add(dictIdFilter)
                }
                append(" ORDER BY e.score DESC, e.id ASC LIMIT ${limit.coerceIn(1, 200)}")
            }
        } else {
            val prefix = "$trimmed%"
            val contains = "%$trimmed%"
            buildString {
                append(
                    """
                    SELECT e.id, e.dict_id, d.title, e.kind, e.expression, e.reading,
                           e.glossary, e.tags, e.onyomi, e.kunyomi, e.score,
                           CASE
                               WHEN e.expression = ? OR e.reading = ? THEN 0
                               WHEN e.expression LIKE ? OR e.reading LIKE ? THEN 1
                               WHEN e.expression LIKE ? OR e.reading LIKE ? THEN 2
                               ELSE 3
                           END AS rank_order
                    FROM entries e
                    INNER JOIN dictionaries d ON d.id = e.dict_id
                    WHERE (e.expression LIKE ? OR e.reading LIKE ? OR e.glossary LIKE ?)
                    """.trimIndent()
                )
                args.add(trimmed)
                args.add(trimmed)
                args.add(prefix)
                args.add(prefix)
                args.add(contains)
                args.add(contains)
                args.add(contains)
                args.add(contains)
                args.add(contains)
                if (!dictIdFilter.isNullOrBlank()) {
                    append(" AND e.dict_id = ?")
                    args.add(dictIdFilter)
                }
                append(" ORDER BY rank_order ASC, e.score DESC, LENGTH(e.expression) ASC LIMIT ${limit.coerceIn(1, 200)}")
            }
        }

        val out = mutableListOf<YomitanDictionaryEntry>()
        db.rawQuery(sql, args.toTypedArray()).use { cursor ->
            while (cursor.moveToNext()) {
                val kind = runCatching { YomitanEntryKind.valueOf(cursor.getString(3)) }
                    .getOrDefault(YomitanEntryKind.TERM)
                out.add(
                    YomitanDictionaryEntry(
                        id = cursor.getLong(0),
                        dictId = cursor.getString(1),
                        dictTitle = cursor.getString(2),
                        kind = kind,
                        expression = cursor.getString(4),
                        reading = cursor.getString(5),
                        glossary = cursor.getString(6),
                        tags = cursor.getString(7),
                        onyomi = cursor.getString(8),
                        kunyomi = cursor.getString(9),
                        score = cursor.getInt(10)
                    )
                )
            }
        }
        return out
    }

    fun importFromUri(
        uri: Uri,
        onProgress: (YomitanImportProgress) -> Unit
    ): YomitanImportResult {
        val fileSize = queryFileSize(uri)
        val fallbackTitle = queryDisplayName(uri)
            ?.removeSuffix(".zip")
            ?.removeSuffix(".ZIP")
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: "Kamus Yomitan"

        val dictId = "yomitan_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val db = writableDatabase

        var indexMeta: YomitanIndexMetadata? = null
        var termCount = 0
        var kanjiCount = 0
        var metaCount = 0
        var processedFiles = 0

        val insertSql = """
            INSERT INTO entries (dict_id, kind, expression, reading, glossary, tags, onyomi, kunyomi, score)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
        """.trimIndent()

        try {
            val rawStream = appContext.contentResolver.openInputStream(uri)
                ?: return YomitanImportResult.Error("Gagal membuka file kamus yang dipilih.")

            rawStream.use { stream ->
                ZipInputStream(stream.buffered(16 * 1024)).use { zip ->
                    db.beginTransaction()
                    try {
                        val stmt = db.compileStatement(insertSql)
                        try {
                            fun bindAndInsert(entry: YomitanParsedEntry) {
                                stmt.clearBindings()
                                stmt.bindString(1, dictId)
                                stmt.bindString(2, entry.kind.name)
                                stmt.bindString(3, entry.expression)
                                stmt.bindString(4, entry.reading)
                                stmt.bindString(5, entry.glossary)
                                stmt.bindString(6, entry.tags)
                                stmt.bindString(7, entry.onyomi)
                                stmt.bindString(8, entry.kunyomi)
                                stmt.bindLong(9, entry.score.toLong())
                                stmt.executeInsert()
                            }

                            var zipEntry = zip.nextEntry
                            while (zipEntry != null) {
                                if (!zipEntry.isDirectory && YomitanParser.isSafeZipEntry(zipEntry.name)) {
                                    val shortName = YomitanParser.normalizeZipEntryName(zipEntry.name)
                                    when {
                                        YomitanParser.isIndexFile(shortName) -> {
                                            onProgress(
                                                YomitanImportProgress(
                                                    stageLabel = "Membaca index.json...",
                                                    processedFiles = processedFiles,
                                                    importedEntries = termCount + kanjiCount + metaCount
                                                )
                                            )
                                            val json = readZipEntryUtf8(zip)
                                            indexMeta = YomitanParser.parseIndex(json)
                                            processedFiles++
                                        }

                                        YomitanParser.isTermBankFile(shortName) -> {
                                            onProgress(
                                                YomitanImportProgress(
                                                    stageLabel = "Mengimpor $shortName...",
                                                    processedFiles = processedFiles,
                                                    importedEntries = termCount + kanjiCount + metaCount
                                                )
                                            )
                                            val json = readZipEntryUtf8(zip)
                                            termCount += YomitanParser.parseTermBank(json, ::bindAndInsert)
                                            processedFiles++
                                        }

                                        YomitanParser.isKanjiBankFile(shortName) -> {
                                            onProgress(
                                                YomitanImportProgress(
                                                    stageLabel = "Mengimpor $shortName...",
                                                    processedFiles = processedFiles,
                                                    importedEntries = termCount + kanjiCount + metaCount
                                                )
                                            )
                                            val json = readZipEntryUtf8(zip)
                                            kanjiCount += YomitanParser.parseKanjiBank(json, ::bindAndInsert)
                                            processedFiles++
                                        }

                                        YomitanParser.isTermMetaBankFile(shortName) -> {
                                            onProgress(
                                                YomitanImportProgress(
                                                    stageLabel = "Mengimpor $shortName...",
                                                    processedFiles = processedFiles,
                                                    importedEntries = termCount + kanjiCount + metaCount
                                                )
                                            )
                                            val json = readZipEntryUtf8(zip)
                                            metaCount += YomitanParser.parseTermMetaBank(json, ::bindAndInsert)
                                            processedFiles++
                                        }
                                    }
                                }
                                zip.closeEntry()
                                zipEntry = zip.nextEntry
                            }
                        } finally {
                            stmt.close()
                        }

                        val total = termCount + kanjiCount + metaCount
                        if (indexMeta == null && total == 0) {
                            return YomitanImportResult.Error(
                                "File ini bukan format kamus Yomitan (.zip) yang valid. Pastikan terdapat index.json serta term_bank_*.json atau kanji_bank_*.json."
                            )
                        }
                        if (total == 0) {
                            return YomitanImportResult.Error(
                                "Kamus terbaca (${indexMeta?.title ?: fallbackTitle}), tetapi tidak ditemukan entri kosakata, kanji, atau metadata yang didukung."
                            )
                        }

                        val meta = indexMeta ?: YomitanIndexMetadata(title = fallbackTitle)
                        val now = System.currentTimeMillis()
                        val values = ContentValues().apply {
                            put("id", dictId)
                            put("title", meta.title)
                            put("revision", meta.revision)
                            put("format", meta.format)
                            put("author", meta.author)
                            put("description", meta.description)
                            put("term_count", termCount)
                            put("kanji_count", kanjiCount)
                            put("meta_count", metaCount)
                            put("imported_at", now)
                            put("file_size_bytes", fileSize)
                        }
                        db.insertOrThrow("dictionaries", null, values)
                        db.setTransactionSuccessful()

                        return YomitanImportResult.Success(
                            YomitanDictionaryInfo(
                                id = dictId,
                                title = meta.title,
                                revision = meta.revision,
                                format = meta.format,
                                author = meta.author,
                                description = meta.description,
                                termCount = termCount,
                                kanjiCount = kanjiCount,
                                metaCount = metaCount,
                                importedAtMillis = now,
                                fileSizeBytes = fileSize
                            )
                        )
                    } finally {
                        db.endTransaction()
                    }
                }
            }
        } catch (e: OutOfMemoryError) {
            return YomitanImportResult.Error(
                "Ukuran salah satu file JSON di dalam kamus terlalu besar untuk memori perangkat."
            )
        } catch (e: Exception) {
            return YomitanImportResult.Error(
                e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?.let { "Gagal mengimpor kamus Yomitan: $it" }
                    ?: "Gagal membaca file .zip kamus Yomitan. Pastikan file tidak rusak."
            )
        }
    }

    private fun readZipEntryUtf8(input: InputStream): String {
        val out = ByteArrayOutputStream(8 * 1024)
        val buffer = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            total += read
            if (total > MAX_SINGLE_JSON_BYTES) {
                throw IllegalStateException("Ukuran file JSON melebihi batas aman 48 MB.")
            }
            out.write(buffer, 0, read)
        }
        return out.toString(Charsets.UTF_8.name())
    }

    private fun queryFileSize(uri: Uri): Long {
        return runCatching {
            appContext.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else 0L
            } ?: 0L
        }.getOrDefault(0L)
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            appContext.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getString(0) else null
            }
        }.getOrNull()
    }
}
