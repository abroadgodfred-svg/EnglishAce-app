package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VocabDao {
    @Query("SELECT * FROM vocab_words ORDER BY word ASC")
    fun observeAllWords(): Flow<List<VocabWordEntity>>

    @Query("SELECT * FROM vocab_words WHERE isBookmarked = 1 ORDER BY word ASC")
    fun observeBookmarkedWords(): Flow<List<VocabWordEntity>>

    @Query("SELECT * FROM vocab_words WHERE masteryLevel < 3 AND nextReviewAt <= :now ORDER BY masteryLevel ASC, nextReviewAt ASC")
    fun observeDueWords(now: Long): Flow<List<VocabWordEntity>>

    @Query("SELECT COUNT(*) FROM vocab_words")
    suspend fun getWordCount(): Int

    @Query("SELECT * FROM vocab_words ORDER BY id ASC")
    suspend fun getAllWordsOnce(): List<VocabWordEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(words: List<VocabWordEntity>)

    @Query("UPDATE vocab_words SET isBookmarked = :bookmarked WHERE id = :id")
    suspend fun setBookmarked(id: Int, bookmarked: Boolean)

    @Query(
        """
        UPDATE vocab_words
        SET masteryLevel = :masteryLevel,
            timesReviewed = :timesReviewed,
            timesCorrect = :timesCorrect,
            nextReviewAt = :nextReviewAt,
            lastReviewedAt = :lastReviewedAt
        WHERE id = :id
        """
    )
    suspend fun updateMastery(
        id: Int,
        masteryLevel: Int,
        timesReviewed: Int,
        timesCorrect: Int,
        nextReviewAt: Long,
        lastReviewedAt: Long
    )

    @Query(
        """
        UPDATE vocab_words
        SET masteryLevel = 0,
            timesReviewed = 0,
            timesCorrect = 0,
            nextReviewAt = 0,
            lastReviewedAt = 0
        """
    )
    suspend fun resetAllMastery()
}

@Dao
interface GrammarDao {
    @Query("SELECT * FROM grammar_lessons ORDER BY id ASC")
    fun observeAllLessons(): Flow<List<GrammarLessonEntity>>

    @Query("SELECT * FROM grammar_lessons WHERE id = :id")
    fun observeLessonById(id: Int): Flow<GrammarLessonEntity?>

    @Query("SELECT * FROM grammar_questions WHERE lessonId = :lessonId ORDER BY id ASC")
    suspend fun getQuestionsForLesson(lessonId: Int): List<GrammarQuestionEntity>

    @Query("SELECT * FROM grammar_questions ORDER BY id ASC")
    suspend fun getAllQuestionsOnce(): List<GrammarQuestionEntity>

    @Query("SELECT COUNT(*) FROM grammar_lessons")
    suspend fun getLessonCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLessons(lessons: List<GrammarLessonEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertQuestions(questions: List<GrammarQuestionEntity>)

    @Query("UPDATE grammar_lessons SET isCompleted = :completed, bestScore = :bestScore WHERE id = :lessonId")
    suspend fun updateLessonCompletion(lessonId: Int, completed: Boolean, bestScore: Int)

    @Query("UPDATE grammar_lessons SET isCompleted = 0, bestScore = 0")
    suspend fun resetAllLessons()
}

@Dao
interface ProgressDao {
    @Query("SELECT * FROM user_progress WHERE id = 1")
    fun observeUserProgress(): Flow<UserProgressEntity?>

    @Query("SELECT * FROM user_progress WHERE id = 1")
    suspend fun getUserProgressOnce(): UserProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserProgress(progress: UserProgressEntity)

    @Query("SELECT * FROM study_sessions ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecentSessions(limit: Int = 20): Flow<List<StudySessionEntity>>

    @Query("SELECT * FROM study_sessions ORDER BY timestamp DESC")
    fun observeAllSessions(): Flow<List<StudySessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: StudySessionEntity)

    @Query("DELETE FROM study_sessions")
    suspend fun clearSessions()
}
