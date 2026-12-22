package com.example.ui

import com.example.data.local.AnswerEvaluationEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatThreadEntity
import com.example.data.local.FlashcardDeckEntity
import com.example.data.local.FlashcardEntity
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.StudyNoteEntity
import com.example.data.model.AnswerEvaluationData
import com.example.data.model.GenerationState
import com.example.data.model.NoteFormat
import com.example.data.model.QuizDifficulty
import com.example.data.model.QuizQuestionData
import com.example.data.model.SamplePaperData

sealed interface QuizUiState {
    data object Setup : QuizUiState
    data class Loading(val topic: String, val subject: String) : QuizUiState
    data class InProgress(
        val subject: String,
        val topic: String,
        val difficulty: QuizDifficulty,
        val questions: List<QuizQuestionData>,
        val currentIndex: Int = 0,
        val startedAtMillis: Long = System.currentTimeMillis()
    ) : QuizUiState
    data class Review(
        val subject: String,
        val topic: String,
        val difficulty: QuizDifficulty,
        val questions: List<QuizQuestionData>,
        val elapsedSeconds: Long = 0L,
        val isFromHistory: Boolean = false
    ) : QuizUiState
    data class Error(val message: String) : QuizUiState
}

sealed interface FlashcardUiState {
    data object Hub : FlashcardUiState
    data class Loading(val topic: String) : FlashcardUiState
    data class Studying(
        val deckId: Long,
        val title: String,
        val subject: String,
        val topic: String
    ) : FlashcardUiState
    data class Error(val message: String) : FlashcardUiState
}

sealed interface EvaluatorUiState {
    data object Idle : EvaluatorUiState
    data object Loading : EvaluatorUiState
    data class Result(
        val subject: String,
        val questionText: String,
        val studentAnswer: String,
        val localImagePath: String?,
        val evaluation: AnswerEvaluationData,
        val isFromHistory: Boolean = false
    ) : EvaluatorUiState
    data class Error(val message: String) : EvaluatorUiState
}

sealed interface SamplePaperUiState {
    data object Setup : SamplePaperUiState
    data class Loading(val subject: String, val scope: String) : SamplePaperUiState
    data class Viewing(
        val paper: SamplePaperData,
        val isFromHistory: Boolean = false
    ) : SamplePaperUiState
    data class Error(val message: String) : SamplePaperUiState
}

data class NotesGeneratorState(
    val isVisible: Boolean = false,
    val subject: String = "",
    val chapterTopic: String = "",
    val format: NoteFormat = NoteFormat.SUMMARY,
    val generation: GenerationState = GenerationState.Idle,
    val isSaved: Boolean = false
)

data class NotebookSnapshot(
    val threads: List<ChatThreadEntity> = emptyList(),
    val notes: List<StudyNoteEntity> = emptyList(),
    val quizzes: List<QuizAttemptEntity> = emptyList(),
    val decks: List<FlashcardDeckEntity> = emptyList(),
    val evaluations: List<AnswerEvaluationEntity> = emptyList(),
    val activeMessages: List<ChatMessageEntity> = emptyList(),
    val activeFlashcards: List<FlashcardEntity> = emptyList()
)
