package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.MainDestination
import com.example.ui.components.LanguagePickerBottomSheet
import com.example.ui.screens.AskDoubtScreen
import com.example.ui.screens.LiveVoiceTutorScreen
import com.example.ui.screens.NotebookLibraryScreen
import com.example.ui.screens.NotesGeneratorScreen
import com.example.ui.screens.PracticeHubScreen
import com.example.ui.screens.SavedNoteReaderScreen
import com.example.ui.screens.StudyHomeScreen
import com.example.ui.theme.BulldogAiTheme

private data class NavTabSpec(
    val destination: MainDestination,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val NAV_TABS = listOf(
    NavTabSpec(MainDestination.STUDY, Icons.Filled.Home, Icons.Outlined.Home, "nav_study"),
    NavTabSpec(MainDestination.ASK, Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_ask"),
    NavTabSpec(MainDestination.PRACTICE, Icons.Filled.Quiz, Icons.Outlined.Quiz, "nav_practice"),
    NavTabSpec(MainDestination.NOTEBOOK, Icons.Filled.Book, Icons.Outlined.Book, "nav_notebook")
)

@Composable
fun BulldogApp(
    viewModel: BulldogViewModel = viewModel()
) {
    val prefs by viewModel.userPrefs.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val useDarkTheme = prefs.darkModeOverride ?: systemDark

    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val practiceMode by viewModel.practiceMode.collectAsStateWithLifecycle()
    val notebookTab by viewModel.notebookTab.collectAsStateWithLifecycle()
    val selectedSubject by viewModel.selectedSubject.collectAsStateWithLifecycle()
    val speakingId by viewModel.speakingId.collectAsStateWithLifecycle()

    val threads by viewModel.threads.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val quizAttempts by viewModel.quizAttempts.collectAsStateWithLifecycle()
    val flashcardDecks by viewModel.flashcardDecks.collectAsStateWithLifecycle()
    val evaluations by viewModel.evaluations.collectAsStateWithLifecycle()
    val samplePapers by viewModel.samplePapers.collectAsStateWithLifecycle()

    val activeMessages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val chatStreamState by viewModel.chatStreamState.collectAsStateWithLifecycle()
    val notesGenerator by viewModel.notesGenerator.collectAsStateWithLifecycle()
    val selectedSavedNote by viewModel.selectedSavedNote.collectAsStateWithLifecycle()
    val quizState by viewModel.quizState.collectAsStateWithLifecycle()
    val flashcardState by viewModel.flashcardState.collectAsStateWithLifecycle()
    val activeFlashcards by viewModel.activeFlashcards.collectAsStateWithLifecycle()
    val evaluatorState by viewModel.evaluatorState.collectAsStateWithLifecycle()
    val samplePaperState by viewModel.samplePaperState.collectAsStateWithLifecycle()
    val showOfficialPapers by viewModel.showOfficialPapers.collectAsStateWithLifecycle()
    val isLiveVoiceOpen by viewModel.isLiveVoiceOpen.collectAsStateWithLifecycle()
    val isLanguagePickerOpen by viewModel.isLanguagePickerOpen.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbar.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (activeTab != MainDestination.STUDY && !notesGenerator.isVisible && selectedSavedNote == null && !isLiveVoiceOpen) {
        BackHandler { viewModel.selectTab(MainDestination.STUDY) }
    }

    BulldogAiTheme(darkTheme = useDarkTheme) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.statusBars,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    )
                },
                bottomBar = {
                    if (!useRail && !notesGenerator.isVisible && selectedSavedNote == null && !isLiveVoiceOpen) {
                        Column {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                NAV_TABS.forEach { tab ->
                                    val selected = activeTab == tab.destination
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab.destination) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.destination.label
                                            )
                                        },
                                        label = { Text(tab.destination.label, style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.testTag(tab.tag),
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.secondary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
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
                    if (useRail && !notesGenerator.isVisible && selectedSavedNote == null && !isLiveVoiceOpen) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            NAV_TABS.forEach { tab ->
                                val selected = activeTab == tab.destination
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab.destination) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.destination.label
                                        )
                                    },
                                    label = { Text(tab.destination.label) },
                                    modifier = Modifier.testTag(tab.tag),
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.secondaryContainer
                                    )
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when {
                            isLiveVoiceOpen -> LiveVoiceTutorScreen(
                                prefs = prefs,
                                selectedSubject = selectedSubject,
                                onSelectSubject = viewModel::selectSubject,
                                onOpenLanguagePicker = viewModel::openLanguagePicker,
                                onClose = viewModel::closeLiveVoice,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                            )
                            selectedSavedNote != null -> SavedNoteReaderScreen(
                                note = selectedSavedNote!!,
                                speakingId = speakingId,
                                onToggleSpeak = viewModel::toggleSpeak,
                                onCopiedNotice = viewModel::showToast,
                                onClose = viewModel::closeSavedNote,
                                onDelete = viewModel::deleteNote,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                            )
                            notesGenerator.isVisible -> NotesGeneratorScreen(
                                prefs = prefs,
                                state = notesGenerator,
                                speakingId = speakingId,
                                onToggleSpeak = viewModel::toggleSpeak,
                                onCopiedNotice = viewModel::showToast,
                                onUpdateDraft = viewModel::updateNotesDraft,
                                onGenerate = viewModel::generateNotes,
                                onClose = viewModel::closeNotesGenerator,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                            )
                            else -> when (activeTab) {
                                MainDestination.STUDY -> StudyHomeScreen(
                                    prefs = prefs,
                                    selectedSubject = selectedSubject,
                                    isDarkTheme = useDarkTheme,
                                    notesCount = notes.size,
                                    decksCount = flashcardDecks.size,
                                    quizzes = quizAttempts,
                                    papersCount = samplePapers.size,
                                    recentNotes = notes,
                                    onToggleTheme = { viewModel.toggleDarkMode(useDarkTheme) },
                                    onSelectSubject = viewModel::selectSubject,
                                    onUpdateExamDate = viewModel::setBoardExamDate,
                                    onCompleteFocusSession = viewModel::completeFocusSession,
                                    onOpenLanguagePicker = viewModel::openLanguagePicker,
                                    onOpenLiveVoice = viewModel::openLiveVoice,
                                    onOpenAsk = { viewModel.selectTab(MainDestination.ASK) },
                                    onOpenOfficialPapers = viewModel::openOfficialPapers,
                                    onOpenPractice = viewModel::openPractice,
                                    onOpenNotesGenerator = viewModel::openNotesGenerator,
                                    onOpenNotebook = { viewModel.selectTab(MainDestination.NOTEBOOK) },
                                    onOpenSavedNote = viewModel::openSavedNote
                                )
                                MainDestination.ASK -> AskDoubtScreen(
                                    prefs = prefs,
                                    selectedSubject = selectedSubject,
                                    messages = activeMessages,
                                    threads = threads,
                                    streamState = chatStreamState,
                                    speakingId = speakingId,
                                    onSelectSubject = viewModel::selectSubject,
                                    onSelectTutorDepth = viewModel::setTutorDepth,
                                    onOpenLanguagePicker = viewModel::openLanguagePicker,
                                    onOpenLiveVoice = viewModel::openLiveVoice,
                                    onSendDoubt = viewModel::sendDoubt,
                                    onNewChat = viewModel::startNewChat,
                                    onOpenThread = viewModel::openThread,
                                    onDeleteThread = viewModel::deleteThread,
                                    onSaveAnswerToNotebook = viewModel::saveAnswerToNotebook,
                                    onTurnIntoMiniQuiz = viewModel::turnAnswerIntoMiniQuiz,
                                    onToggleSpeak = viewModel::toggleSpeak,
                                    onCopiedNotice = viewModel::showToast,
                                    onStopGeneration = viewModel::stopDoubtGeneration,
                                    onRetryError = viewModel::retryLastDoubt
                                )
                                MainDestination.PRACTICE -> PracticeHubScreen(
                                    prefs = prefs,
                                    practiceMode = practiceMode,
                                    selectedSubject = selectedSubject,
                                    quizState = quizState,
                                    flashcardState = flashcardState,
                                    evaluatorState = evaluatorState,
                                    samplePaperState = samplePaperState,
                                    decks = flashcardDecks,
                                    activeCards = activeFlashcards,
                                    savedPapers = samplePapers,
                                    showOfficialPapers = showOfficialPapers,
                                    onSetShowOfficialPapers = viewModel::setShowOfficialPapers,
                                    onSelectMode = viewModel::selectPracticeMode,
                                    onSelectSubject = viewModel::selectSubject,
                                    onStartQuiz = viewModel::startQuiz,
                                    onSelectQuizOption = viewModel::selectQuizOption,
                                    onMoveQuizQuestion = viewModel::moveQuizQuestion,
                                    onJumpToQuizQuestion = viewModel::jumpToQuizQuestion,
                                    onFinishQuiz = viewModel::finishQuiz,
                                    onRetryWrongQuiz = viewModel::retryWrongQuizQuestions,
                                    onResetQuiz = viewModel::resetQuiz,
                                    onGenerateDeck = viewModel::generateFlashcards,
                                    onOpenDeck = viewModel::openDeck,
                                    onCloseDeck = viewModel::closeDeck,
                                    onMarkCard = viewModel::markFlashcard,
                                    onDeleteDeck = viewModel::deleteDeck,
                                    onEvaluateAnswer = viewModel::evaluateAnswer,
                                    onResetEvaluator = viewModel::resetEvaluator,
                                    onGeneratePaper = viewModel::generateSamplePaper,
                                    onOpenSavedPaper = viewModel::openSavedPaper,
                                    onDeletePaper = viewModel::deleteSamplePaper,
                                    onResetPaper = viewModel::resetSamplePaper
                                )
                                MainDestination.NOTEBOOK -> NotebookLibraryScreen(
                                    activeTab = notebookTab,
                                    notes = notes,
                                    decks = flashcardDecks,
                                    quizzes = quizAttempts,
                                    evaluations = evaluations,
                                    papers = samplePapers,
                                    onSelectTab = viewModel::selectNotebookTab,
                                    onOpenNote = viewModel::openSavedNote,
                                    onDeleteNote = viewModel::deleteNote,
                                    onOpenDeck = viewModel::openDeck,
                                    onDeleteDeck = viewModel::deleteDeck,
                                    onOpenQuiz = viewModel::openSavedQuiz,
                                    onDeleteQuiz = viewModel::deleteQuizAttempt,
                                    onOpenEvaluation = viewModel::openSavedEvaluation,
                                    onDeleteEvaluation = viewModel::deleteEvaluation,
                                    onOpenPaper = viewModel::openSavedPaper,
                                    onDeletePaper = viewModel::deleteSamplePaper,
                                    onLaunchNotesGenerator = { viewModel.openNotesGenerator(selectedSubject, "") },
                                    onLaunchPractice = viewModel::openPractice
                                )
                            }
                        }
                    }
                }
            }

            if (isLanguagePickerOpen) {
                LanguagePickerBottomSheet(
                    selectedLanguage = prefs.language,
                    onSelect = viewModel::setLanguage,
                    onDismiss = viewModel::closeLanguagePicker
                )
            }
        }
    }
}
