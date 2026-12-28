package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.SpeechManager
import com.example.data.local.VocabularyWord
import com.example.data.local.VocabularyWordWithHistory
import com.example.data.local.WordPracticeFrequency
import com.example.ui.MainViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun VocabMasteryScreen(
    viewModel: MainViewModel,
    speechManager: SpeechManager
) {
    // Keep Firestore -> Room listener active while displaying Room as offline-first source of truth.
    viewModel.vocabListState.collectAsStateWithLifecycle()
    val localWords by viewModel.localVocabularyState.collectAsStateWithLifecycle()
    val weeklyPracticeList by viewModel.weeklyPracticeFrequencyState.collectAsStateWithLifecycle()
    val targetLanguage by viewModel.targetLanguage.collectAsStateWithLifecycle()
    val playbackSpeed by speechManager.playbackSpeed.collectAsStateWithLifecycle()
    val speakingEpoch by speechManager.speakingEpoch.collectAsStateWithLifecycle()
    val weeklyPracticeByWordId = remember(weeklyPracticeList) {
        weeklyPracticeList.associateBy { it.wordId }
    }

    VocabMasteryContent(
        words = localWords,
        defaultLanguage = targetLanguage,
        playbackSpeed = playbackSpeed,
        speakingEpoch = speakingEpoch,
        weeklyPracticeByWordId = weeklyPracticeByWordId,
        observeWordHistory = { wordId -> viewModel.observeWordPracticeHistory(wordId) },
        onCyclePlaybackSpeed = { speechManager.cyclePlaybackSpeed() },
        onPlayWord = { word, slow ->
            speechManager.speak(word.word, word.language, slow = slow)
        },
        onStopAudio = { speechManager.stopSpeaking() },
        onPracticeInCoach = { word ->
            viewModel.practiceLocalWord(word)
        },
        onReviewMastery = { word, remembered ->
            viewModel.reviewLocalWordMastery(word, remembered)
        },
        onAddWord = { word, translation, phonetics, language, masteryLevel ->
            viewModel.addManualVocabWord(word, translation, phonetics, language, masteryLevel)
        },
        onUpdateWord = { original, word, translation, phonetics, language, masteryLevel ->
            viewModel.updateManualVocabWord(original, word, translation, phonetics, language, masteryLevel)
        },
        onDeleteWord = { word ->
            viewModel.deleteManualVocabWord(word)
        },
        onQuizAnswer = { word, correct ->
            viewModel.recordQuizAnswer(word, correct)
        },
        onQuizCompleted = { summary ->
            viewModel.completeVocabQuiz(
                totalQuestions = summary.totalQuestions,
                correctCount = summary.correctCount,
                earnedXp = summary.earnedXp,
                isListeningMode = summary.mode == VocabQuizMode.LISTENING
            )
        },
        onListeningSessionCompleted = { listenedCount, earnedXp ->
            viewModel.completeListeningSession(listenedCount, earnedXp)
        },
        onDailyReviewCompleted = { summary ->
            viewModel.completeDailyReviewDeck(
                reviewedCount = summary.totalReviewed,
                rememberedCount = summary.rememberedCount,
                earnedXp = summary.earnedXp
            )
        },
        onTrackFlashcardOpened = { word ->
            viewModel.trackEvent(
                eventName = "flashcard_drilled",
                category = "vocab",
                metadata = mapOf(
                    "word" to word.word,
                    "language" to word.language,
                    "mastery_level" to word.masteryLevel
                )
            )
        }
    )
}

@Composable
fun VocabMasteryContent(
    words: List<VocabularyWord>,
    onPlayWord: (VocabularyWord, slow: Boolean) -> Unit,
    onPracticeInCoach: (VocabularyWord) -> Unit,
    onReviewMastery: (VocabularyWord, remembered: Boolean) -> Unit,
    onTrackFlashcardOpened: (VocabularyWord) -> Unit,
    defaultLanguage: String = "Japanese",
    playbackSpeed: Float = 1.0f,
    speakingEpoch: Long = 0L,
    onCyclePlaybackSpeed: () -> Unit = {},
    onStopAudio: () -> Unit = {},
    weeklyPracticeByWordId: Map<Int, WordPracticeFrequency> = emptyMap(),
    observeWordHistory: (Int) -> Flow<VocabularyWordWithHistory?> = { emptyFlow() },
    onAddWord: (word: String, translation: String, phonetics: String, language: String, masteryLevel: Int) -> Unit = { _, _, _, _, _ -> },
    onUpdateWord: (original: VocabularyWord, word: String, translation: String, phonetics: String, language: String, masteryLevel: Int) -> Unit = { _, _, _, _, _, _ -> },
    onDeleteWord: (VocabularyWord) -> Unit = {},
    onQuizAnswer: (VocabularyWord, correct: Boolean) -> Unit = { _, _ -> },
    onQuizCompleted: (VocabQuizSummary) -> Unit = {},
    onListeningSessionCompleted: (listenedCount: Int, earnedXp: Int) -> Unit = { _, _ -> },
    onDailyReviewCompleted: (ReviewDeckSummary) -> Unit = {}
) {
    var filterLanguage by remember { mutableStateOf("All") }
    var filterMastery by remember { mutableStateOf(MasteryFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedDrillWord by remember { mutableStateOf<VocabularyWord?>(null) }
    var selectedHistoryWord by remember { mutableStateOf<VocabularyWord?>(null) }
    var activeReviewDeckQueue by remember { mutableStateOf<List<VocabularyWord>?>(null) }
    var activeQuizQuestions by remember { mutableStateOf<List<VocabQuizQuestion>?>(null) }
    var activeQuizMode by remember { mutableStateOf(VocabQuizMode.STANDARD) }
    var activeHandsFreeWords by remember { mutableStateOf<List<VocabularyWord>?>(null) }
    var showAddEditor by remember { mutableStateOf(false) }
    var editingWord by remember { mutableStateOf<VocabularyWord?>(null) }

    val languageWords = remember(words, filterLanguage) {
        if (filterLanguage == "All") words
        else words.filter { it.language.equals(filterLanguage, ignoreCase = true) }
    }
    val masteryCounts = remember(languageWords) { computeMasteryCounts(languageWords) }
    val filteredWords = remember(words, filterLanguage, filterMastery, searchQuery) {
        filterVocabularyWords(
            words = words,
            languageFilter = filterLanguage,
            masteryFilter = filterMastery,
            searchQuery = searchQuery
        )
    }
    val weakestWord = remember(languageWords) { weakestWordForReview(languageWords) }
    val reviewQueue = remember(languageWords) { buildDailyReviewQueue(languageWords) }
    val quizEligible = remember(languageWords) {
        val valid = languageWords.filter { it.word.isNotBlank() && it.translation.isNotBlank() }
        valid.size >= 2 && valid.map { it.translation.trim().lowercase() }.distinct().size >= 2
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(16.dp)
        ) {
            MasterySummaryHeaderCard(
                counts = masteryCounts,
                reviewQueueSize = reviewQueue.size,
                canStartQuiz = quizEligible,
                hasWeakestWord = weakestWord != null,
                onAddWord = { showAddEditor = true },
                onStartQuiz = {
                    val questions = buildVocabQuizQuestions(languageWords)
                    if (questions.isNotEmpty()) {
                        activeQuizMode = VocabQuizMode.STANDARD
                        activeQuizQuestions = questions
                    }
                },
                onStartListeningQuiz = {
                    val questions = buildVocabQuizQuestions(languageWords)
                    if (questions.isNotEmpty()) {
                        activeQuizMode = VocabQuizMode.LISTENING
                        activeQuizQuestions = questions
                    }
                },
                onStartHandsFree = {
                    val source = if (filteredWords.isNotEmpty()) filteredWords else languageWords
                    if (source.isNotEmpty()) {
                        activeHandsFreeWords = source
                    }
                },
                onStartDailyReview = {
                    if (reviewQueue.isNotEmpty()) {
                        activeReviewDeckQueue = reviewQueue
                    }
                },
                onDrillWeakest = {
                    weakestWord?.let { onPracticeInCoach(it) }
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            VocabSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                playbackSpeed = playbackSpeed,
                onCycleSpeed = onCyclePlaybackSpeed
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    MasteryFilterChip(
                        selected = filterMastery == MasteryFilter.ALL,
                        label = stringResource(R.string.vocab_filter_mastery_all),
                        dotColor = MaterialTheme.colorScheme.primary,
                        testTag = "mastery_filter_all",
                        onClick = { filterMastery = MasteryFilter.ALL }
                    )
                }
                item {
                    MasteryFilterChip(
                        selected = filterMastery == MasteryFilter.DUE_TODAY,
                        label = stringResource(R.string.vocab_filter_due_today, masteryCounts.dueToday),
                        dotColor = Color(0xFFF43F5E),
                        testTag = "mastery_filter_due_today",
                        onClick = { filterMastery = MasteryFilter.DUE_TODAY }
                    )
                }
                item {
                    MasteryFilterChip(
                        selected = filterMastery == MasteryFilter.NEEDS_REVIEW,
                        label = stringResource(R.string.vocab_filter_needs_review, masteryCounts.needsReview),
                        dotColor = Color(0xFFF59E0B),
                        testTag = "mastery_filter_needs_review",
                        onClick = { filterMastery = MasteryFilter.NEEDS_REVIEW }
                    )
                }
                item {
                    MasteryFilterChip(
                        selected = filterMastery == MasteryFilter.LEARNING,
                        label = stringResource(R.string.vocab_filter_learning, masteryCounts.learning),
                        dotColor = Color(0xFF38BDF8),
                        testTag = "mastery_filter_learning",
                        onClick = { filterMastery = MasteryFilter.LEARNING }
                    )
                }
                item {
                    MasteryFilterChip(
                        selected = filterMastery == MasteryFilter.MASTERED,
                        label = stringResource(R.string.vocab_filter_mastered, masteryCounts.mastered),
                        dotColor = Color(0xFF34D399),
                        testTag = "mastery_filter_mastered",
                        onClick = { filterMastery = MasteryFilter.MASTERED }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            val languageFilters = remember {
                listOf("All", "Japanese", "French", "Spanish", "German", "Korean", "Mandarin", "Italian", "English")
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(languageFilters, key = { it }) { lang ->
                    FilterChip(
                        selected = filterLanguage == lang,
                        onClick = { filterLanguage = lang },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("vocab_lang_filter_${lang.lowercase()}"),
                        label = { Text(localizedLanguageName(lang), fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF4F46E5),
                            selectedLabelColor = Color.White,
                            containerColor = Color(0xFF1E1B4B),
                            labelColor = Color(0xFFC7D2FE)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (filteredWords.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = null,
                            tint = Color(0xFF4F46E5),
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.vocab_empty_title),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(
                                if (words.isEmpty()) R.string.vocab_empty_subtitle
                                else R.string.vocab_empty_filtered_subtitle
                            ),
                            fontSize = 12.sp,
                            color = Color(0xFF94A3B8),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("vocab_mastery_list"),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    items(filteredWords, key = { "${it.id}_${it.word}_${it.language}" }) { word ->
                        VocabMasteryCard(
                            word = word,
                            recent7DayCount = weeklyPracticeByWordId[word.id]?.recentPracticeCount ?: 0,
                            onPlay = { slow -> onPlayWord(word, slow) },
                            onEdit = { editingWord = word },
                            onShowHistory = { selectedHistoryWord = word },
                            onDrill = {
                                selectedDrillWord = word
                                onTrackFlashcardOpened(word)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAddEditor) {
        VocabWordEditorDialog(
            initialWord = null,
            defaultLanguage = if (filterLanguage == "All") defaultLanguage else filterLanguage,
            onDismiss = { showAddEditor = false },
            onSave = { word, translation, phonetics, language, masteryLevel ->
                onAddWord(word, translation, phonetics, language, masteryLevel)
                showAddEditor = false
            }
        )
    }

    editingWord?.let { target ->
        VocabWordEditorDialog(
            initialWord = target,
            defaultLanguage = target.language,
            onDismiss = { editingWord = null },
            onSave = { word, translation, phonetics, language, masteryLevel ->
                onUpdateWord(target, word, translation, phonetics, language, masteryLevel)
                editingWord = null
            },
            onDelete = { toDelete ->
                onDeleteWord(toDelete)
                editingWord = null
            }
        )
    }

    selectedDrillWord?.let { wordItem ->
        VocabularyWordFlashcardDialog(
            word = wordItem,
            playbackSpeed = playbackSpeed,
            onCycleSpeed = onCyclePlaybackSpeed,
            onDismiss = { selectedDrillWord = null },
            onPlay = { slow -> onPlayWord(wordItem, slow) },
            onNeedsPractice = {
                selectedDrillWord = null
                onReviewMastery(wordItem, false)
            },
            onGotIt = {
                selectedDrillWord = null
                onReviewMastery(wordItem, true)
            },
            onOpenInCoach = {
                selectedDrillWord = null
                onPracticeInCoach(wordItem)
            }
        )
    }

    selectedHistoryWord?.let { wordItem ->
        val historyFlow = remember(wordItem.id) { observeWordHistory(wordItem.id) }
        val history by historyFlow.collectAsStateWithLifecycle(initialValue = null)
        WordHistoryModalSheet(
            word = wordItem,
            history = history,
            weeklyFrequency = weeklyPracticeByWordId[wordItem.id],
            onDismiss = { selectedHistoryWord = null },
            onPlayWord = { slow -> onPlayWord(wordItem, slow) },
            onDrillFlashcard = {
                selectedDrillWord = wordItem
                onTrackFlashcardOpened(wordItem)
            },
            onPracticeInCoach = { onPracticeInCoach(wordItem) },
            onEditWord = { editingWord = wordItem }
        )
    }

    activeReviewDeckQueue?.let { queue ->
        DailyReviewDeckDialog(
            queue = queue,
            weeklyPracticeByWordId = weeklyPracticeByWordId,
            playbackSpeed = playbackSpeed,
            onCycleSpeed = onCyclePlaybackSpeed,
            onDismiss = { activeReviewDeckQueue = null },
            onPlayWord = onPlayWord,
            onReviewCard = onReviewMastery,
            onOpenInCoach = onPracticeInCoach,
            onDeckCompleted = onDailyReviewCompleted
        )
    }

    activeQuizQuestions?.let { questions ->
        VocabQuizDialog(
            questions = questions,
            playbackSpeed = playbackSpeed,
            onCycleSpeed = onCyclePlaybackSpeed,
            onDismiss = {
                onStopAudio()
                activeQuizQuestions = null
            },
            onPlayWord = onPlayWord,
            onAnswerRecorded = onQuizAnswer,
            onQuizCompleted = onQuizCompleted,
            mode = activeQuizMode
        )
    }

    activeHandsFreeWords?.let { playlist ->
        VocabHandsFreeAudioDialog(
            initialWords = playlist,
            playbackSpeed = playbackSpeed,
            speakingEpoch = speakingEpoch,
            onCycleSpeed = onCyclePlaybackSpeed,
            onPlayWord = onPlayWord,
            onStopAudio = onStopAudio,
            onSessionCompleted = onListeningSessionCompleted,
            onDismiss = { activeHandsFreeWords = null }
        )
    }
}
