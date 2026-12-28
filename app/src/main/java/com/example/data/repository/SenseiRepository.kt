package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.local.MasteryDistributionRow
import com.example.data.local.PracticeMode
import com.example.data.local.SenseiLocalDatabase
import com.example.data.local.SpacedRepetitionScheduler
import com.example.data.local.VocabularyPracticeLog
import com.example.data.local.VocabularyPracticeLogDao
import com.example.data.local.VocabularyWord
import com.example.data.local.VocabularyWordDao
import com.example.data.local.VocabularyWordWithHistory
import com.example.data.local.WordPracticeFrequency
import com.example.data.model.LeaderboardEntry
import com.example.data.model.PracticeSession
import com.example.data.model.UserProfile
import com.example.data.model.VocabItem
import com.example.data.util.OperationType
import com.example.data.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class SenseiRepository(
    private val db: FirebaseFirestore?,
    private val localDao: VocabularyWordDao? = null,
    private val defaultStudentName: String = "Sensei Student",
    private val practiceLogDao: VocabularyPracticeLogDao? = null
) {

    constructor(context: Context) : this(
        db = resolveFirestore(context.applicationContext),
        localDao = SenseiLocalDatabase.getInstance(context.applicationContext).vocabularyWordDao(),
        defaultStudentName = context.applicationContext.getString(R.string.profile_default_name),
        practiceLogDao = SenseiLocalDatabase.getInstance(context.applicationContext).vocabularyPracticeLogDao()
    )

    private val auth: FirebaseAuth? = runCatching {
        if (db != null) Firebase.auth else null
    }.getOrNull()

    private val localProfileFlow = MutableStateFlow(
        UserProfile(
            userId = "guest_local",
            displayName = defaultStudentName,
            targetLanguage = "Japanese",
            currentStreak = 0L,
            wordsMastered = 0L,
            totalMinutesPracticed = 0L,
            avgPronunciationScore = 0L
        )
    )

    private val localSessionsFlow = MutableStateFlow<List<PracticeSession>>(emptyList())

    private val isCloudSignedIn: Boolean
        get() = db != null && auth?.currentUser != null

    private fun requireUserId(): String {
        return auth?.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    suspend fun getOrCreateProfile(displayName: String, targetLanguage: String = "Japanese"): Result<UserProfile> {
        if (!isCloudSignedIn) {
            val cleanName = displayName.ifBlank { defaultStudentName }
            val updated = localProfileFlow.value.copy(
                displayName = cleanName,
                targetLanguage = targetLanguage
            )
            localProfileFlow.value = updated
            return Result.success(updated)
        }
        val uid = requireUserId()
        val firestore = db!!
        val docRef = firestore.collection("users").document(uid)
        return try {
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                val profile = snapshot.toObject(UserProfile::class.java)
                Result.success(profile ?: UserProfile(userId = uid, displayName = displayName, targetLanguage = targetLanguage))
            } else {
                val cleanName = displayName.ifBlank { defaultStudentName }
                val initialProfile = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "targetLanguage" to targetLanguage,
                    "currentStreak" to 0L,
                    "wordsMastered" to 0L,
                    "totalMinutesPracticed" to 0L,
                    "avgPronunciationScore" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(initialProfile).await()
                val created = docRef.get().await().toObject(UserProfile::class.java)
                    ?: UserProfile(userId = uid, displayName = cleanName, targetLanguage = targetLanguage)
                Result.success(created)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            Result.failure(e)
        }
    }

    fun observeProfile(): Flow<UserProfile?> = flow {
        if (!isCloudSignedIn) {
            emitAll(localProfileFlow)
            return@flow
        }
        val uid = auth?.currentUser?.uid ?: "unauthenticated"
        val firestore = db!!
        val path = "users/$uid"
        emitAll(
            firestore.collection("users").document(uid).snapshots()
                .map { it.toObject(UserProfile::class.java) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateLearningLanguage(language: String): Result<Unit> {
        if (!isCloudSignedIn) {
            localProfileFlow.value = localProfileFlow.value.copy(targetLanguage = language)
            return Result.success(Unit)
        }
        val uid = requireUserId()
        val docRef = db!!.collection("users").document(uid)
        return try {
            docRef.update(
                mapOf(
                    "targetLanguage" to language,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateStreak(streakDays: Long): Result<Unit> {
        val safeStreak = streakDays.coerceAtLeast(0L)
        if (!isCloudSignedIn) {
            localProfileFlow.value = localProfileFlow.value.copy(currentStreak = safeStreak)
            return Result.success(Unit)
        }
        val uid = auth?.currentUser?.uid ?: return Result.success(Unit)
        val firestore = db!!
        val docRef = firestore.collection("users").document(uid)
        return try {
            if (docRef.get().await().exists()) {
                docRef.update(
                    mapOf(
                        "currentStreak" to safeStreak,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val leaderboardRef = firestore.collection("leaderboard").document(uid)
            if (leaderboardRef.get().await().exists()) {
                leaderboardRef.update(
                    mapOf(
                        "streakDays" to safeStreak,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun incrementPracticeStats(minutes: Long, sessionAvgScore: Long): Result<Unit> {
        if (!isCloudSignedIn) {
            val current = localProfileFlow.value
            val currentAvg = current.avgPronunciationScore
            val calculatedAvg = if (currentAvg > 0) ((currentAvg * 3 + sessionAvgScore) / 4) else sessionAvgScore
            localProfileFlow.value = current.copy(
                totalMinutesPracticed = current.totalMinutesPracticed + minutes,
                avgPronunciationScore = calculatedAvg
            )
            return Result.success(Unit)
        }
        val uid = requireUserId()
        val docRef = db!!.collection("users").document(uid)
        return try {
            val snapshot = docRef.get().await()
            val currentAvg = snapshot.getLong("avgPronunciationScore") ?: 80L
            val calculatedAvg = if (currentAvg > 0) ((currentAvg * 3 + sessionAvgScore) / 4) else sessionAvgScore
            docRef.update(
                mapOf(
                    "totalMinutesPracticed" to FieldValue.increment(minutes),
                    "avgPronunciationScore" to calculatedAvg,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeLocalVocabulary(): Flow<List<VocabularyWord>> {
        return localDao?.observeAllWords() ?: emptyFlow()
    }

    fun observeMasteryDistribution(language: String? = null): Flow<List<MasteryDistributionRow>> {
        val dao = localDao ?: return emptyFlow()
        return if (language.isNullOrBlank() || language.equals("All", ignoreCase = true)) {
            dao.observeMasteryDistribution()
        } else {
            dao.observeMasteryDistributionByLanguage(language)
        }
    }

    fun observePracticeFrequencySince(
        sinceMs: Long,
        language: String? = null
    ): Flow<List<WordPracticeFrequency>> {
        val logDao = practiceLogDao ?: return emptyFlow()
        val normalizedLanguage = language?.takeIf { it.isNotBlank() && !it.equals("All", ignoreCase = true) }
        return logDao.observePracticeFrequencySince(sinceMs = sinceMs, language = normalizedLanguage)
    }

    fun observeWordWithHistory(wordId: Int): Flow<VocabularyWordWithHistory?> {
        return localDao?.observeWordWithHistory(wordId) ?: emptyFlow()
    }

    fun observeLogsForWord(wordId: Int): Flow<List<VocabularyPracticeLog>> {
        return practiceLogDao?.observeLogsForWord(wordId) ?: emptyFlow()
    }

    fun observeVocab(): Flow<List<VocabItem>> = flow {
        if (!isCloudSignedIn) {
            emitAll(
                (localDao?.observeAllWords() ?: emptyFlow()).map { words ->
                    words.map { w ->
                        VocabItem(
                            id = w.remoteId.ifBlank { "local_${w.id}" },
                            userId = "guest_local",
                            word = w.word,
                            translation = w.translation,
                            phonetic = w.phonetics,
                            language = w.language,
                            masteryLevel = w.masteryLevel.toLong(),
                            pronunciationScore = w.pronunciationScore.toLong()
                        )
                    }
                }
            )
            return@flow
        }
        val uid = auth?.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/vocab"
        emitAll(
            db!!.collection("users").document(uid).collection("vocab")
                .snapshots()
                .map { snapshot ->
                    val items = snapshot.toObjects(VocabItem::class.java)
                    localDao?.let { dao ->
                        val localWords = items.map { item ->
                            val existing = dao.findByWordAndLanguage(item.word, item.language)
                            val syncedScore = item.pronunciationScore.toInt().coerceIn(0, 100)
                            val syncedTimestamp = item.updatedAt?.toDate()?.time
                                ?: existing?.lastPracticedAt
                                ?: System.currentTimeMillis()
                            VocabularyWord(
                                id = existing?.id ?: 0,
                                word = item.word,
                                translation = item.translation,
                                phonetics = item.phonetic,
                                masteryLevel = item.masteryLevel.toInt().coerceIn(1, 5),
                                language = item.language,
                                pronunciationScore = syncedScore,
                                practiceCount = existing?.practiceCount ?: 1,
                                remoteId = item.id,
                                lastPracticedAt = syncedTimestamp,
                                nextReviewAt = existing?.nextReviewAt ?: System.currentTimeMillis(),
                                intervalDays = existing?.intervalDays ?: 1,
                                createdAt = existing?.createdAt?.takeIf { it > 0L } ?: syncedTimestamp,
                                successfulPracticeCount = existing?.successfulPracticeCount
                                    ?: if (syncedScore >= 70) 1 else 0,
                                consecutiveCorrectCount = existing?.consecutiveCorrectCount ?: 0,
                                averagePronunciationScore = existing?.averagePronunciationScore
                                    ?.takeIf { it > 0 } ?: syncedScore
                            )
                        }
                        if (localWords.isNotEmpty()) {
                            dao.insertOrUpdateAll(localWords)
                        }
                    }
                    items
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addVocabItem(
        word: String,
        translation: String,
        phonetic: String,
        language: String,
        pronunciationScore: Long,
        practiceMode: PracticeMode = PracticeMode.COACH
    ): Result<String> {
        val masteryInt = masteryLevelForScore(pronunciationScore.toInt())
        val existingLocal = localDao?.findByWordAndLanguage(word, language)
        val clampedAttemptScore = pronunciationScore.toInt().coerceIn(0, 100)
        val effectiveMastery = maxOf(existingLocal?.masteryLevel ?: 1, masteryInt)
        val effectiveScore = maxOf(existingLocal?.pronunciationScore ?: 0, clampedAttemptScore)
        val newlyMastered = clampedAttemptScore >= 85 &&
            (existingLocal == null || (existingLocal.pronunciationScore < 85 && existingLocal.masteryLevel < 4))

        val nowMs = System.currentTimeMillis()
        val schedule = SpacedRepetitionScheduler.computeScheduleForScore(
            currentMastery = effectiveMastery,
            currentIntervalDays = existingLocal?.intervalDays ?: 1,
            pronunciationScore = clampedAttemptScore,
            nowMs = nowMs
        )

        // Persist immediately to Room so offline practice updates VocabularyWord and logs frequency atomically.
        val remembered = clampedAttemptScore >= 70
        localDao?.let { dao ->
            if (existingLocal != null) {
                val mergedTranslation = translation.ifBlank { existingLocal.translation }
                val mergedPhonetics = phonetic.ifBlank { existingLocal.phonetics }
                if (mergedTranslation != existingLocal.translation || mergedPhonetics != existingLocal.phonetics) {
                    dao.updateWord(
                        existingLocal.copy(
                            translation = mergedTranslation,
                            phonetics = mergedPhonetics
                        )
                    )
                }
                dao.recordPracticeWithLog(
                    id = existingLocal.id,
                    masteryLevel = effectiveMastery,
                    pronunciationScore = effectiveScore,
                    remembered = remembered,
                    practiceMode = practiceMode,
                    practicedAt = nowMs,
                    nextReviewAt = schedule.nextReviewAtMs,
                    intervalDays = schedule.nextIntervalDays,
                    attemptScore = clampedAttemptScore
                )
            } else {
                val insertedId = dao.insertOrUpdate(
                    VocabularyWord(
                        word = word,
                        translation = translation,
                        phonetics = phonetic,
                        masteryLevel = effectiveMastery,
                        language = language,
                        pronunciationScore = effectiveScore,
                        practiceCount = 1,
                        remoteId = "",
                        lastPracticedAt = nowMs,
                        nextReviewAt = schedule.nextReviewAtMs,
                        intervalDays = schedule.nextIntervalDays,
                        createdAt = nowMs,
                        successfulPracticeCount = if (remembered) 1 else 0,
                        consecutiveCorrectCount = if (remembered) 1 else 0,
                        averagePronunciationScore = clampedAttemptScore
                    )
                ).toInt()
                dao.insertPracticeLogInternal(
                    VocabularyPracticeLog(
                        wordId = insertedId,
                        practicedAt = nowMs,
                        pronunciationScore = clampedAttemptScore,
                        masteryLevelAfter = effectiveMastery,
                        remembered = remembered,
                        practiceMode = practiceMode
                    )
                )
            }
        }

        if (!isCloudSignedIn) {
            val current = localProfileFlow.value
            val nextAvg = if (current.avgPronunciationScore <= 0L) {
                clampedAttemptScore.toLong()
            } else {
                (current.avgPronunciationScore + clampedAttemptScore.toLong()) / 2L
            }
            localProfileFlow.value = current.copy(
                wordsMastered = current.wordsMastered + if (newlyMastered) 1L else 0L,
                totalMinutesPracticed = current.totalMinutesPracticed + 1L,
                avgPronunciationScore = nextAvg
            )
            return Result.success(existingLocal?.remoteId.orEmpty())
        }
        val uid = auth?.currentUser?.uid
            ?: return Result.success(existingLocal?.remoteId.orEmpty())
        val firestore = db!!
        val docId = existingLocal?.remoteId?.takeIf { it.isNotBlank() }
            ?: "vocab_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val docRef = firestore.collection("users").document(uid).collection("vocab").document(docId)
        val payload = mutableMapOf<String, Any>(
            "userId" to uid,
            "word" to word,
            "translation" to translation,
            "language" to language,
            "masteryLevel" to effectiveMastery.toLong(),
            "pronunciationScore" to effectiveScore.toLong(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (existingLocal?.remoteId.isNullOrBlank()) {
            payload["createdAt"] = FieldValue.serverTimestamp()
        }
        if (phonetic.isNotBlank()) {
            payload["phonetic"] = phonetic
        }
        return try {
            docRef.set(payload, com.google.firebase.firestore.SetOptions.merge()).await()
            localDao?.let { dao ->
                val latestLocal = dao.findByWordAndLanguage(word, language)
                if (latestLocal != null && latestLocal.remoteId.isBlank()) {
                    dao.updateWord(latestLocal.copy(remoteId = docId))
                }
            }
            // Increment mastered words only when a word newly achieves mastery
            if (newlyMastered) {
                val userDoc = db.collection("users").document(uid)
                if (userDoc.get().await().exists()) {
                    userDoc.update(
                        mapOf(
                            "wordsMastered" to FieldValue.increment(1),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun recordFlashcardMasteryReview(localWord: VocabularyWord, remembered: Boolean): Result<Unit> {
        val nowMs = System.currentTimeMillis()
        val schedule = SpacedRepetitionScheduler.computeNextSchedule(
            currentMastery = localWord.masteryLevel,
            currentIntervalDays = localWord.intervalDays,
            remembered = remembered,
            nowMs = nowMs
        )
        val nextLevel = schedule.nextMasteryLevel
        val adjustedScore = if (remembered) {
            maxOf(localWord.pronunciationScore, nextLevel * 19).coerceIn(0, 100)
        } else {
            minOf(localWord.pronunciationScore, 65).coerceIn(0, 100)
        }

        localDao?.recordPracticeWithLog(
            id = localWord.id,
            masteryLevel = nextLevel,
            pronunciationScore = adjustedScore,
            remembered = remembered,
            practiceMode = PracticeMode.FLASHCARD,
            practicedAt = nowMs,
            nextReviewAt = schedule.nextReviewAtMs,
            intervalDays = schedule.nextIntervalDays
        )

        val uid = if (isCloudSignedIn) auth?.currentUser?.uid else null
        if (uid == null || localWord.remoteId.isBlank()) return Result.success(Unit)
        val docRef = db!!.collection("users").document(uid).collection("vocab").document(localWord.remoteId)
        return try {
            docRef.update(
                mapOf(
                    "masteryLevel" to nextLevel.toLong(),
                    "pronunciationScore" to adjustedScore.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateLocalVocabWord(word: VocabularyWord): Result<Unit> {
        val cleanedWord = word.word.trim()
        if (cleanedWord.isBlank()) {
            return Result.failure(IllegalArgumentException("Word cannot be blank"))
        }
        val updated = word.copy(
            word = cleanedWord,
            translation = word.translation.trim(),
            phonetics = word.phonetics.trim(),
            language = word.language.trim().ifBlank { "Japanese" },
            masteryLevel = word.masteryLevel.coerceIn(1, 5)
        )
        localDao?.updateWord(updated)

        val uid = if (isCloudSignedIn) auth?.currentUser?.uid else null
        if (uid == null || updated.remoteId.isBlank()) return Result.success(Unit)
        val docRef = db!!.collection("users").document(uid).collection("vocab").document(updated.remoteId)
        return try {
            docRef.update(
                mapOf(
                    "word" to updated.word,
                    "translation" to updated.translation,
                    "phonetic" to updated.phonetics,
                    "language" to updated.language,
                    "masteryLevel" to updated.masteryLevel.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteLocalVocabWord(word: VocabularyWord): Result<Unit> {
        if (word.id > 0) {
            localDao?.deleteWordById(word.id)
        } else {
            localDao?.deleteWord(word)
        }

        val uid = if (isCloudSignedIn) auth?.currentUser?.uid else null
        if (uid == null || word.remoteId.isBlank()) return Result.success(Unit)
        val docRef = db!!.collection("users").document(uid).collection("vocab").document(word.remoteId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateVocabScore(vocabId: String, newScore: Long): Result<Unit> {
        val newLevel = masteryLevelForScore(newScore.toInt()).toLong()
        if (!isCloudSignedIn) {
            localDao?.findByRemoteId(vocabId)?.let { localWord ->
                val nowMs = System.currentTimeMillis()
                val schedule = SpacedRepetitionScheduler.computeScheduleForScore(
                    currentMastery = newLevel.toInt(),
                    currentIntervalDays = localWord.intervalDays,
                    pronunciationScore = newScore.toInt(),
                    nowMs = nowMs
                )
                localDao.recordPracticeWithLog(
                    id = localWord.id,
                    masteryLevel = newLevel.toInt(),
                    pronunciationScore = newScore.toInt().coerceIn(0, 100),
                    remembered = newScore >= 70L,
                    practiceMode = PracticeMode.SCORE_UPDATE,
                    practicedAt = nowMs,
                    nextReviewAt = schedule.nextReviewAtMs,
                    intervalDays = schedule.nextIntervalDays
                )
            }
            return Result.success(Unit)
        }
        val uid = requireUserId()
        val docRef = db!!.collection("users").document(uid).collection("vocab").document(vocabId)
        return try {
            docRef.update(
                mapOf(
                    "pronunciationScore" to newScore,
                    "masteryLevel" to newLevel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            localDao?.findByRemoteId(vocabId)?.let { localWord ->
                val nowMs = System.currentTimeMillis()
                val schedule = SpacedRepetitionScheduler.computeScheduleForScore(
                    currentMastery = newLevel.toInt(),
                    currentIntervalDays = localWord.intervalDays,
                    pronunciationScore = newScore.toInt(),
                    nowMs = nowMs
                )
                localDao.recordPracticeWithLog(
                    id = localWord.id,
                    masteryLevel = newLevel.toInt(),
                    pronunciationScore = newScore.toInt().coerceIn(0, 100),
                    remembered = newScore >= 70L,
                    practiceMode = PracticeMode.SCORE_UPDATE,
                    practicedAt = nowMs,
                    nextReviewAt = schedule.nextReviewAtMs,
                    intervalDays = schedule.nextIntervalDays
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    companion object {
        fun masteryLevelForScore(score: Int): Int = when {
            score >= 95 -> 5
            score >= 85 -> 4
            score >= 75 -> 3
            score >= 60 -> 2
            else -> 1
        }

        fun tierKeyForXp(xp: Long): String = when {
            xp >= 2500 -> "Black Belt Sensei"
            xp >= 1500 -> "Gold Tier"
            xp >= 800 -> "Silver Tier"
            xp >= 300 -> "Bronze Tier"
            else -> "White Belt"
        }
    }

    fun observeSessions(): Flow<List<PracticeSession>> = flow {
        if (!isCloudSignedIn) {
            emitAll(localSessionsFlow)
            return@flow
        }
        val uid = auth?.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/sessions"
        emitAll(
            db!!.collection("users").document(uid).collection("sessions")
                .snapshots()
                .map { snapshot -> snapshot.toObjects(PracticeSession::class.java) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun logSession(
        scenarioTitle: String,
        language: String,
        turnsCount: Long,
        avgScore: Long,
        feedbackSummary: String
    ): Result<String> {
        val sessionId = "sess_${System.currentTimeMillis()}"
        if (!isCloudSignedIn) {
            val newSession = PracticeSession(
                id = sessionId,
                userId = "guest_local",
                scenarioTitle = scenarioTitle,
                language = language,
                turnsCount = turnsCount,
                avgScore = avgScore,
                feedbackSummary = feedbackSummary.take(1500)
            )
            localSessionsFlow.value = listOf(newSession) + localSessionsFlow.value
            val current = localProfileFlow.value
            localProfileFlow.value = current.copy(
                totalMinutesPracticed = current.totalMinutesPracticed + 2L.coerceAtLeast(turnsCount),
                avgPronunciationScore = avgScore
            )
            return Result.success(sessionId)
        }
        val uid = requireUserId()
        val firestore = db!!
        val docRef = firestore.collection("users").document(uid).collection("sessions").document(sessionId)
        val payload = mapOf(
            "userId" to uid,
            "scenarioTitle" to scenarioTitle,
            "language" to language,
            "turnsCount" to turnsCount,
            "avgScore" to avgScore,
            "feedbackSummary" to feedbackSummary.take(1500),
            "createdAt" to FieldValue.serverTimestamp()
        )
        return try {
            docRef.set(payload).await()
            // Update user practice minutes and streak if profile exists
            val userDoc = db.collection("users").document(uid)
            if (userDoc.get().await().exists()) {
                userDoc.update(
                    mapOf(
                        "totalMinutesPracticed" to FieldValue.increment(2L.coerceAtLeast(turnsCount)),
                        "avgPronunciationScore" to avgScore,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(sessionId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeLeaderboard(language: String = "All"): Flow<List<LeaderboardEntry>> = flow {
        if (!isCloudSignedIn) {
            emitAll(
                localProfileFlow.map { profile ->
                    val myXp = (profile.wordsMastered * 50L) + (profile.totalMinutesPracticed * 20L)
                    val myTier = tierKeyForXp(myXp)
                    val me = LeaderboardEntry(
                        userId = profile.userId,
                        displayName = profile.displayName.ifBlank { defaultStudentName },
                        targetLanguage = profile.targetLanguage,
                        leagueTier = myTier,
                        totalXp = myXp,
                        streakDays = profile.currentStreak,
                        avgAccuracy = profile.avgPronunciationScore
                    )
                    val combined = listOf(me)
                    val filtered = if (language == "All") combined else combined.filter {
                        it.targetLanguage.equals(language, ignoreCase = true)
                    }
                    filtered.sortedByDescending { it.totalXp }
                }
            )
            return@flow
        }
        val path = "leaderboard"
        emitAll(
            db!!.collection("leaderboard")
                .snapshots()
                .map { snapshot ->
                    val list = snapshot.toObjects(LeaderboardEntry::class.java)
                    val filtered = if (language == "All") list else list.filter { it.targetLanguage.equals(language, ignoreCase = true) }
                    filtered.sortedByDescending { it.totalXp }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun syncLeaderboardEntry(
        profile: UserProfile,
        additionalXp: Long = 0L
    ): Result<Unit> {
        if (!isCloudSignedIn) return Result.success(Unit)
        val uid = requireUserId()
        val docRef = db!!.collection("leaderboard").document(uid)
        return try {
            val existingSnap = docRef.get().await()
            val currentXp = if (existingSnap.exists()) {
                existingSnap.getLong("totalXp") ?: 0L
            } else {
                (profile.wordsMastered * 50L) + (profile.totalMinutesPracticed * 20L)
            }
            val newXp = currentXp + additionalXp
            val tier = tierKeyForXp(newXp)
            val payload = mapOf(
                "userId" to uid,
                "displayName" to (profile.displayName.ifBlank { defaultStudentName }),
                "targetLanguage" to profile.targetLanguage,
                "leagueTier" to tier,
                "totalXp" to newXp,
                "streakDays" to profile.currentStreak,
                "avgAccuracy" to profile.avgPronunciationScore,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

}

private fun resolveFirestore(context: Context): FirebaseFirestore? {
    if (FirebaseApp.getApps(context).isEmpty()) return null
    val databaseId = context.getString(R.string.firestore_database_id)
    if (databaseId.isBlank()) return null
    return runCatching { FirebaseFirestore.getInstance(databaseId) }.getOrNull()
}
