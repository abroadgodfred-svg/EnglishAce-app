package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vocab_words")
data class VocabWordEntity(
    @PrimaryKey val id: Int,
    val word: String,
    val phonetic: String,
    val partOfSpeech: String,
    val cefrLevel: String,
    val category: String,
    val definition: String,
    val exampleSentence: String,
    val synonyms: String,
    val antonyms: String,
    val usageTip: String,
    val isBookmarked: Boolean = false,
    val masteryLevel: Int = 0, // 0: New, 1: Learning, 2: Familiar, 3: Mastered
    val timesReviewed: Int = 0,
    val timesCorrect: Int = 0,
    val nextReviewAt: Long = 0L,
    val lastReviewedAt: Long = 0L
)

@Entity(tableName = "grammar_lessons")
data class GrammarLessonEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val subtitle: String,
    val category: String,
    val difficulty: String, // Intermediate, Upper-Intermediate, Advanced
    val estimatedMinutes: Int,
    val explanation: String,
    val formula: String,
    val examplesDelimited: String, // Separated by "||"
    val commonMistake: String,
    val nativeCorrection: String,
    val isCompleted: Boolean = false,
    val bestScore: Int = 0
)

@Entity(tableName = "grammar_questions")
data class GrammarQuestionEntity(
    @PrimaryKey val id: Int,
    val lessonId: Int,
    val prompt: String,
    val sentenceWithBlank: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctIndex: Int,
    val explanation: String
)

@Entity(tableName = "study_sessions")
data class StudySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dateKey: String,
    val mode: String, // FLASHCARDS, VOCAB_QUIZ, GRAMMAR_LESSON, GRAMMAR_GAUNTLET, WORD_BUILDER
    val title: String,
    val score: Int,
    val totalQuestions: Int,
    val xpEarned: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_progress")
data class UserProgressEntity(
    @PrimaryKey val id: Int = 1,
    val totalXp: Int = 0,
    val dailyGoalXp: Int = 50,
    val streakDays: Int = 1,
    val lastStudyDateKey: String = "",
    val preferredAccent: String = "US" // "US" or "UK"
)
