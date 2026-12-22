package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyDao {
    // --- Chats ---
    @Query("SELECT * FROM chat_threads ORDER BY updatedAt DESC")
    fun observeThreads(): Flow<List<ChatThreadEntity>>

    @Query("SELECT * FROM chat_messages WHERE threadId = :threadId ORDER BY createdAt ASC, id ASC")
    fun observeMessages(threadId: Long): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE threadId = :threadId ORDER BY createdAt ASC, id ASC")
    suspend fun getMessagesOnce(threadId: Long): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertThread(thread: ChatThreadEntity): Long

    @Query("UPDATE chat_threads SET updatedAt = :timestamp, title = :title WHERE id = :threadId")
    suspend fun updateThreadMeta(threadId: Long, title: String, timestamp: Long)

    @Query("UPDATE chat_threads SET updatedAt = :timestamp WHERE id = :threadId")
    suspend fun touchThread(threadId: Long, timestamp: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_threads WHERE id = :threadId")
    suspend fun deleteThread(threadId: Long)

    // --- Notes ---
    @Query("SELECT * FROM study_notes ORDER BY createdAt DESC")
    fun observeNotes(): Flow<List<StudyNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: StudyNoteEntity): Long

    @Query("DELETE FROM study_notes WHERE id = :noteId")
    suspend fun deleteNote(noteId: Long)

    // --- Quizzes ---
    @Query("SELECT * FROM quiz_attempts ORDER BY createdAt DESC")
    fun observeQuizAttempts(): Flow<List<QuizAttemptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuizAttempt(attempt: QuizAttemptEntity): Long

    @Query("DELETE FROM quiz_attempts WHERE id = :attemptId")
    suspend fun deleteQuizAttempt(attemptId: Long)

    // --- Flashcards ---
    @Query("SELECT * FROM flashcard_decks ORDER BY createdAt DESC")
    fun observeFlashcardDecks(): Flow<List<FlashcardDeckEntity>>

    @Query("SELECT * FROM flashcards WHERE deckId = :deckId ORDER BY id ASC")
    fun observeFlashcardsForDeck(deckId: Long): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE deckId = :deckId ORDER BY id ASC")
    suspend fun getFlashcardsForDeckOnce(deckId: Long): List<FlashcardEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeck(deck: FlashcardDeckEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlashcards(cards: List<FlashcardEntity>)

    @Query("UPDATE flashcards SET mastered = :mastered WHERE id = :cardId")
    suspend fun updateCardMastered(cardId: Long, mastered: Boolean)

    @Query("UPDATE flashcard_decks SET masteredCount = (SELECT COUNT(*) FROM flashcards WHERE deckId = :deckId AND mastered = 1) WHERE id = :deckId")
    suspend fun refreshDeckMasteredCount(deckId: Long)

    @Query("DELETE FROM flashcard_decks WHERE id = :deckId")
    suspend fun deleteDeck(deckId: Long)

    // --- Answer Evaluations ---
    @Query("SELECT * FROM answer_evaluations ORDER BY createdAt DESC")
    fun observeEvaluations(): Flow<List<AnswerEvaluationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvaluation(evaluation: AnswerEvaluationEntity): Long

    @Query("DELETE FROM answer_evaluations WHERE id = :evalId")
    suspend fun deleteEvaluation(evalId: Long)

    // --- Sample Papers ---
    @Query("SELECT * FROM sample_papers ORDER BY createdAt DESC")
    fun observeSamplePapers(): Flow<List<SamplePaperEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSamplePaper(paper: SamplePaperEntity): Long

    @Query("DELETE FROM sample_papers WHERE id = :paperId")
    suspend fun deleteSamplePaper(paperId: Long)
}
