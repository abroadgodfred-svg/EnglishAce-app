package com.example.data.repository

import com.example.data.local.GrammarDao
import com.example.data.local.GrammarLessonEntity
import com.example.data.local.GrammarQuestionEntity
import com.example.data.local.OfflineContentSeed
import com.example.data.local.ProgressDao
import com.example.data.local.StudySessionEntity
import com.example.data.local.UserProgressEntity
import com.example.data.local.VocabDao
import com.example.data.local.VocabWordEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class EnglishAceRepository(
    private val vocabDao: VocabDao,
    private val grammarDao: GrammarDao,
    private val progressDao: ProgressDao
) {
    val allWords: Flow<List<VocabWordEntity>> = vocabDao.observeAllWords()
    val bookmarkedWords: Flow<List<VocabWordEntity>> = vocabDao.observeBookmarkedWords()
    val allLessons: Flow<List<GrammarLessonEntity>> = grammarDao.observeAllLessons()
    val userProgress: Flow<UserProgressEntity> = progressDao.observeUserProgress().map {
        it ?: UserProgressEntity()
    }
    val recentSessions: Flow<List<StudySessionEntity>> = progressDao.observeRecentSessions(25)
    val allSessions: Flow<List<StudySessionEntity>> = progressDao.observeAllSessions()

    fun observeDueWords(now: Long = System.currentTimeMillis()): Flow<List<VocabWordEntity>> =
        vocabDao.observeDueWords(now)

    fun observeLessonById(id: Int): Flow<GrammarLessonEntity?> = grammarDao.observeLessonById(id)

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (vocabDao.getWordCount() == 0) {
            vocabDao.insertAll(OfflineContentSeed.vocabWords)
        }
        if (grammarDao.getLessonCount() == 0) {
            grammarDao.insertLessons(OfflineContentSeed.grammarLessons)
            grammarDao.insertQuestions(OfflineContentSeed.grammarQuestions)
        }
        if (progressDao.getUserProgressOnce() == null) {
            progressDao.upsertUserProgress(
                UserProgressEntity(
                    id = 1,
                    totalXp = 0,
                    dailyGoalXp = 50,
                    streakDays = 1,
                    lastStudyDateKey = todayDateKey(),
                    preferredAccent = "US"
                )
            )
        }
    }

    suspend fun toggleBookmark(word: VocabWordEntity) = withContext(Dispatchers.IO) {
        vocabDao.setBookmarked(word.id, !word.isBookmarked)
    }

    suspend fun recordFlashcardReview(word: VocabWordEntity, remembered: Boolean) =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val newMastery = if (remembered) {
                (word.masteryLevel + 1).coerceAtMost(3)
            } else {
                (word.masteryLevel - 1).coerceAtLeast(1)
            }
            val intervalMillis = when {
                !remembered -> 4L * 60L * 60L * 1000L // 4 hours
                newMastery == 1 -> 12L * 60L * 60L * 1000L // 12 hours
                newMastery == 2 -> 3L * 24L * 60L * 60L * 1000L // 3 days
                else -> 14L * 24L * 60L * 60L * 1000L // 14 days
            }
            vocabDao.updateMastery(
                id = word.id,
                masteryLevel = newMastery,
                timesReviewed = word.timesReviewed + 1,
                timesCorrect = word.timesCorrect + if (remembered) 1 else 0,
                nextReviewAt = now + intervalMillis,
                lastReviewedAt = now
            )
            val xp = if (remembered) 8 else 3
            addXpAndUpdateStreak(xp)
        }

    suspend fun logFlashcardDeckCompletion(reviewedCount: Int, masteredCount: Int) =
        withContext(Dispatchers.IO) {
            if (reviewedCount <= 0) return@withContext
            val bonusXp = 10 + masteredCount * 2
            progressDao.insertSession(
                StudySessionEntity(
                    dateKey = todayDateKey(),
                    mode = "FLASHCARDS",
                    title = "Flashcard Deck Review",
                    score = masteredCount,
                    totalQuestions = reviewedCount,
                    xpEarned = bonusXp
                )
            )
            addXpAndUpdateStreak(bonusXp)
        }

    suspend fun getQuestionsForLesson(lessonId: Int): List<GrammarQuestionEntity> =
        withContext(Dispatchers.IO) {
            grammarDao.getQuestionsForLesson(lessonId)
        }

    suspend fun getAllQuestionsOnce(): List<GrammarQuestionEntity> =
        withContext(Dispatchers.IO) {
            grammarDao.getAllQuestionsOnce()
        }

    suspend fun getAllWordsOnce(): List<VocabWordEntity> =
        withContext(Dispatchers.IO) {
            vocabDao.getAllWordsOnce()
        }

    suspend fun recordGrammarLessonResult(
        lesson: GrammarLessonEntity,
        correctCount: Int,
        totalCount: Int
    ) = withContext(Dispatchers.IO) {
        val percent = if (totalCount > 0) (correctCount * 100) / totalCount else 0
        val newBest = maxOf(lesson.bestScore, percent)
        val completed = lesson.isCompleted || percent >= 50
        grammarDao.updateLessonCompletion(lesson.id, completed, newBest)

        val xpEarned = correctCount * 12 + if (percent >= 75) 15 else 5
        progressDao.insertSession(
            StudySessionEntity(
                dateKey = todayDateKey(),
                mode = "GRAMMAR_LESSON",
                title = lesson.title,
                score = correctCount,
                totalQuestions = totalCount,
                xpEarned = xpEarned
            )
        )
        addXpAndUpdateStreak(xpEarned)
    }

    suspend fun recordPracticeSession(
        mode: String,
        title: String,
        score: Int,
        totalQuestions: Int,
        xpEarned: Int
    ) = withContext(Dispatchers.IO) {
        progressDao.insertSession(
            StudySessionEntity(
                dateKey = todayDateKey(),
                mode = mode,
                title = title,
                score = score,
                totalQuestions = totalQuestions,
                xpEarned = xpEarned
            )
        )
        addXpAndUpdateStreak(xpEarned)
    }

    suspend fun updateDailyGoal(goalXp: Int) = withContext(Dispatchers.IO) {
        val current = progressDao.getUserProgressOnce() ?: UserProgressEntity()
        progressDao.upsertUserProgress(current.copy(dailyGoalXp = goalXp))
    }

    suspend fun updatePreferredAccent(accent: String) = withContext(Dispatchers.IO) {
        val current = progressDao.getUserProgressOnce() ?: UserProgressEntity()
        progressDao.upsertUserProgress(current.copy(preferredAccent = accent))
    }

    suspend fun resetAllProgress() = withContext(Dispatchers.IO) {
        vocabDao.resetAllMastery()
        grammarDao.resetAllLessons()
        progressDao.clearSessions()
        val current = progressDao.getUserProgressOnce() ?: UserProgressEntity()
        progressDao.upsertUserProgress(
            current.copy(
                totalXp = 0,
                streakDays = 1,
                lastStudyDateKey = todayDateKey()
            )
        )
    }

    private suspend fun addXpAndUpdateStreak(xpDelta: Int) {
        val today = todayDateKey()
        val yesterday = yesterdayDateKey()
        val current = progressDao.getUserProgressOnce() ?: UserProgressEntity(lastStudyDateKey = today)
        val nextStreak = when (current.lastStudyDateKey) {
            today -> current.streakDays.coerceAtLeast(1)
            yesterday -> current.streakDays + 1
            "" -> 1
            else -> 1
        }
        progressDao.upsertUserProgress(
            current.copy(
                totalXp = current.totalXp + xpDelta,
                streakDays = nextStreak,
                lastStudyDateKey = today
            )
        )
    }

    companion object {
        fun todayDateKey(): String {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return fmt.format(Calendar.getInstance().time)
        }

        fun yesterdayDateKey(): String {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -1)
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return fmt.format(cal.time)
        }

        fun lastNDaysKeys(days: Int = 7): List<Pair<String, String>> {
            val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val labelFmt = SimpleDateFormat("EEE", Locale.US)
            val result = mutableListOf<Pair<String, String>>()
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -(days - 1))
            repeat(days) {
                val date = cal.time
                result.add(keyFmt.format(date) to labelFmt.format(date).take(2))
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
            return result
        }
    }
}
