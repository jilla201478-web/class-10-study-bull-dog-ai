package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.BulldogAiRepository
import com.example.data.curriculum.CbseCurriculum
import com.example.data.curriculum.CbseStream
import com.example.data.local.AnswerEvaluationEntity
import com.example.data.local.BulldogDatabase
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatThreadEntity
import com.example.data.local.FlashcardDeckEntity
import com.example.data.local.FlashcardEntity
import com.example.data.local.LocalStudyRepository
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.SamplePaperEntity
import com.example.data.local.StudyNoteEntity
import com.example.data.local.StudyPreferences
import com.example.data.local.StudyUserPrefs
import com.example.data.model.AnswerEvaluationData
import com.example.data.model.GenerationState
import com.example.data.model.IndianLanguage
import com.example.data.model.MainDestination
import com.example.data.model.NoteFormat
import com.example.data.model.NotebookTab
import com.example.data.model.PracticeMode
import com.example.data.model.QuizDifficulty
import com.example.data.model.SamplePaperData
import com.example.data.model.SamplePaperPreset
import com.example.data.model.TutorDepth
import com.example.util.StudySpeechHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "BulldogViewModel"

@OptIn(ExperimentalCoroutinesApi::class)
class BulldogViewModel(application: Application) : AndroidViewModel(application) {

    private val database = BulldogDatabase.getInstance(application)
    private val preferences = StudyPreferences(application)
    private val localRepo = LocalStudyRepository(database.studyDao(), preferences)
    private val aiRepo = BulldogAiRepository()
    private val speechHelper = StudySpeechHelper(application)

    val speakingId: StateFlow<String?> = speechHelper.speakingId

    val userPrefs: StateFlow<StudyUserPrefs> = localRepo.userPrefs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StudyUserPrefs()
    )

    val threads: StateFlow<List<ChatThreadEntity>> = localRepo.threads.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val notes: StateFlow<List<StudyNoteEntity>> = localRepo.notes.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val quizAttempts: StateFlow<List<QuizAttemptEntity>> = localRepo.quizAttempts.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val flashcardDecks: StateFlow<List<FlashcardDeckEntity>> = localRepo.flashcardDecks.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val evaluations: StateFlow<List<AnswerEvaluationEntity>> = localRepo.evaluations.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val samplePapers: StateFlow<List<SamplePaperEntity>> = localRepo.samplePapers.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    private val _activeTab = MutableStateFlow(MainDestination.STUDY)
    val activeTab: StateFlow<MainDestination> = _activeTab.asStateFlow()

    private val _practiceMode = MutableStateFlow(PracticeMode.QUIZ)
    val practiceMode: StateFlow<PracticeMode> = _practiceMode.asStateFlow()

    private val _notebookTab = MutableStateFlow(NotebookTab.NOTES)
    val notebookTab: StateFlow<NotebookTab> = _notebookTab.asStateFlow()

    private val _selectedSubject = MutableStateFlow("Science")
    val selectedSubject: StateFlow<String> = _selectedSubject.asStateFlow()

    private val _showOfficialPapers = MutableStateFlow(true)
    val showOfficialPapers: StateFlow<Boolean> = _showOfficialPapers.asStateFlow()

    // --- Chat ---
    private val _activeThreadId = MutableStateFlow<Long?>(null)
    val activeMessages: StateFlow<List<ChatMessageEntity>> = _activeThreadId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else localRepo.observeMessages(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _chatStreamState = MutableStateFlow<GenerationState>(GenerationState.Idle)
    val chatStreamState: StateFlow<GenerationState> = _chatStreamState.asStateFlow()
    private var chatJob: Job? = null
    private var lastFailedDoubt: Triple<String, Bitmap?, String?>? = null

    // --- Notes ---
    private val _notesGenerator = MutableStateFlow(NotesGeneratorState())
    val notesGenerator: StateFlow<NotesGeneratorState> = _notesGenerator.asStateFlow()

    private val _selectedSavedNote = MutableStateFlow<StudyNoteEntity?>(null)
    val selectedSavedNote: StateFlow<StudyNoteEntity?> = _selectedSavedNote.asStateFlow()

    // --- Practice ---
    private val _quizState = MutableStateFlow<QuizUiState>(QuizUiState.Setup)
    val quizState: StateFlow<QuizUiState> = _quizState.asStateFlow()

    private val _flashcardState = MutableStateFlow<FlashcardUiState>(FlashcardUiState.Hub)
    val flashcardState: StateFlow<FlashcardUiState> = _flashcardState.asStateFlow()

    private val _activeDeckId = MutableStateFlow<Long?>(null)
    val activeFlashcards: StateFlow<List<FlashcardEntity>> = _activeDeckId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else localRepo.observeFlashcards(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _evaluatorState = MutableStateFlow<EvaluatorUiState>(EvaluatorUiState.Idle)
    val evaluatorState: StateFlow<EvaluatorUiState> = _evaluatorState.asStateFlow()

    private val _samplePaperState = MutableStateFlow<SamplePaperUiState>(SamplePaperUiState.Setup)
    val samplePaperState: StateFlow<SamplePaperUiState> = _samplePaperState.asStateFlow()

    private val _isLiveVoiceOpen = MutableStateFlow(false)
    val isLiveVoiceOpen: StateFlow<Boolean> = _isLiveVoiceOpen.asStateFlow()

    private val _isLanguagePickerOpen = MutableStateFlow(false)
    val isLanguagePickerOpen: StateFlow<Boolean> = _isLanguagePickerOpen.asStateFlow()

    private val _snackbar = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbar: SharedFlow<String> = _snackbar.asSharedFlow()

    init {
        viewModelScope.launch {
            localRepo.userPrefs.collect { prefs ->
                speechHelper.setLanguage(prefs.language)
                val subjects = CbseCurriculum.subjectsFor(prefs.cbseClass, prefs.stream)
                if (subjects.none { it.name == _selectedSubject.value }) {
                    _selectedSubject.value = subjects.firstOrNull()?.name ?: "Mathematics"
                }
            }
        }
    }

    override fun onCleared() {
        speechHelper.release()
        super.onCleared()
    }

    fun toggleSpeak(id: String, text: String) {
        speechHelper.toggleSpeak(id, text)
    }

    fun stopSpeaking() {
        speechHelper.stop()
    }

    fun selectTab(tab: MainDestination) {
        _activeTab.value = tab
    }

    fun openPractice(mode: PracticeMode) {
        _practiceMode.value = mode
        _activeTab.value = MainDestination.PRACTICE
    }

    fun openOfficialPapers() {
        _showOfficialPapers.value = true
        _samplePaperState.value = SamplePaperUiState.Setup
        _practiceMode.value = PracticeMode.PAPER
        _activeTab.value = MainDestination.PRACTICE
    }

    fun openAiMockPapers() {
        _showOfficialPapers.value = false
        _practiceMode.value = PracticeMode.PAPER
        _activeTab.value = MainDestination.PRACTICE
    }

    fun setShowOfficialPapers(showOfficial: Boolean) {
        _showOfficialPapers.value = showOfficial
    }

    fun selectPracticeMode(mode: PracticeMode) {
        _practiceMode.value = mode
    }

    fun selectNotebookTab(tab: NotebookTab) {
        _notebookTab.value = tab
    }

    fun selectSubject(subjectName: String) {
        _selectedSubject.value = subjectName
    }

    fun setClassAndStream(cbseClass: Int, stream: CbseStream) {
        viewModelScope.launch {
            localRepo.setClassAndStream(cbseClass, stream)
            val subjects = CbseCurriculum.subjectsFor(cbseClass, stream)
            if (subjects.none { it.name == _selectedSubject.value }) {
                _selectedSubject.value = subjects.firstOrNull()?.name ?: "Mathematics"
            }
        }
    }

    fun toggleDarkMode(currentlyDark: Boolean) {
        viewModelScope.launch { localRepo.toggleDarkMode(currentlyDark) }
    }

    fun setBoardExamDate(epochMillis: Long) {
        viewModelScope.launch {
            localRepo.setBoardExamDate(epochMillis)
            _snackbar.tryEmit("Board exam countdown updated")
        }
    }

    fun setDailyGoal(goal: Int) {
        viewModelScope.launch {
            localRepo.setDailyGoal(goal)
            _snackbar.tryEmit("Daily study goal set to $goal")
        }
    }

    fun setTutorDepth(depth: TutorDepth) {
        viewModelScope.launch { localRepo.setTutorDepth(depth) }
    }

    fun setLanguage(language: IndianLanguage) {
        speechHelper.setLanguage(language)
        viewModelScope.launch {
            localRepo.setLanguage(language)
            _snackbar.tryEmit("Language set to ${language.englishName} (${language.nativeName})")
        }
    }

    fun openLanguagePicker() {
        _isLanguagePickerOpen.value = true
    }

    fun closeLanguagePicker() {
        _isLanguagePickerOpen.value = false
    }

    fun openLiveVoice() {
        speechHelper.stop()
        _isLiveVoiceOpen.value = true
    }

    fun closeLiveVoice() {
        _isLiveVoiceOpen.value = false
    }

    fun completeFocusSession() {
        viewModelScope.launch {
            localRepo.recordActivity(incrementFocus = true)
            _snackbar.tryEmit("Focus sprint complete! Logged to your streak")
        }
    }

    fun showToast(message: String) {
        _snackbar.tryEmit(message)
    }

    // ==================== DOUBT SOLVER CHAT ====================

    fun startNewChat() {
        chatJob?.cancel()
        chatJob = null
        lastFailedDoubt = null
        _activeThreadId.value = null
        _chatStreamState.value = GenerationState.Idle
        speechHelper.stop()
    }

    fun openThread(thread: ChatThreadEntity) {
        _activeThreadId.value = thread.id
        _selectedSubject.value = thread.subject
        _chatStreamState.value = GenerationState.Idle
        _activeTab.value = MainDestination.ASK
    }

    fun deleteThread(threadId: Long) {
        viewModelScope.launch {
            localRepo.deleteThread(threadId)
            if (_activeThreadId.value == threadId) _activeThreadId.value = null
            _snackbar.tryEmit("Chat deleted")
        }
    }

    fun stopDoubtGeneration() {
        chatJob?.cancel()
        chatJob = null
        val partial = (_chatStreamState.value as? GenerationState.Streaming)?.text
        val threadId = _activeThreadId.value
        _chatStreamState.value = GenerationState.Idle
        if (!partial.isNullOrBlank() && threadId != null) {
            viewModelScope.launch {
                localRepo.saveMessage(threadId, "model", partial)
            }
        }
    }

    fun sendDoubt(question: String, attachedBitmap: Bitmap?, savedImagePath: String?) {
        val trimmed = question.trim()
        if (trimmed.isEmpty() && attachedBitmap == null) return
        if (_chatStreamState.value is GenerationState.Loading || _chatStreamState.value is GenerationState.Streaming) return

        val prefs = userPrefs.value
        val subject = _selectedSubject.value
        val displayQuestion = trimmed.ifEmpty { "Please solve the question in this photo." }
        lastFailedDoubt = Triple(trimmed, attachedBitmap, savedImagePath)

        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            _chatStreamState.value = GenerationState.Loading
            try {
                val threadId = _activeThreadId.value ?: localRepo.createThread(
                    title = displayQuestion,
                    subject = subject,
                    cbseClass = prefs.cbseClass,
                    streamId = prefs.stream.id
                ).also { _activeThreadId.value = it }

                val priorHistory = localRepo.getMessagesOnce(threadId)
                localRepo.saveMessage(threadId, "user", displayQuestion, savedImagePath)
                localRepo.recordActivity()

                val reply = aiRepo.streamDoubtReply(
                    cbseClass = prefs.cbseClass,
                    stream = prefs.stream,
                    subject = subject,
                    depth = prefs.tutorDepth,
                    language = prefs.language,
                    history = priorHistory,
                    userQuestion = trimmed,
                    attachedBitmap = attachedBitmap,
                    onDelta = { partial -> _chatStreamState.value = GenerationState.Streaming(partial) }
                )

                if (reply.isNotBlank()) {
                    localRepo.saveMessage(threadId, "model", reply)
                    lastFailedDoubt = null
                    _chatStreamState.value = GenerationState.Idle
                } else {
                    _chatStreamState.value = GenerationState.Error("Bulldog AI returned an empty answer. Please try again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _chatStreamState.value = GenerationState.Error("Response timed out. Tap Try again for a fast retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat generation failed", e)
                _chatStreamState.value = GenerationState.Error(
                    e.localizedMessage ?: "Couldn't reach Gemini right now. Please retry."
                )
            }
        }
    }

    fun retryLastDoubt() {
        val last = lastFailedDoubt
        if (last != null) {
            sendDoubt(last.first, last.second, last.third)
        } else {
            _chatStreamState.value = GenerationState.Idle
        }
    }

    fun saveAnswerToNotebook(title: String, content: String, subject: String) {
        val prefs = userPrefs.value
        viewModelScope.launch {
            localRepo.saveNote(
                title = title.take(64).ifBlank { "$subject Study Answer" },
                subject = subject,
                cbseClass = prefs.cbseClass,
                streamId = prefs.stream.id,
                chapterTopic = "Doubt Solver",
                noteType = "Saved Answer",
                content = content
            )
            _snackbar.tryEmit("Saved to Notebook")
        }
    }

    fun turnAnswerIntoMiniQuiz(subject: String, answerText: String) {
        val prefs = userPrefs.value
        _practiceMode.value = PracticeMode.QUIZ
        _activeTab.value = MainDestination.PRACTICE
        viewModelScope.launch {
            _quizState.value = QuizUiState.Loading(topic = "From Your Doubt", subject = subject)
            try {
                val questions = aiRepo.generateQuiz(
                    cbseClass = prefs.cbseClass,
                    stream = prefs.stream,
                    subject = subject,
                    topic = "Key concept from doubt answer",
                    difficulty = QuizDifficulty.BOARD_LEVEL,
                    questionCount = 3,
                    language = prefs.language,
                    sourceContext = answerText
                )
                _quizState.value = QuizUiState.InProgress(
                    subject = subject,
                    topic = "Doubt Check",
                    difficulty = QuizDifficulty.BOARD_LEVEL,
                    questions = questions,
                    currentIndex = 0
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Mini quiz timed out", e)
                _quizState.value = QuizUiState.Error("Quiz generation timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Mini quiz failed", e)
                _quizState.value = QuizUiState.Error(e.localizedMessage ?: "Couldn't build mini quiz.")
            }
        }
    }

    // ==================== CHAPTER NOTES GENERATOR ====================

    fun openNotesGenerator(prefillSubject: String? = null, prefillTopic: String = "") {
        val subject = prefillSubject ?: _selectedSubject.value
        _notesGenerator.value = NotesGeneratorState(
            isVisible = true,
            subject = subject,
            chapterTopic = prefillTopic,
            format = NoteFormat.SUMMARY,
            generation = GenerationState.Idle,
            isSaved = false
        )
    }

    fun closeNotesGenerator() {
        speechHelper.stop()
        _notesGenerator.update { it.copy(isVisible = false) }
    }

    fun updateNotesDraft(subject: String? = null, topic: String? = null, format: NoteFormat? = null) {
        _notesGenerator.update { current ->
            current.copy(
                subject = subject ?: current.subject,
                chapterTopic = topic ?: current.chapterTopic,
                format = format ?: current.format
            )
        }
    }

    fun generateNotes() {
        val draft = _notesGenerator.value
        val topic = draft.chapterTopic.trim()
        if (topic.isEmpty()) {
            _snackbar.tryEmit("Enter a chapter or topic first")
            return
        }
        val prefs = userPrefs.value
        viewModelScope.launch {
            _notesGenerator.update { it.copy(generation = GenerationState.Loading, isSaved = false) }
            try {
                val result = aiRepo.streamStudyNotes(
                    cbseClass = prefs.cbseClass,
                    stream = prefs.stream,
                    subject = draft.subject,
                    chapterTopic = topic,
                    format = draft.format,
                    language = prefs.language,
                    onDelta = { partial ->
                        _notesGenerator.update { it.copy(generation = GenerationState.Streaming(partial)) }
                    }
                )
                if (result.isNotBlank()) {
                    _notesGenerator.update { it.copy(generation = GenerationState.Success(result)) }
                    localRepo.saveNote(
                        title = "$topic — ${draft.format.label}",
                        subject = draft.subject,
                        cbseClass = prefs.cbseClass,
                        streamId = prefs.stream.id,
                        chapterTopic = topic,
                        noteType = draft.format.label,
                        content = result
                    )
                    _notesGenerator.update { it.copy(isSaved = true) }
                    _snackbar.tryEmit("Notes saved to Notebook")
                } else {
                    _notesGenerator.update { it.copy(generation = GenerationState.Error("Received empty notes. Please retry.")) }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Notes generation timed out", e)
                _notesGenerator.update { it.copy(generation = GenerationState.Error("Note generation timed out. Please try again.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Notes generation failed", e)
                _notesGenerator.update { it.copy(generation = GenerationState.Error(e.localizedMessage ?: "Failed to generate notes.")) }
            }
        }
    }

    fun openSavedNote(note: StudyNoteEntity) {
        _selectedSavedNote.value = note
    }

    fun closeSavedNote() {
        speechHelper.stop()
        _selectedSavedNote.value = null
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch {
            localRepo.deleteNote(noteId)
            if (_selectedSavedNote.value?.id == noteId) _selectedSavedNote.value = null
            _snackbar.tryEmit("Note deleted")
        }
    }

    // ==================== MCQ QUIZ ====================

    fun startQuiz(subject: String, topic: String, difficulty: QuizDifficulty, count: Int) {
        val cleanTopic = topic.trim()
        if (cleanTopic.isEmpty()) {
            _snackbar.tryEmit("Enter a chapter or topic for your quiz")
            return
        }
        val prefs = userPrefs.value
        viewModelScope.launch {
            _quizState.value = QuizUiState.Loading(topic = cleanTopic, subject = subject)
            try {
                val questions = aiRepo.generateQuiz(
                    cbseClass = prefs.cbseClass,
                    stream = prefs.stream,
                    subject = subject,
                    topic = cleanTopic,
                    difficulty = difficulty,
                    questionCount = count,
                    language = prefs.language
                )
                _quizState.value = QuizUiState.InProgress(
                    subject = subject,
                    topic = cleanTopic,
                    difficulty = difficulty,
                    questions = questions,
                    currentIndex = 0
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Quiz timed out", e)
                _quizState.value = QuizUiState.Error("Quiz generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quiz generation failed", e)
                _quizState.value = QuizUiState.Error(e.localizedMessage ?: "Couldn't generate quiz right now. Please retry.")
            }
        }
    }

    fun selectQuizOption(optionIndex: Int) {
        val current = _quizState.value as? QuizUiState.InProgress ?: return
        val q = current.questions[current.currentIndex]
        if (q.selectedIndex != null) return
        val updated = current.questions.toMutableList().apply {
            this[current.currentIndex] = q.copy(selectedIndex = optionIndex)
        }
        _quizState.value = current.copy(questions = updated)
    }

    fun jumpToQuizQuestion(index: Int) {
        val current = _quizState.value as? QuizUiState.InProgress ?: return
        val target = index.coerceIn(0, current.questions.lastIndex)
        _quizState.value = current.copy(currentIndex = target)
    }

    fun moveQuizQuestion(delta: Int) {
        val current = _quizState.value as? QuizUiState.InProgress ?: return
        jumpToQuizQuestion(current.currentIndex + delta)
    }

    fun finishQuiz() {
        val current = _quizState.value as? QuizUiState.InProgress ?: return
        val elapsedSec = ((System.currentTimeMillis() - current.startedAtMillis) / 1000L).coerceAtLeast(1L)
        val prefs = userPrefs.value
        _quizState.value = QuizUiState.Review(
            subject = current.subject,
            topic = current.topic,
            difficulty = current.difficulty,
            questions = current.questions,
            elapsedSeconds = elapsedSec,
            isFromHistory = false
        )
        viewModelScope.launch {
            localRepo.saveQuizAttempt(
                subject = current.subject,
                cbseClass = prefs.cbseClass,
                streamId = prefs.stream.id,
                topic = current.topic,
                difficulty = current.difficulty.label,
                questions = current.questions
            )
            _snackbar.tryEmit("Quiz score saved to Notebook")
        }
    }

    fun retryWrongQuizQuestions() {
        val review = _quizState.value as? QuizUiState.Review ?: return
        val wrongOnes = review.questions
            .filter { it.selectedIndex != it.correctIndex }
            .map { it.copy(selectedIndex = null) }
        if (wrongOnes.isEmpty()) {
            _snackbar.tryEmit("Perfect score! No wrong questions to retry")
            return
        }
        _quizState.value = QuizUiState.InProgress(
            subject = review.subject,
            topic = "${review.topic} (Retry)",
            difficulty = review.difficulty,
            questions = wrongOnes,
            currentIndex = 0
        )
    }

    fun openSavedQuiz(attempt: QuizAttemptEntity) {
        val parsed = localRepo.parseQuizQuestions(attempt.questionsJson)
        val diff = QuizDifficulty.entries.firstOrNull { it.label == attempt.difficulty }
            ?: QuizDifficulty.BOARD_LEVEL
        _quizState.value = QuizUiState.Review(
            subject = attempt.subject,
            topic = attempt.topic,
            difficulty = diff,
            questions = parsed,
            isFromHistory = true
        )
        _practiceMode.value = PracticeMode.QUIZ
        _activeTab.value = MainDestination.PRACTICE
    }

    fun resetQuiz() {
        _quizState.value = QuizUiState.Setup
    }

    fun deleteQuizAttempt(id: Long) {
        viewModelScope.launch {
            localRepo.deleteQuizAttempt(id)
            _snackbar.tryEmit("Quiz record removed")
        }
    }

    // ==================== FLASHCARDS ====================

    fun generateFlashcards(subject: String, topic: String, count: Int) {
        val cleanTopic = topic.trim()
        if (cleanTopic.isEmpty()) {
            _snackbar.tryEmit("Enter a chapter or topic for flashcards")
            return
        }
        val prefs = userPrefs.value
        viewModelScope.launch {
            _flashcardState.value = FlashcardUiState.Loading(cleanTopic)
            try {
                val (deckTitle, cards) = aiRepo.generateFlashcards(
                    cbseClass = prefs.cbseClass,
                    stream = prefs.stream,
                    subject = subject,
                    topic = cleanTopic,
                    cardCount = count,
                    language = prefs.language
                )
                val deckId = localRepo.saveFlashcardDeck(
                    title = deckTitle,
                    subject = subject,
                    cbseClass = prefs.cbseClass,
                    streamId = prefs.stream.id,
                    topic = cleanTopic,
                    cards = cards
                )
                _activeDeckId.value = deckId
                _flashcardState.value = FlashcardUiState.Studying(deckId, deckTitle, subject, cleanTopic)
                _snackbar.tryEmit("Deck saved for offline revision")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Flashcard generation timed out", e)
                _flashcardState.value = FlashcardUiState.Error("Flashcard generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Flashcard generation failed", e)
                _flashcardState.value = FlashcardUiState.Error(e.localizedMessage ?: "Couldn't generate flashcards. Please retry.")
            }
        }
    }

    fun openDeck(deck: FlashcardDeckEntity) {
        _activeDeckId.value = deck.id
        _flashcardState.value = FlashcardUiState.Studying(deck.id, deck.title, deck.subject, deck.topic)
        _practiceMode.value = PracticeMode.FLASHCARDS
        _activeTab.value = MainDestination.PRACTICE
    }

    fun closeDeck() {
        _activeDeckId.value = null
        _flashcardState.value = FlashcardUiState.Hub
    }

    fun markFlashcard(deckId: Long, cardId: Long, mastered: Boolean) {
        viewModelScope.launch { localRepo.setCardMastered(deckId, cardId, mastered) }
    }

    fun deleteDeck(deckId: Long) {
        viewModelScope.launch {
            localRepo.deleteDeck(deckId)
            if (_activeDeckId.value == deckId) closeDeck()
            _snackbar.tryEmit("Deck deleted")
        }
    }

    // ==================== BOARD ANSWER EVALUATOR ====================

    fun evaluateAnswer(
        subject: String,
        maxMarks: Int,
        questionText: String,
        studentAnswer: String,
        handwrittenBitmap: Bitmap?,
        savedImagePath: String?
    ) {
        val cleanQ = questionText.trim()
        val cleanA = studentAnswer.trim()
        if (cleanQ.isEmpty()) {
            _snackbar.tryEmit("Enter the board question first")
            return
        }
        if (cleanA.isEmpty() && handwrittenBitmap == null) {
            _snackbar.tryEmit("Type your answer or attach a photo")
            return
        }
        val prefs = userPrefs.value
        viewModelScope.launch {
            _evaluatorState.value = EvaluatorUiState.Loading
            try {
                val result = aiRepo.evaluateBoardAnswer(
                    cbseClass = prefs.cbseClass,
                    stream = prefs.stream,
                    subject = subject,
                    maxMarks = maxMarks,
                    questionText = cleanQ,
                    studentAnswer = cleanA,
                    handwrittenBitmap = handwrittenBitmap,
                    language = prefs.language
                )
                localRepo.saveEvaluation(
                    subject, prefs.cbseClass, prefs.stream.id, maxMarks,
                    cleanQ, cleanA, savedImagePath, result
                )
                _evaluatorState.value = EvaluatorUiState.Result(
                    subject, cleanQ, cleanA, savedImagePath, result, false
                )
                _snackbar.tryEmit("Evaluation saved to Notebook")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Answer evaluation timed out", e)
                _evaluatorState.value = EvaluatorUiState.Error("Grading timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Answer evaluation failed", e)
                _evaluatorState.value = EvaluatorUiState.Error(e.localizedMessage ?: "Couldn't evaluate your answer. Please retry.")
            }
        }
    }

    fun openSavedEvaluation(entity: AnswerEvaluationEntity) {
        val data = AnswerEvaluationData(
            awardedMarks = entity.awardedMarks,
            maxMarks = entity.maxMarks,
            verdict = entity.verdict,
            strengths = localRepo.parseStringList(entity.strengthsJson),
            improvements = localRepo.parseStringList(entity.improvementsJson),
            missingKeywords = localRepo.parseStringList(entity.missingKeywordsJson),
            modelAnswer = entity.modelAnswer
        )
        _evaluatorState.value = EvaluatorUiState.Result(
            entity.subject, entity.questionText, entity.studentAnswerText,
            entity.localImagePath, data, true
        )
        _practiceMode.value = PracticeMode.GRADER
        _activeTab.value = MainDestination.PRACTICE
    }

    fun resetEvaluator() {
        _evaluatorState.value = EvaluatorUiState.Idle
    }

    fun deleteEvaluation(evalId: Long) {
        viewModelScope.launch {
            localRepo.deleteEvaluation(evalId)
            _snackbar.tryEmit("Graded answer removed")
        }
    }

    // ==================== CBSE SAMPLE PAPER GENERATOR ====================

    fun generateSamplePaper(subject: String, scopeTopic: String, preset: SamplePaperPreset) {
        val cleanScope = scopeTopic.trim().ifBlank { "Core High-Yield Board Chapters" }
        val prefs = userPrefs.value
        viewModelScope.launch {
            _samplePaperState.value = SamplePaperUiState.Loading(subject, cleanScope)
            try {
                val paper = aiRepo.generateSamplePaper(
                    cbseClass = prefs.cbseClass,
                    stream = prefs.stream,
                    subject = subject,
                    scopeTopic = cleanScope,
                    preset = preset,
                    language = prefs.language
                )
                localRepo.saveSamplePaper(prefs.cbseClass, prefs.stream.id, paper)
                _samplePaperState.value = SamplePaperUiState.Viewing(paper = paper, isFromHistory = false)
                _snackbar.tryEmit("Sample paper saved to Notebook")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Sample paper timed out", e)
                _samplePaperState.value = SamplePaperUiState.Error("Paper generation timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Sample paper failed", e)
                _samplePaperState.value = SamplePaperUiState.Error(e.localizedMessage ?: "Couldn't generate sample paper.")
            }
        }
    }

    fun openSavedPaper(entity: SamplePaperEntity) {
        val data = SamplePaperData(
            title = entity.title,
            subject = entity.subject,
            scopeTopic = entity.scopeTopic,
            totalMarks = entity.totalMarks,
            durationMinutes = entity.durationMinutes,
            sections = localRepo.parseSamplePaperSections(entity.sectionsJson)
        )
        _showOfficialPapers.value = false
        _samplePaperState.value = SamplePaperUiState.Viewing(paper = data, isFromHistory = true)
        _practiceMode.value = PracticeMode.PAPER
        _activeTab.value = MainDestination.PRACTICE
    }

    fun resetSamplePaper() {
        _samplePaperState.value = SamplePaperUiState.Setup
    }

    fun deleteSamplePaper(id: Long) {
        viewModelScope.launch {
            localRepo.deleteSamplePaper(id)
            _snackbar.tryEmit("Sample paper removed")
        }
    }
}
