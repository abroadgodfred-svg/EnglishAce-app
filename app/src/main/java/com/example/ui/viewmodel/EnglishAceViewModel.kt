package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.OfflinePronouncer
import com.example.audio.TtsStatus
import com.example.data.local.GrammarLessonEntity
import com.example.data.local.GrammarQuestionEntity
import com.example.data.local.StudySessionEntity
import com.example.data.local.UserProgressEntity
import com.example.data.local.VocabWordEntity
import com.example.data.repository.EnglishAceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class VocabFilter(val label: String) {
    ALL("All"),
    DUE("Due Review"),
    BOOKMARKS("Saved"),
    B1("B1"),
    B2("B2"),
    C1("C1"),
    C2("C2"),
    IDIOMS("Idioms"),
    PHRASAL("Phrasal Verbs"),
    ACADEMIC("Academic"),
    BUSINESS("Business"),
    LITERARY("Literary")
}

data class CefrStat(
    val level: String,
    val mastered: Int,
    val total: Int
)

data class DailyXpPoint(
    val dateKey: String,
    val dayLabel: String,
    val xp: Int
)

data class HomeUiState(
    val isLoaded: Boolean = false,
    val userProgress: UserProgressEntity = UserProgressEntity(),
    val wordOfTheDay: VocabWordEntity? = null,
    val dueWordsCount: Int = 0,
    val masteredWordsCount: Int = 0,
    val totalWordsCount: Int = 0,
    val completedLessonsCount: Int = 0,
    val totalLessonsCount: Int = 0,
    val todayXp: Int = 0,
    val cefrStats: List<CefrStat> = emptyList(),
    val weeklyXpPoints: List<DailyXpPoint> = emptyList(),
    val recentSessions: List<StudySessionEntity> = emptyList()
)

data class FlashcardSessionState(
    val deckTitle: String = "Spaced Repetition Deck",
    val cards: List<VocabWordEntity> = emptyList(),
    val currentIndex: Int = 0,
    val isFlipped: Boolean = false,
    val rememberedCount: Int = 0,
    val reviewAgainCount: Int = 0,
    val isComplete: Boolean = false
)

data class ArenaQuestion(
    val id: Int,
    val badge: String,
    val prompt: String,
    val sentenceContext: String?,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val audioWord: String? = null
)

data class QuizSessionState(
    val title: String = "",
    val mode: String = "",
    val lessonRef: GrammarLessonEntity? = null,
    val questions: List<ArenaQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOption: Int? = null,
    val isChecked: Boolean = false,
    val correctCount: Int = 0,
    val isComplete: Boolean = false,
    val lastEarnedXp: Int = 0
)

data class WordBuilderPuzzle(
    val wordEntity: VocabWordEntity,
    val targetUpper: String,
    val scrambledLetters: List<Char>
)

data class WordBuilderState(
    val puzzles: List<WordBuilderPuzzle> = emptyList(),
    val currentIndex: Int = 0,
    val pickedTileIndices: List<Int> = emptyList(),
    val isChecked: Boolean = false,
    val isCorrect: Boolean = false,
    val hintUsed: Boolean = false,
    val score: Int = 0,
    val isComplete: Boolean = false,
    val earnedXp: Int = 0
) {
    val currentPuzzle: WordBuilderPuzzle?
        get() = puzzles.getOrNull(currentIndex)

    val assembledText: String
        get() {
            val puzzle = currentPuzzle ?: return ""
            return pickedTileIndices.mapNotNull { idx ->
                puzzle.scrambledLetters.getOrNull(idx)
            }.joinToString("")
        }
}

class EnglishAceViewModel(
    private val repository: EnglishAceRepository,
    private val pronouncer: OfflinePronouncer
) : ViewModel() {

    val ttsStatus: StateFlow<TtsStatus> = pronouncer.status

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _vocabFilter = MutableStateFlow(VocabFilter.ALL)
    val vocabFilter: StateFlow<VocabFilter> = _vocabFilter.asStateFlow()

    private val _grammarDifficultyFilter = MutableStateFlow("All")
    val grammarDifficultyFilter: StateFlow<String> = _grammarDifficultyFilter.asStateFlow()

    val allWords: StateFlow<List<VocabWordEntity>> = repository.allWords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allLessons: StateFlow<List<GrammarLessonEntity>> = repository.allLessons
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredWords: StateFlow<List<VocabWordEntity>> = combine(
        repository.allWords,
        _searchQuery,
        _vocabFilter
    ) { words, query, filter ->
        val now = System.currentTimeMillis()
        val trimmed = query.trim().lowercase()
        words.filter { word ->
            val matchesFilter = when (filter) {
                VocabFilter.ALL -> true
                VocabFilter.DUE -> word.masteryLevel < 3 && word.nextReviewAt <= now
                VocabFilter.BOOKMARKS -> word.isBookmarked
                VocabFilter.B1 -> word.cefrLevel == "B1"
                VocabFilter.B2 -> word.cefrLevel == "B2"
                VocabFilter.C1 -> word.cefrLevel == "C1"
                VocabFilter.C2 -> word.cefrLevel == "C2"
                VocabFilter.IDIOMS -> word.category == "Everyday Idioms"
                VocabFilter.PHRASAL -> word.category == "Phrasal Verbs"
                VocabFilter.ACADEMIC -> word.category == "Academic"
                VocabFilter.BUSINESS -> word.category == "Business"
                VocabFilter.LITERARY -> word.category == "Literary"
            }
            val matchesQuery = trimmed.isEmpty() ||
                word.word.lowercase().contains(trimmed) ||
                word.definition.lowercase().contains(trimmed) ||
                word.synonyms.lowercase().contains(trimmed) ||
                word.category.lowercase().contains(trimmed)
            matchesFilter && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredLessons: StateFlow<List<GrammarLessonEntity>> = combine(
        repository.allLessons,
        _grammarDifficultyFilter
    ) { lessons, diff ->
        if (diff == "All") lessons else lessons.filter { it.difficulty == diff }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val homeState: StateFlow<HomeUiState> = combine(
        repository.allWords,
        repository.allLessons,
        repository.userProgress,
        repository.allSessions
    ) { words, lessons, progress, sessions ->
        pronouncer.setAccent(progress.preferredAccent)
        val now = System.currentTimeMillis()
        val todayKey = EnglishAceRepository.todayDateKey()
        val todayXp = sessions.filter { it.dateKey == todayKey }.sumOf { it.xpEarned }

        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val wod = if (words.isNotEmpty()) words[dayOfYear % words.size] else null

        val cefrLevels = listOf("B1", "B2", "C1", "C2")
        val cefrStats = cefrLevels.map { lvl ->
            val group = words.filter { it.cefrLevel == lvl }
            CefrStat(
                level = lvl,
                mastered = group.count { it.masteryLevel >= 2 },
                total = group.size
            )
        }

        val dayKeys = EnglishAceRepository.lastNDaysKeys(7)
        val xpByDate = sessions.groupBy { it.dateKey }.mapValues { entry ->
            entry.value.sumOf { it.xpEarned }
        }
        val weeklyPoints = dayKeys.map { (key, label) ->
            DailyXpPoint(dateKey = key, dayLabel = label, xp = xpByDate[key] ?: 0)
        }

        HomeUiState(
            isLoaded = words.isNotEmpty(),
            userProgress = progress,
            wordOfTheDay = wod,
            dueWordsCount = words.count { it.masteryLevel < 3 && it.nextReviewAt <= now },
            masteredWordsCount = words.count { it.masteryLevel >= 2 },
            totalWordsCount = words.size,
            completedLessonsCount = lessons.count { it.isCompleted },
            totalLessonsCount = lessons.size,
            todayXp = todayXp,
            cefrStats = cefrStats,
            weeklyXpPoints = weeklyPoints,
            recentSessions = sessions.take(12)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    private val _flashcardState = MutableStateFlow(FlashcardSessionState())
    val flashcardState: StateFlow<FlashcardSessionState> = _flashcardState.asStateFlow()

    private val _quizState = MutableStateFlow(QuizSessionState())
    val quizState: StateFlow<QuizSessionState> = _quizState.asStateFlow()

    private val _wordBuilderState = MutableStateFlow(WordBuilderState())
    val wordBuilderState: StateFlow<WordBuilderState> = _wordBuilderState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun observeLesson(id: Int) = repository.observeLessonById(id)

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setVocabFilter(filter: VocabFilter) {
        _vocabFilter.value = filter
    }

    fun setGrammarDifficultyFilter(difficulty: String) {
        _grammarDifficultyFilter.value = difficulty
    }

    fun pronounce(text: String) {
        pronouncer.speak(text)
    }

    fun toggleBookmark(word: VocabWordEntity) {
        viewModelScope.launch {
            repository.toggleBookmark(word)
        }
    }

    fun updateDailyGoal(goalXp: Int) {
        viewModelScope.launch {
            repository.updateDailyGoal(goalXp)
        }
    }

    fun setPreferredAccent(accent: String) {
        pronouncer.setAccent(accent)
        viewModelScope.launch {
            repository.updatePreferredAccent(accent)
        }
    }

    fun resetProgress() {
        viewModelScope.launch {
            repository.resetAllProgress()
        }
    }

    // --- Flashcards ---
    fun startFlashcardDeck(dueOnly: Boolean = true, bookmarkedOnly: Boolean = false) {
        viewModelScope.launch {
            val all = repository.getAllWordsOnce()
            val now = System.currentTimeMillis()
            val selected = when {
                bookmarkedOnly -> all.filter { it.isBookmarked }.shuffled()
                dueOnly -> {
                    val due = all.filter { it.masteryLevel < 3 && it.nextReviewAt <= now }
                    if (due.isNotEmpty()) due.sortedBy { it.masteryLevel }.take(10)
                    else all.shuffled().take(10)
                }
                else -> all.shuffled().take(10)
            }.ifEmpty { all.shuffled().take(10) }

            val title = when {
                bookmarkedOnly -> "Saved Bookmarks Deck"
                dueOnly -> "Due Review Deck"
                else -> "Mixed Mastery Deck"
            }

            _flashcardState.value = FlashcardSessionState(
                deckTitle = title,
                cards = selected,
                currentIndex = 0,
                isFlipped = false,
                rememberedCount = 0,
                reviewAgainCount = 0,
                isComplete = false
            )
        }
    }

    fun flipFlashcard() {
        val current = _flashcardState.value
        if (!current.isComplete) {
            _flashcardState.value = current.copy(isFlipped = !current.isFlipped)
        }
    }

    fun answerFlashcard(remembered: Boolean) {
        val current = _flashcardState.value
        val card = current.cards.getOrNull(current.currentIndex) ?: return

        val nextRemembered = current.rememberedCount + if (remembered) 1 else 0
        val nextAgain = current.reviewAgainCount + if (!remembered) 1 else 0
        val nextIndex = current.currentIndex + 1
        val finished = nextIndex >= current.cards.size

        _flashcardState.value = current.copy(
            currentIndex = if (finished) current.currentIndex else nextIndex,
            isFlipped = false,
            rememberedCount = nextRemembered,
            reviewAgainCount = nextAgain,
            isComplete = finished
        )

        viewModelScope.launch {
            repository.recordFlashcardReview(card, remembered)
            if (finished) {
                repository.logFlashcardDeckCompletion(
                    reviewedCount = current.cards.size,
                    masteredCount = nextRemembered
                )
            }
        }
    }

    // --- Quizzes (Lesson, Vocab Blitz, Grammar Gauntlet) ---
    fun startLessonQuiz(lesson: GrammarLessonEntity) {
        viewModelScope.launch {
            val raw = repository.getQuestionsForLesson(lesson.id)
            val mapped = raw.map { q ->
                ArenaQuestion(
                    id = q.id,
                    badge = lesson.difficulty,
                    prompt = q.prompt,
                    sentenceContext = q.sentenceWithBlank,
                    options = listOf(q.optionA, q.optionB, q.optionC, q.optionD),
                    correctIndex = q.correctIndex,
                    explanation = q.explanation
                )
            }
            _quizState.value = QuizSessionState(
                title = lesson.title,
                mode = "GRAMMAR_LESSON",
                lessonRef = lesson,
                questions = mapped
            )
        }
    }

    fun startVocabQuiz(questionCount: Int = 8) {
        viewModelScope.launch {
            val words = repository.getAllWordsOnce()
            if (words.size < 4) return@launch
            val picked = words.shuffled().take(questionCount.coerceAtMost(words.size))
            val questions = picked.mapIndexed { idx, target ->
                val distractors = words.filter { it.id != target.id }.shuffled().take(3)
                if (idx % 2 == 0) {
                    // Meaning -> Word
                    val pool = (listOf(target) + distractors).shuffled()
                    ArenaQuestion(
                        id = target.id,
                        badge = "${target.cefrLevel} • ${target.category}",
                        prompt = "Which word or idiom matches this definition?",
                        sentenceContext = "\"${target.definition}\"",
                        options = pool.map { it.word },
                        correctIndex = pool.indexOfFirst { it.id == target.id },
                        explanation = "${target.word} (${target.phonetic}): ${target.usageTip}",
                        audioWord = target.word
                    )
                } else {
                    // Word -> Definition
                    val pool = (listOf(target) + distractors).shuffled()
                    ArenaQuestion(
                        id = target.id,
                        badge = "${target.cefrLevel} • ${target.partOfSpeech}",
                        prompt = "What is the accurate meaning of \"${target.word}\"?",
                        sentenceContext = "Example: ${target.exampleSentence}",
                        options = pool.map { it.definition },
                        correctIndex = pool.indexOfFirst { it.id == target.id },
                        explanation = "Synonyms: ${target.synonyms}. ${target.usageTip}",
                        audioWord = target.word
                    )
                }
            }
            _quizState.value = QuizSessionState(
                title = "Vocabulary Blitz",
                mode = "VOCAB_QUIZ",
                questions = questions
            )
        }
    }

    fun startGrammarGauntlet(questionCount: Int = 10) {
        viewModelScope.launch {
            val allQ = repository.getAllQuestionsOnce().shuffled().take(questionCount)
            val mapped = allQ.map { q ->
                ArenaQuestion(
                    id = q.id,
                    badge = "Grammar Mix",
                    prompt = q.prompt,
                    sentenceContext = q.sentenceWithBlank,
                    options = listOf(q.optionA, q.optionB, q.optionC, q.optionD),
                    correctIndex = q.correctIndex,
                    explanation = q.explanation
                )
            }
            _quizState.value = QuizSessionState(
                title = "Grammar Gauntlet",
                mode = "GRAMMAR_GAUNTLET",
                questions = mapped
            )
        }
    }

    fun selectQuizOption(index: Int) {
        val current = _quizState.value
        if (!current.isChecked && !current.isComplete) {
            _quizState.value = current.copy(selectedOption = index)
        }
    }

    fun checkQuizAnswer() {
        val current = _quizState.value
        val q = current.questions.getOrNull(current.currentIndex) ?: return
        val selected = current.selectedOption ?: return
        if (current.isChecked) return

        val isCorrect = selected == q.correctIndex
        _quizState.value = current.copy(
            isChecked = true,
            correctCount = current.correctCount + if (isCorrect) 1 else 0
        )
    }

    fun advanceQuiz() {
        val current = _quizState.value
        val nextIndex = current.currentIndex + 1
        if (nextIndex < current.questions.size) {
            _quizState.value = current.copy(
                currentIndex = nextIndex,
                selectedOption = null,
                isChecked = false
            )
        } else {
            val xp = current.correctCount * 10 + if (current.correctCount >= current.questions.size / 2) 15 else 5
            _quizState.value = current.copy(
                isComplete = true,
                lastEarnedXp = xp
            )
            viewModelScope.launch {
                val lesson = current.lessonRef
                if (current.mode == "GRAMMAR_LESSON" && lesson != null) {
                    repository.recordGrammarLessonResult(
                        lesson = lesson,
                        correctCount = current.correctCount,
                        totalCount = current.questions.size
                    )
                } else {
                    repository.recordPracticeSession(
                        mode = current.mode,
                        title = current.title,
                        score = current.correctCount,
                        totalQuestions = current.questions.size,
                        xpEarned = xp
                    )
                }
            }
        }
    }

    // --- Word Ace Builder (Offline Spelling Puzzle) ---
    fun startWordBuilder(roundCount: Int = 6) {
        viewModelScope.launch {
            val singleWords = repository.getAllWordsOnce()
                .filter { !it.word.contains(" ") && it.word.length in 5..11 }
                .shuffled()
                .take(roundCount)

            val puzzles = singleWords.map { entity ->
                val upper = entity.word.uppercase()
                var scrambled = upper.toList().shuffled()
                if (scrambled.joinToString("") == upper && upper.length > 1) {
                    scrambled = scrambled.reversed()
                }
                WordBuilderPuzzle(
                    wordEntity = entity,
                    targetUpper = upper,
                    scrambledLetters = scrambled
                )
            }
            _wordBuilderState.value = WordBuilderState(puzzles = puzzles)
        }
    }

    fun pickLetterTile(tileIndex: Int) {
        val current = _wordBuilderState.value
        if (current.isChecked || current.isComplete) return
        if (tileIndex in current.pickedTileIndices) return
        _wordBuilderState.value = current.copy(
            pickedTileIndices = current.pickedTileIndices + tileIndex
        )
    }

    fun removeLastLetterTile() {
        val current = _wordBuilderState.value
        if (current.isChecked || current.pickedTileIndices.isEmpty()) return
        _wordBuilderState.value = current.copy(
            pickedTileIndices = current.pickedTileIndices.dropLast(1)
        )
    }

    fun clearLetterTiles() {
        val current = _wordBuilderState.value
        if (current.isChecked) return
        _wordBuilderState.value = current.copy(pickedTileIndices = emptyList())
    }

    fun revealNextHintLetter() {
        val current = _wordBuilderState.value
        val puzzle = current.currentPuzzle ?: return
        if (current.isChecked || current.isComplete) return

        // Find the first mismatched or next missing position and fill it accurately
        val currentPicked = current.pickedTileIndices.toMutableList()
        val targetChars = puzzle.targetUpper
        // Reset back to longest matching prefix
        var validPrefixLen = 0
        for (i in currentPicked.indices) {
            if (i < targetChars.length && puzzle.scrambledLetters[currentPicked[i]] == targetChars[i]) {
                validPrefixLen++
            } else {
                break
            }
        }
        val cleanPicked = currentPicked.take(validPrefixLen).toMutableList()
        if (cleanPicked.size < targetChars.length) {
            val neededChar = targetChars[cleanPicked.size]
            val candidateIndex = puzzle.scrambledLetters.indices.firstOrNull { idx ->
                idx !in cleanPicked && puzzle.scrambledLetters[idx] == neededChar
            }
            if (candidateIndex != null) {
                cleanPicked.add(candidateIndex)
            }
        }
        _wordBuilderState.value = current.copy(
            pickedTileIndices = cleanPicked,
            hintUsed = true
        )
    }

    fun checkWordBuilderAnswer() {
        val current = _wordBuilderState.value
        val puzzle = current.currentPuzzle ?: return
        if (current.isChecked) return

        val correct = current.assembledText == puzzle.targetUpper
        _wordBuilderState.value = current.copy(
            isChecked = true,
            isCorrect = correct,
            score = current.score + if (correct) 1 else 0
        )
        if (correct) {
            pronouncer.speak(puzzle.wordEntity.word)
        }
    }

    fun nextWordBuilderPuzzle() {
        val current = _wordBuilderState.value
        val nextIndex = current.currentIndex + 1
        if (nextIndex < current.puzzles.size) {
            _wordBuilderState.value = current.copy(
                currentIndex = nextIndex,
                pickedTileIndices = emptyList(),
                isChecked = false,
                isCorrect = false,
                hintUsed = false
            )
        } else {
            val xp = current.score * 12 + 10
            _wordBuilderState.value = current.copy(
                isComplete = true,
                earnedXp = xp
            )
            viewModelScope.launch {
                repository.recordPracticeSession(
                    mode = "WORD_BUILDER",
                    title = "Word Ace Builder",
                    score = current.score,
                    totalQuestions = current.puzzles.size,
                    xpEarned = xp
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        pronouncer.shutdown()
    }

    class Factory(
        private val repository: EnglishAceRepository,
        private val pronouncer: OfflinePronouncer
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return EnglishAceViewModel(repository, pronouncer) as T
        }
    }
}
