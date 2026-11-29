package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.audio.OfflinePronouncer
import com.example.data.local.EnglishAceDatabase
import com.example.data.repository.EnglishAceRepository
import com.example.ui.screens.FlashcardScreen
import com.example.ui.screens.GrammarDetailScreen
import com.example.ui.screens.GrammarScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.QuizArenaScreen
import com.example.ui.screens.VocabularyScreen
import com.example.ui.screens.WordBuilderScreen
import com.example.ui.theme.EnglishAceTheme
import com.example.ui.viewmodel.EnglishAceViewModel

object Routes {
    const val HOME = "home"
    const val VOCABULARY = "vocabulary"
    const val GRAMMAR = "grammar"
    const val PRACTICE = "practice"
    const val FLASHCARDS = "flashcards"
    const val GRAMMAR_DETAIL = "grammar_detail/{lessonId}"
    const val QUIZ_ARENA = "quiz_arena"
    const val WORD_BUILDER = "word_builder"

    fun grammarDetail(lessonId: Int) = "grammar_detail/$lessonId"
}

private data class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topTabs = listOf(
    TopTab(
        route = Routes.HOME,
        label = "Home",
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    TopTab(
        route = Routes.VOCABULARY,
        label = "Vocabulary",
        selectedIcon = Icons.Rounded.Translate,
        unselectedIcon = Icons.Outlined.Translate,
        testTag = "nav_vocab"
    ),
    TopTab(
        route = Routes.GRAMMAR,
        label = "Grammar",
        selectedIcon = Icons.AutoMirrored.Rounded.MenuBook,
        unselectedIcon = Icons.AutoMirrored.Outlined.MenuBook,
        testTag = "nav_grammar"
    ),
    TopTab(
        route = Routes.PRACTICE,
        label = "Practice",
        selectedIcon = Icons.Rounded.School,
        unselectedIcon = Icons.Outlined.School,
        testTag = "nav_practice"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = EnglishAceDatabase.getInstance(applicationContext)
        val repository = EnglishAceRepository(
            vocabDao = db.vocabDao(),
            grammarDao = db.grammarDao(),
            progressDao = db.progressDao()
        )
        val pronouncer = OfflinePronouncer(applicationContext)

        setContent {
            EnglishAceTheme {
                val vm: EnglishAceViewModel = viewModel(
                    factory = EnglishAceViewModel.Factory(repository, pronouncer)
                )
                EnglishAceApp(vm = vm)
            }
        }
    }
}

@Composable
fun EnglishAceApp(vm: EnglishAceViewModel) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route

    val showTopLevelNav = currentRoute in topTabs.map { it.route }

    val homeState by vm.homeState.collectAsStateWithLifecycle()
    val filteredWords by vm.filteredWords.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val vocabFilter by vm.vocabFilter.collectAsStateWithLifecycle()
    val filteredLessons by vm.filteredLessons.collectAsStateWithLifecycle()
    val grammarDiff by vm.grammarDifficultyFilter.collectAsStateWithLifecycle()
    val flashcardState by vm.flashcardState.collectAsStateWithLifecycle()
    val quizState by vm.quizState.collectAsStateWithLifecycle()
    val wordBuilderState by vm.wordBuilderState.collectAsStateWithLifecycle()
    val ttsStatus by vm.ttsStatus.collectAsStateWithLifecycle()

    fun switchTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = if (showTopLevelNav) {
                WindowInsets.safeDrawing
            } else {
                WindowInsets(0, 0, 0, 0)
            },
            bottomBar = {
                if (showTopLevelNav && !useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        topTabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { switchTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelNav && useNavRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding(),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        topTabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { switchTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                state = homeState,
                                ttsStatus = ttsStatus,
                                onPronounce = vm::pronounce,
                                onToggleBookmark = vm::toggleBookmark,
                                onStartDueFlashcards = {
                                    vm.startFlashcardDeck(dueOnly = true, bookmarkedOnly = false)
                                    navController.navigate(Routes.FLASHCARDS)
                                },
                                onStartVocabQuiz = {
                                    vm.startVocabQuiz()
                                    navController.navigate(Routes.QUIZ_ARENA)
                                },
                                onStartGrammarGauntlet = {
                                    vm.startGrammarGauntlet()
                                    navController.navigate(Routes.QUIZ_ARENA)
                                },
                                onStartWordBuilder = {
                                    vm.startWordBuilder()
                                    navController.navigate(Routes.WORD_BUILDER)
                                },
                                onOpenVocabulary = { switchTab(Routes.VOCABULARY) },
                                onOpenGrammar = { switchTab(Routes.GRAMMAR) }
                            )
                        }

                        composable(Routes.VOCABULARY) {
                            VocabularyScreen(
                                words = filteredWords,
                                searchQuery = searchQuery,
                                activeFilter = vocabFilter,
                                accent = homeState.userProgress.preferredAccent,
                                ttsStatus = ttsStatus,
                                onSearchChange = vm::updateSearchQuery,
                                onFilterChange = vm::setVocabFilter,
                                onPronounce = vm::pronounce,
                                onToggleBookmark = vm::toggleBookmark,
                                onStartFlashcards = { bookmarkedOnly ->
                                    vm.startFlashcardDeck(dueOnly = !bookmarkedOnly, bookmarkedOnly = bookmarkedOnly)
                                    navController.navigate(Routes.FLASHCARDS)
                                }
                            )
                        }

                        composable(Routes.GRAMMAR) {
                            GrammarScreen(
                                lessons = filteredLessons,
                                totalCount = homeState.totalLessonsCount,
                                completedCount = homeState.completedLessonsCount,
                                activeDifficulty = grammarDiff,
                                onDifficultyChange = vm::setGrammarDifficultyFilter,
                                onOpenLesson = { lessonId ->
                                    navController.navigate(Routes.grammarDetail(lessonId))
                                }
                            )
                        }

                        composable(Routes.PRACTICE) {
                            PracticeScreen(
                                homeState = homeState,
                                onStartVocabQuiz = {
                                    vm.startVocabQuiz()
                                    navController.navigate(Routes.QUIZ_ARENA)
                                },
                                onStartGrammarGauntlet = {
                                    vm.startGrammarGauntlet()
                                    navController.navigate(Routes.QUIZ_ARENA)
                                },
                                onStartWordBuilder = {
                                    vm.startWordBuilder()
                                    navController.navigate(Routes.WORD_BUILDER)
                                },
                                onSetGoal = vm::updateDailyGoal,
                                onSetAccent = vm::setPreferredAccent,
                                onResetProgress = vm::resetProgress
                            )
                        }

                        composable(Routes.FLASHCARDS) {
                            FlashcardScreen(
                                state = flashcardState,
                                ttsStatus = ttsStatus,
                                accent = homeState.userProgress.preferredAccent,
                                onFlip = vm::flipFlashcard,
                                onAnswer = vm::answerFlashcard,
                                onPronounce = vm::pronounce,
                                onRestartDeck = { vm.startFlashcardDeck(dueOnly = false) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = Routes.GRAMMAR_DETAIL,
                            arguments = listOf(navArgument("lessonId") { type = NavType.IntType })
                        ) { entry ->
                            val lessonId = entry.arguments?.getInt("lessonId") ?: 1
                            val lesson by vm.observeLesson(lessonId).collectAsStateWithLifecycle(initialValue = null)
                            GrammarDetailScreen(
                                lesson = lesson,
                                ttsStatus = ttsStatus,
                                onPronounce = vm::pronounce,
                                onStartDrill = { selectedLesson ->
                                    vm.startLessonQuiz(selectedLesson)
                                    navController.navigate(Routes.QUIZ_ARENA)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.QUIZ_ARENA) {
                            QuizArenaScreen(
                                state = quizState,
                                ttsStatus = ttsStatus,
                                accent = homeState.userProgress.preferredAccent,
                                onSelectOption = vm::selectQuizOption,
                                onCheckAnswer = vm::checkQuizAnswer,
                                onNextQuestion = vm::advanceQuiz,
                                onPronounce = vm::pronounce,
                                onFinish = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.WORD_BUILDER) {
                            WordBuilderScreen(
                                state = wordBuilderState,
                                ttsStatus = ttsStatus,
                                accent = homeState.userProgress.preferredAccent,
                                onPickTile = vm::pickLetterTile,
                                onBackspace = vm::removeLastLetterTile,
                                onClear = vm::clearLetterTiles,
                                onHint = vm::revealNextHintLetter,
                                onCheck = vm::checkWordBuilderAnswer,
                                onNext = vm::nextWordBuilderPuzzle,
                                onPronounce = vm::pronounce,
                                onFinish = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
