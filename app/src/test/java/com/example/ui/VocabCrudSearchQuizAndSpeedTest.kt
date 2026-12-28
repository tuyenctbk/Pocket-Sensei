package com.example.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.audio.SpeechManager
import com.example.data.local.VocabularyWord
import com.example.ui.screens.MasteryFilter
import com.example.ui.screens.PlaybackSpeedToggleChip
import com.example.ui.screens.VocabQuizDialog
import com.example.ui.screens.VocabQuizSummary
import com.example.ui.screens.VocabWordEditorDialog
import com.example.ui.screens.buildVocabQuizQuestions
import com.example.ui.screens.filterVocabularyWords
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VocabCrudSearchQuizAndSpeedTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun speechManagerSpeedHelpers_cycleAndFormatExpectedValues() {
        assertEquals(0.75f, SpeechManager.normalizeSpeed(0.70f), 0.001f)
        assertEquals(1.0f, SpeechManager.normalizeSpeed(1.05f), 0.001f)
        assertEquals(1.25f, SpeechManager.normalizeSpeed(1.4f), 0.001f)

        assertEquals(1.0f, SpeechManager.nextPlaybackSpeed(0.75f), 0.001f)
        assertEquals(1.25f, SpeechManager.nextPlaybackSpeed(1.0f), 0.001f)
        assertEquals(0.75f, SpeechManager.nextPlaybackSpeed(1.25f), 0.001f)

        assertEquals("0.75×", SpeechManager.formatSpeedLabel(0.75f))
        assertEquals("1.0×", SpeechManager.formatSpeedLabel(1.0f))
        assertEquals("1.25×", SpeechManager.formatSpeedLabel(1.25f))
    }

    @Test
    fun filterVocabularyWords_matchesSearchAcrossWordPhoneticsTranslationAndLanguage() {
        val words = listOf(
            VocabularyWord(id = 1, word = "ありがとう", phonetics = "arigatou", translation = "Thank you", language = "Japanese", masteryLevel = 4),
            VocabularyWord(id = 2, word = "Merci", phonetics = "mehr-see", translation = "Thanks", language = "French", masteryLevel = 2),
            VocabularyWord(id = 3, word = "すみません", phonetics = "sumimasen", translation = "Excuse me", language = "Japanese", masteryLevel = 1)
        )

        assertEquals(listOf(1), filterVocabularyWords(words, "All", MasteryFilter.ALL, searchQuery = "ariga").map { it.id })
        assertEquals(listOf(2), filterVocabularyWords(words, "All", MasteryFilter.ALL, searchQuery = "french").map { it.id })
        assertEquals(listOf(3), filterVocabularyWords(words, "Japanese", MasteryFilter.NEEDS_REVIEW, searchQuery = "excuse").map { it.id })
        assertEquals(3, filterVocabularyWords(words, "All", MasteryFilter.ALL, searchQuery = "   ").size)
    }

    @Test
    fun buildVocabQuizQuestions_requiresTwoDistinctTranslationsAndIncludesCorrectAnswer() {
        val single = listOf(VocabularyWord(id = 1, word = "こんにちは", phonetics = "konnichiwa", translation = "Hello", language = "Japanese"))
        assertTrue(buildVocabQuizQuestions(single).isEmpty())

        val words = listOf(
            VocabularyWord(id = 1, word = "こんにちは", phonetics = "konnichiwa", translation = "Hello", language = "Japanese", masteryLevel = 1),
            VocabularyWord(id = 2, word = "ありがとう", phonetics = "arigatou", translation = "Thank you", language = "Japanese", masteryLevel = 2),
            VocabularyWord(id = 3, word = "さようなら", phonetics = "sayounara", translation = "Goodbye", language = "Japanese", masteryLevel = 3),
            VocabularyWord(id = 4, word = "はい", phonetics = "hai", translation = "Yes", language = "Japanese", masteryLevel = 5)
        )
        val questions = buildVocabQuizQuestions(words, maxQuestions = 3, random = Random(42))
        assertEquals(3, questions.size)
        questions.forEach { q ->
            assertTrue(q.options.contains(q.correctOption))
            assertEquals(4, q.options.size)
            assertEquals(4, q.options.distinct().size)
        }
    }

    @Test
    fun vocabWordEditorDialog_validatesBlankInputAndSavesNewWord() {
        var savedWord = ""
        var savedTranslation = ""
        var savedLevel = 0

        composeRule.setContent {
            MaterialTheme {
                VocabWordEditorDialog(
                    initialWord = null,
                    defaultLanguage = "Japanese",
                    onDismiss = {},
                    onSave = { w, t, _, _, m ->
                        savedWord = w
                        savedTranslation = t
                        savedLevel = m
                    }
                )
            }
        }

        // Blank word shows validation error instead of saving
        composeRule.onNodeWithTag("vocab_editor_save_btn").performClick()
        composeRule.onNodeWithText("Please enter a word or phrase.").assertIsDisplayed()

        composeRule.onNodeWithTag("vocab_editor_word_input").performTextInput("美味しい")
        composeRule.onNodeWithTag("vocab_editor_translation_input").performTextInput("Delicious")
        composeRule.onNodeWithTag("vocab_editor_star_4").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("vocab_editor_save_btn").performClick()
        composeRule.waitForIdle()

        assertEquals("美味しい", savedWord)
        assertEquals("Delicious", savedTranslation)
        assertEquals(4, savedLevel)
    }

    @Test
    fun vocabWordEditorDialog_editModeConfirmsDelete() {
        var deletedWord: VocabularyWord? = null

        val existing = VocabularyWord(
            id = 7,
            word = "Bonjour",
            translation = "Hello",
            phonetics = "bohn-zhoor",
            language = "French",
            masteryLevel = 3
        )

        composeRule.setContent {
            MaterialTheme {
                VocabWordEditorDialog(
                    initialWord = existing,
                    onDismiss = {},
                    onSave = { _, _, _, _, _ -> },
                    onDelete = { deletedWord = it }
                )
            }
        }
        composeRule.onNodeWithTag("vocab_editor_delete_btn").performClick()
        composeRule.onNodeWithTag("vocab_delete_confirm_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(existing.id, deletedWord?.id)
    }

    @Test
    fun vocabQuizDialog_completesQuizAndReportsSummary() {
        val word1 = VocabularyWord(id = 1, word = "Merci", phonetics = "mehr-see", translation = "Thank you", language = "French")
        val word2 = VocabularyWord(id = 2, word = "Bonjour", phonetics = "bohn-zhoor", translation = "Hello", language = "French")
        val questions = listOf(
            com.example.ui.screens.VocabQuizQuestion(word1, "Thank you", listOf("Thank you", "Hello")),
            com.example.ui.screens.VocabQuizQuestion(word2, "Hello", listOf("Thank you", "Hello"))
        )
        val recorded = mutableListOf<Pair<Int, Boolean>>()
        var summary: VocabQuizSummary? = null

        composeRule.setContent {
            MaterialTheme {
                VocabQuizDialog(
                    questions = questions,
                    playbackSpeed = 1.0f,
                    onCycleSpeed = {},
                    onDismiss = {},
                    onPlayWord = { _, _ -> },
                    onAnswerRecorded = { w, correct -> recorded += w.id to correct },
                    onQuizCompleted = { summary = it }
                )
            }
        }

        composeRule.onNodeWithTag("vocab_quiz_option_0").performScrollTo().performClick() // correct
        composeRule.onNodeWithTag("vocab_quiz_next_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("vocab_quiz_option_0").performScrollTo().performClick() // wrong ("Thank you" for Bonjour)
        composeRule.onNodeWithTag("vocab_quiz_next_btn").performScrollTo().performClick()

        composeRule.onNodeWithTag("vocab_quiz_complete_view").assertExists()
        composeRule.onNodeWithTag("vocab_quiz_done_btn").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(1 to true, 2 to false), recorded)
        assertEquals(VocabQuizSummary(totalQuestions = 2, correctCount = 1, earnedXp = 20), summary)
    }

    @Test
    fun playbackSpeedToggleChip_rendersLabelAndCycles() {
        var clicks = 0
        composeRule.setContent {
            MaterialTheme {
                PlaybackSpeedToggleChip(
                    playbackSpeed = 1.25f,
                    onCycleSpeed = { clicks++ }
                )
            }
        }
        composeRule.onNodeWithText("1.25×").assertIsDisplayed()
        composeRule.onNodeWithTag("playback_speed_toggle").performClick()
        assertEquals(1, clicks)
    }
}
