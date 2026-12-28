package com.example.data.local

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.ui.screens.BackupAndExportCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SenseiBackupManagerTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun csvRoundTrip_preservesSpecialCharsQuotesNewlinesAndClampsValues() {
        val original = listOf(
            VocabularyWord(
                word = "こんにちは",
                translation = "Hello, \"friend\"",
                phonetics = "kon-ni-chi-wa\n(polite)",
                language = "Japanese",
                masteryLevel = 4,
                pronunciationScore = 92,
                practiceCount = 7,
                intervalDays = 6
            ),
            VocabularyWord(
                word = "merci beaucoup",
                translation = "thank you very much",
                phonetics = "mehr-see boh-koo",
                language = "French",
                masteryLevel = 9, // clamped to 5 on export/import
                pronunciationScore = 150, // clamped to 100
                practiceCount = -3, // clamped to 0
                intervalDays = 0 // clamped to 1
            )
        )

        val csv = SenseiBackupManager.exportVocabularyToCsv(original)
        assertTrue(csv.startsWith(SenseiBackupManager.CSV_HEADER))

        val parsed = SenseiBackupManager.parseVocabularyCsv("\uFEFF$csv", nowMs = 123456L)
        assertEquals(2, parsed.size)

        assertEquals("こんにちは", parsed[0].word)
        assertEquals("Hello, \"friend\"", parsed[0].translation)
        assertEquals("kon-ni-chi-wa\n(polite)", parsed[0].phonetics)
        assertEquals("Japanese", parsed[0].language)
        assertEquals(4, parsed[0].masteryLevel)
        assertEquals(92, parsed[0].pronunciationScore)
        assertEquals(7, parsed[0].practiceCount)
        assertEquals(6, parsed[0].intervalDays)
        assertEquals(123456L, parsed[0].lastPracticedAt)

        assertEquals("merci beaucoup", parsed[1].word)
        assertEquals("French", parsed[1].language)
        assertEquals(5, parsed[1].masteryLevel)
        assertEquals(100, parsed[1].pronunciationScore)
        assertEquals(0, parsed[1].practiceCount)
        assertEquals(1, parsed[1].intervalDays)
    }

    @Test
    fun parseVocabularyCsv_handlesMissingColumnsAnkiHeaderAndDefaults() {
        val raw = "front,back\r\nありがとう,Thank you\r\n\r\n  ,Ignored\r\nHola,Hello,OH-lah,Spanish"
        val parsed = SenseiBackupManager.parseVocabularyCsv(raw, nowMs = 999L)

        assertEquals(2, parsed.size)
        assertEquals("ありがとう", parsed[0].word)
        assertEquals("Thank you", parsed[0].translation)
        assertEquals("", parsed[0].phonetics)
        assertEquals("Japanese", parsed[0].language)
        assertEquals(1, parsed[0].masteryLevel)
        assertEquals(0, parsed[0].pronunciationScore)
        assertEquals(1, parsed[0].practiceCount)
        assertEquals(1, parsed[0].intervalDays)

        assertEquals("Hola", parsed[1].word)
        assertEquals("Spanish", parsed[1].language)
    }

    @Test
    fun fullJsonRoundTrip_preservesWordsPhrasesAndScenarios() {
        val payload = SenseiBackupPayload(
            schemaVersion = 1,
            exportedAtMs = 5000L,
            words = listOf(
                VocabularyWord(
                    word = "お会計お願いします",
                    translation = "Check, please",
                    phonetics = "o-kai-kei o-ne-gai shi-ma-su",
                    masteryLevel = 3,
                    language = "Japanese",
                    pronunciationScore = 88,
                    practiceCount = 4,
                    remoteId = "rem_1",
                    lastPracticedAt = 1000L,
                    nextReviewAt = 4000L,
                    intervalDays = 3,
                    createdAt = 500L,
                    successfulPracticeCount = 3,
                    consecutiveCorrectCount = 2,
                    averagePronunciationScore = 85
                )
            ),
            customPhrases = listOf(
                CustomPhraseEntity(
                    language = "French",
                    targetText = "L'addition, s'il vous plaît",
                    phonetic = "lah-dee-syon seel voo pleh",
                    translation = "The bill, please",
                    accentFocus = "Soft nasal ending",
                    createdAt = 2000L
                )
            ),
            customScenarios = listOf(
                CustomScenarioEntity(
                    title = "Kyoto Ryokan",
                    language = "Japanese",
                    senseiRole = "Host",
                    userRole = "Guest",
                    openingLine = "ようこそお越しくださいました。",
                    createdAt = 3000L
                )
            )
        )

        val json = SenseiBackupManager.exportFullBackupToJson(payload)
        val restored = SenseiBackupManager.parseFullBackupJson("\uFEFF$json", nowMs = 9999L)

        assertEquals(1, restored.schemaVersion)
        assertEquals(5000L, restored.exportedAtMs)
        assertEquals(1, restored.words.size)
        assertEquals("お会計お願いします", restored.words[0].word)
        assertEquals("rem_1", restored.words[0].remoteId)
        assertEquals(3, restored.words[0].successfulPracticeCount)
        assertEquals(2, restored.words[0].consecutiveCorrectCount)
        assertEquals(85, restored.words[0].averagePronunciationScore)

        assertEquals(1, restored.customPhrases.size)
        assertEquals("L'addition, s'il vous plaît", restored.customPhrases[0].targetText)
        assertEquals("Soft nasal ending", restored.customPhrases[0].accentFocus)

        assertEquals(1, restored.customScenarios.size)
        assertEquals("Kyoto Ryokan", restored.customScenarios[0].title)
        assertEquals("Host", restored.customScenarios[0].senseiRole)
    }

    @Test(expected = IllegalArgumentException::class)
    fun parseFullBackupJson_throwsOnNonJsonInput() {
        SenseiBackupManager.parseFullBackupJson("word,translation\nhello,bonjour")
    }

    @Test
    fun parseFullBackupJson_skipsBlankRecordsAndClampsOutOfRangeMetrics() {
        val raw = """
            {
              "schemaVersion": 2,
              "vocabularyWords": [
                { "word": "   ", "translation": "empty" },
                { "word": "Ciao", "masteryLevel": 99, "pronunciationScore": -5, "intervalDays": 0, "practiceCount": -2 }
              ],
              "customPhrases": [
                { "targetText": "" }
              ],
              "customScenarios": [
                { "title": "Incomplete", "openingLine": "   " }
              ]
            }
        """.trimIndent()

        val parsed = SenseiBackupManager.parseFullBackupJson(raw, nowMs = 42L)
        assertEquals(2, parsed.schemaVersion)
        assertEquals(1, parsed.words.size)
        assertEquals("Ciao", parsed.words[0].word)
        assertEquals(5, parsed.words[0].masteryLevel)
        assertEquals(0, parsed.words[0].pronunciationScore)
        assertEquals(1, parsed.words[0].intervalDays)
        assertEquals(0, parsed.words[0].practiceCount)
        assertTrue(parsed.customPhrases.isEmpty())
        assertTrue(parsed.customScenarios.isEmpty())
    }

    @Test
    fun backupAndExportCard_displaysCountsHandlesActionsAndShowsStatusBanner() {
        var csvClicks = 0
        var jsonClicks = 0
        var importClicks = 0

        composeRule.setContent {
            MaterialTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    BackupAndExportCard(
                        wordsCount = 12,
                        phrasesCount = 3,
                        scenariosCount = 2,
                        statusMessage = "Exported 12 words to CSV.",
                        statusIsError = false,
                        onExportCsv = { csvClicks++ },
                        onExportJson = { jsonClicks++ },
                        onImportBackup = { importClicks++ }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("profile_backup_card").assertIsDisplayed()
        composeRule.onNodeWithText("12 words • 3 custom phrases • 2 scenarios").assertIsDisplayed()
        composeRule.onNodeWithTag("backup_status_banner").assertIsDisplayed()
        composeRule.onNodeWithText("Exported 12 words to CSV.").assertIsDisplayed()

        composeRule.onNodeWithTag("backup_export_csv_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("backup_export_json_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("backup_import_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(1, csvClicks)
        assertEquals(1, jsonClicks)
        assertEquals(1, importClicks)
    }
}
