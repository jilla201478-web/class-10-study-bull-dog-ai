package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "chat_threads")
data class ChatThreadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subject: String,
    val cbseClass: Int,
    val streamId: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(
            entity = ChatThreadEntity::class,
            parentColumns = ["id"],
            childColumns = ["threadId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("threadId")]
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val threadId: Long,
    val role: String, // "user" or "model"
    val text: String,
    val localImagePath: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_notes")
data class StudyNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subject: String,
    val cbseClass: Int,
    val streamId: String,
    val chapterTopic: String,
    val noteType: String, // "Summary", "Formula Sheet", "Rapid Revision", "Saved Answer"
    val content: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "quiz_attempts")
data class QuizAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val cbseClass: Int,
    val streamId: String,
    val topic: String,
    val difficulty: String,
    val score: Int,
    val totalQuestions: Int,
    val questionsJson: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "flashcard_decks")
data class FlashcardDeckEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subject: String,
    val cbseClass: Int,
    val streamId: String,
    val topic: String,
    val masteredCount: Int = 0,
    val totalCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "flashcards",
    foreignKeys = [
        ForeignKey(
            entity = FlashcardDeckEntity::class,
            parentColumns = ["id"],
            childColumns = ["deckId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("deckId")]
)
data class FlashcardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deckId: Long,
    val frontPrompt: String,
    val backAnswer: String,
    val hint: String = "",
    val mastered: Boolean = false
)

@Entity(tableName = "answer_evaluations")
data class AnswerEvaluationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val cbseClass: Int,
    val streamId: String,
    val maxMarks: Int,
    val awardedMarks: Double,
    val questionText: String,
    val studentAnswerText: String,
    val localImagePath: String? = null,
    val strengthsJson: String,
    val improvementsJson: String,
    val missingKeywordsJson: String,
    val modelAnswer: String,
    val verdict: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sample_papers")
data class SamplePaperEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subject: String,
    val cbseClass: Int,
    val streamId: String,
    val scopeTopic: String,
    val totalMarks: Int,
    val durationMinutes: Int,
    val sectionsJson: String,
    val createdAt: Long = System.currentTimeMillis()
)

