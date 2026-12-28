package com.example.data.local

import android.content.Context
import android.net.Uri
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class SenseiBackupPayload(
    val schemaVersion: Int = SenseiBackupManager.CURRENT_SCHEMA_VERSION,
    val exportedAtMs: Long = System.currentTimeMillis(),
    val words: List<VocabularyWord> = emptyList(),
    val customPhrases: List<CustomPhraseEntity> = emptyList(),
    val customScenarios: List<CustomScenarioEntity> = emptyList()
)

data class BackupImportSummary(
    val wordsImported: Int = 0,
    val phrasesImported: Int = 0,
    val scenariosImported: Int = 0,
    val format: String = "JSON"
) {
    val totalImported: Int get() = wordsImported + phrasesImported + scenariosImported
}

/**
 * Zero-permission local backup, export, and restore engine supporting:
 * - Anki-friendly RFC-4180 CSV export/import for vocabulary words
 * - Full JSON backup/restore for vocabulary words, custom phrases, and custom scenarios
 */
object SenseiBackupManager {

    const val CURRENT_SCHEMA_VERSION = 1
    const val CSV_HEADER =
        "word,translation,phonetics,language,mastery_level,pronunciation_score,practice_count,interval_days"

    fun exportVocabularyToCsv(words: List<VocabularyWord>): String {
        val sb = StringBuilder()
        sb.append(CSV_HEADER).append('\n')
        for (item in words) {
            sb.append(escapeCsvField(item.word)).append(',')
                .append(escapeCsvField(item.translation)).append(',')
                .append(escapeCsvField(item.phonetics)).append(',')
                .append(escapeCsvField(item.language)).append(',')
                .append(item.masteryLevel.coerceIn(1, 5)).append(',')
                .append(item.pronunciationScore.coerceIn(0, 100)).append(',')
                .append(item.practiceCount.coerceAtLeast(0)).append(',')
                .append(item.intervalDays.coerceAtLeast(1))
                .append('\n')
        }
        return sb.toString()
    }

    fun parseVocabularyCsv(rawCsv: String, nowMs: Long = System.currentTimeMillis()): List<VocabularyWord> {
        val cleaned = rawCsv.removePrefix("\uFEFF")
        if (cleaned.isBlank()) return emptyList()

        val rows = parseRfc4180Rows(cleaned)
        if (rows.isEmpty()) return emptyList()

        val startIndex = if (looksLikeHeaderRow(rows.first())) 1 else 0
        val result = mutableListOf<VocabularyWord>()
        for (i in startIndex until rows.size) {
            val cols = rows[i]
            val word = cols.getOrNull(0)?.trim().orEmpty()
            if (word.isBlank()) continue
            val translation = cols.getOrNull(1)?.trim().orEmpty()
            val phonetics = cols.getOrNull(2)?.trim().orEmpty()
            val language = cols.getOrNull(3)?.trim().orEmpty().ifBlank { "Japanese" }
            val mastery = cols.getOrNull(4)?.trim()?.toIntOrNull()?.coerceIn(1, 5) ?: 1
            val score = cols.getOrNull(5)?.trim()?.toIntOrNull()?.coerceIn(0, 100) ?: 0
            val practiceCount = cols.getOrNull(6)?.trim()?.toIntOrNull()?.coerceAtLeast(0) ?: 1
            val intervalDays = cols.getOrNull(7)?.trim()?.toIntOrNull()?.coerceAtLeast(1) ?: 1

            result += VocabularyWord(
                word = word,
                translation = translation,
                phonetics = phonetics,
                language = language,
                masteryLevel = mastery,
                pronunciationScore = score,
                practiceCount = practiceCount,
                intervalDays = intervalDays,
                lastPracticedAt = nowMs,
                nextReviewAt = nowMs,
                createdAt = nowMs,
                averagePronunciationScore = score
            )
        }
        return result
    }

    fun exportFullBackupToJson(payload: SenseiBackupPayload): String {
        val root = JSONObject()
        root.put("schemaVersion", payload.schemaVersion)
        root.put("app", "Pocket Sensei")
        root.put("exportedAtMs", payload.exportedAtMs)

        val wordsArray = JSONArray()
        for (w in payload.words) {
            val obj = JSONObject()
            obj.put("word", w.word)
            obj.put("translation", w.translation)
            obj.put("phonetics", w.phonetics)
            obj.put("masteryLevel", w.masteryLevel.coerceIn(1, 5))
            obj.put("language", w.language)
            obj.put("pronunciationScore", w.pronunciationScore.coerceIn(0, 100))
            obj.put("practiceCount", w.practiceCount.coerceAtLeast(0))
            obj.put("remoteId", w.remoteId)
            obj.put("lastPracticedAt", w.lastPracticedAt)
            obj.put("nextReviewAt", w.nextReviewAt)
            obj.put("intervalDays", w.intervalDays.coerceAtLeast(1))
            obj.put("createdAt", w.createdAt)
            obj.put("successfulPracticeCount", w.successfulPracticeCount.coerceAtLeast(0))
            obj.put("consecutiveCorrectCount", w.consecutiveCorrectCount.coerceAtLeast(0))
            obj.put("averagePronunciationScore", w.averagePronunciationScore.coerceIn(0, 100))
            wordsArray.put(obj)
        }
        root.put("vocabularyWords", wordsArray)

        val phrasesArray = JSONArray()
        for (p in payload.customPhrases) {
            val obj = JSONObject()
            obj.put("language", p.language)
            obj.put("targetText", p.targetText)
            obj.put("phonetic", p.phonetic)
            obj.put("translation", p.translation)
            obj.put("accentFocus", p.accentFocus)
            obj.put("createdAt", p.createdAt)
            phrasesArray.put(obj)
        }
        root.put("customPhrases", phrasesArray)

        val scenariosArray = JSONArray()
        for (s in payload.customScenarios) {
            val obj = JSONObject()
            obj.put("title", s.title)
            obj.put("language", s.language)
            obj.put("senseiRole", s.senseiRole)
            obj.put("userRole", s.userRole)
            obj.put("openingLine", s.openingLine)
            obj.put("createdAt", s.createdAt)
            scenariosArray.put(obj)
        }
        root.put("customScenarios", scenariosArray)

        return root.toString(2)
    }

    fun parseFullBackupJson(
        rawJson: String,
        nowMs: Long = System.currentTimeMillis(),
        invalidFormatMessage: String = "Invalid JSON backup format"
    ): SenseiBackupPayload {
        val cleaned = rawJson.removePrefix("\uFEFF").trim()
        if (!cleaned.startsWith("{")) {
            throw IllegalArgumentException(invalidFormatMessage)
        }
        val root = JSONObject(cleaned)
        val schemaVersion = root.optInt("schemaVersion", 1)
        val exportedAtMs = root.optLong("exportedAtMs", nowMs)

        val words = mutableListOf<VocabularyWord>()
        val wordsArray = root.optJSONArray("vocabularyWords") ?: JSONArray()
        for (i in 0 until wordsArray.length()) {
            val obj = wordsArray.optJSONObject(i) ?: continue
            val word = obj.optString("word").trim()
            if (word.isBlank()) continue
            val score = obj.optInt("pronunciationScore", 0).coerceIn(0, 100)
            val lastPracticed = obj.optLong("lastPracticedAt", nowMs)
            words += VocabularyWord(
                word = word,
                translation = obj.optString("translation").trim(),
                phonetics = obj.optString("phonetics").trim(),
                masteryLevel = obj.optInt("masteryLevel", 1).coerceIn(1, 5),
                language = obj.optString("language", "Japanese").trim().ifBlank { "Japanese" },
                pronunciationScore = score,
                practiceCount = obj.optInt("practiceCount", 1).coerceAtLeast(0),
                remoteId = obj.optString("remoteId").trim(),
                lastPracticedAt = lastPracticed,
                nextReviewAt = obj.optLong("nextReviewAt", nowMs),
                intervalDays = obj.optInt("intervalDays", 1).coerceAtLeast(1),
                createdAt = obj.optLong("createdAt", lastPracticed),
                successfulPracticeCount = obj.optInt("successfulPracticeCount", 0).coerceAtLeast(0),
                consecutiveCorrectCount = obj.optInt("consecutiveCorrectCount", 0).coerceAtLeast(0),
                averagePronunciationScore = obj.optInt("averagePronunciationScore", score).coerceIn(0, 100)
            )
        }

        val phrases = mutableListOf<CustomPhraseEntity>()
        val phrasesArray = root.optJSONArray("customPhrases") ?: JSONArray()
        for (i in 0 until phrasesArray.length()) {
            val obj = phrasesArray.optJSONObject(i) ?: continue
            val targetText = obj.optString("targetText").trim()
            if (targetText.isBlank()) continue
            phrases += CustomPhraseEntity(
                language = obj.optString("language", "Japanese").trim().ifBlank { "Japanese" },
                targetText = targetText,
                phonetic = obj.optString("phonetic").trim(),
                translation = obj.optString("translation").trim(),
                accentFocus = obj.optString("accentFocus").trim(),
                createdAt = obj.optLong("createdAt", nowMs)
            )
        }

        val scenarios = mutableListOf<CustomScenarioEntity>()
        val scenariosArray = root.optJSONArray("customScenarios") ?: JSONArray()
        for (i in 0 until scenariosArray.length()) {
            val obj = scenariosArray.optJSONObject(i) ?: continue
            val title = obj.optString("title").trim()
            val openingLine = obj.optString("openingLine").trim()
            if (title.isBlank() || openingLine.isBlank()) continue
            scenarios += CustomScenarioEntity(
                title = title,
                language = obj.optString("language", "Japanese").trim().ifBlank { "Japanese" },
                senseiRole = obj.optString("senseiRole", "Sensei").trim().ifBlank { "Sensei" },
                userRole = obj.optString("userRole", "You").trim().ifBlank { "You" },
                openingLine = openingLine,
                createdAt = obj.optLong("createdAt", nowMs)
            )
        }

        return SenseiBackupPayload(
            schemaVersion = schemaVersion,
            exportedAtMs = exportedAtMs,
            words = words,
            customPhrases = phrases,
            customScenarios = scenarios
        )
    }

    suspend fun writeCsvToUri(context: Context, uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val db = SenseiLocalDatabase.getInstance(context.applicationContext)
            val words = db.vocabularyWordDao().observeAllWords().first()
            val csv = exportVocabularyToCsv(words)
            val out = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException(context.getString(R.string.backup_err_open_write))
            out.use { stream ->
                stream.write(csv.toByteArray(Charsets.UTF_8))
                stream.flush()
            }
            words.size
        }
    }

    suspend fun writeFullJsonToUri(context: Context, uri: Uri): Result<BackupImportSummary> =
        withContext(Dispatchers.IO) {
            runCatching {
                val db = SenseiLocalDatabase.getInstance(context.applicationContext)
                val words = db.vocabularyWordDao().observeAllWords().first()
                val phrases = db.customPhraseDao().observeAllPhrases().first()
                val scenarios = db.customScenarioDao().observeAllScenarios().first()
                val json = exportFullBackupToJson(
                    SenseiBackupPayload(
                        words = words,
                        customPhrases = phrases,
                        customScenarios = scenarios
                    )
                )
                val out = context.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException(context.getString(R.string.backup_err_open_write))
                out.use { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                    stream.flush()
                }
                BackupImportSummary(
                    wordsImported = words.size,
                    phrasesImported = phrases.size,
                    scenariosImported = scenarios.size,
                    format = "JSON"
                )
            }
        }

    suspend fun importFromUri(context: Context, uri: Uri): Result<BackupImportSummary> =
        withContext(Dispatchers.IO) {
            runCatching {
                val rawText = context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.readBytes().toString(Charsets.UTF_8)
                } ?: throw IllegalStateException(context.getString(R.string.backup_err_open_read))

                val trimmed = rawText.removePrefix("\uFEFF").trim()
                val db = SenseiLocalDatabase.getInstance(context.applicationContext)
                val wordDao = db.vocabularyWordDao()

                if (trimmed.startsWith("{")) {
                    val payload = parseFullBackupJson(
                        rawJson = trimmed,
                        invalidFormatMessage = context.getString(R.string.backup_err_invalid_json)
                    )
                    if (payload.words.isNotEmpty()) {
                        wordDao.insertOrUpdateAll(payload.words)
                    }
                    val existingPhraseKeys = db.customPhraseDao().observeAllPhrases().first()
                        .map { "${it.language.lowercase()}|${it.targetText.trim().lowercase()}" }
                        .toMutableSet()
                    var insertedPhrases = 0
                    for (phrase in payload.customPhrases) {
                        val key = "${phrase.language.lowercase()}|${phrase.targetText.trim().lowercase()}"
                        if (existingPhraseKeys.add(key)) {
                            db.customPhraseDao().insertPhrase(phrase.copy(id = 0))
                            insertedPhrases++
                        }
                    }
                    val existingScenarioKeys = db.customScenarioDao().observeAllScenarios().first()
                        .map { "${it.language.lowercase()}|${it.title.trim().lowercase()}" }
                        .toMutableSet()
                    var insertedScenarios = 0
                    for (scenario in payload.customScenarios) {
                        val key = "${scenario.language.lowercase()}|${scenario.title.trim().lowercase()}"
                        if (existingScenarioKeys.add(key)) {
                            db.customScenarioDao().insertScenario(scenario.copy(id = 0))
                            insertedScenarios++
                        }
                    }
                    BackupImportSummary(
                        wordsImported = payload.words.size,
                        phrasesImported = insertedPhrases,
                        scenariosImported = insertedScenarios,
                        format = "JSON"
                    )
                } else {
                    val parsedWords = parseVocabularyCsv(trimmed)
                    if (parsedWords.isNotEmpty()) {
                        wordDao.insertOrUpdateAll(parsedWords)
                    }
                    BackupImportSummary(
                        wordsImported = parsedWords.size,
                        phrasesImported = 0,
                        scenariosImported = 0,
                        format = "CSV"
                    )
                }
            }
        }

    internal fun escapeCsvField(raw: String): String {
        val needsQuotes = raw.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (!needsQuotes) {
            raw
        } else {
            "\"${raw.replace("\"", "\"\"")}\""
        }
    }

    private fun looksLikeHeaderRow(row: List<String>): Boolean {
        val first = row.firstOrNull()?.trim()?.lowercase().orEmpty()
        val second = row.getOrNull(1)?.trim()?.lowercase().orEmpty()
        return (first == "word" || first == "front" || first == "term") &&
            (second.isEmpty() || second == "translation" || second == "back" || second == "meaning")
    }

    private fun parseRfc4180Rows(input: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < input.length) {
            val c = input[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < input.length && input[i + 1] == '"') {
                        field.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(c)
                }
            } else {
                when (c) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow += field.toString()
                        field.setLength(0)
                    }
                    '\r' -> {
                        if (i + 1 < input.length && input[i + 1] == '\n') {
                            i++
                        }
                        currentRow += field.toString()
                        field.setLength(0)
                        if (currentRow.any { it.isNotBlank() }) {
                            rows += currentRow.toList()
                        }
                        currentRow.clear()
                    }
                    '\n' -> {
                        currentRow += field.toString()
                        field.setLength(0)
                        if (currentRow.any { it.isNotBlank() }) {
                            rows += currentRow.toList()
                        }
                        currentRow.clear()
                    }
                    else -> field.append(c)
                }
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow += field.toString()
            if (currentRow.any { it.isNotBlank() }) {
                rows += currentRow.toList()
            }
        }
        return rows
    }
}
