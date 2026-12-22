package com.example.data.local

import com.example.data.curriculum.CbseStream
import com.example.data.model.AnswerEvaluationData
import com.example.data.model.FlashcardData
import com.example.data.model.IndianLanguage
import com.example.data.model.QuizQuestionData
import com.example.data.model.SamplePaperData
import com.example.data.model.SamplePaperSectionData
import com.example.data.model.TutorDepth
import com.example.data.model.fromJsonArrayString
import com.example.data.model.sectionsFromJson
import com.example.data.model.sectionsToJson
import com.example.data.model.toJsonArrayString
import com.example.data.model.toJsonString
import kotlinx.coroutines.flow.Flow

class LocalStudyRepository(
    private val dao: StudyDao,
    private val preferences: StudyPreferences
) {
    val userPrefs: Flow<StudyUserPrefs> = preferences.prefsFlow

    val threads: Flow<List<ChatThreadEntity>> = dao.observeThreads()
    val notes: Flow<List<StudyNoteEntity>> = dao.observeNotes()
    val quizAttempts: Flow<List<QuizAttemptEntity>> = dao.observeQuizAttempts()
    val flashcardDecks: Flow<List<FlashcardDeckEntity>> = dao.observeFlashcardDecks()
    val evaluations: Flow<List<AnswerEvaluationEntity>> = dao.observeEvaluations()
    val samplePapers: Flow<List<SamplePaperEntity>> = dao.observeSamplePapers()

    fun observeMessages(threadId: Long): Flow<List<ChatMessageEntity>> = dao.observeMessages(threadId)
    fun observeFlashcards(deckId: Long): Flow<List<FlashcardEntity>> = dao.observeFlashcardsForDeck(deckId)

    suspend fun getMessagesOnce(threadId: Long): List<ChatMessageEntity> = dao.getMessagesOnce(threadId)

    suspend fun setClassAndStream(cbseClass: Int, stream: CbseStream) =
        preferences.setClassAndStream(cbseClass, stream)

    suspend fun toggleDarkMode(currentlyDark: Boolean) =
        preferences.toggleDarkMode(currentlyDark)

    suspend fun setBoardExamDate(epochMillis: Long) =
        preferences.setBoardExamDate(epochMillis)

    suspend fun setDailyGoal(goal: Int) =
        preferences.setDailyGoal(goal)

    suspend fun setTutorDepth(depth: TutorDepth) =
        preferences.setTutorDepth(depth)

    suspend fun setLanguage(language: IndianLanguage) =
        preferences.setLanguage(language)

    suspend fun recordActivity(incrementFocus: Boolean = false) =
        preferences.recordStudyActivity(incrementFocus)

    suspend fun createThread(
        title: String,
        subject: String,
        cbseClass: Int,
        streamId: String
    ): Long = dao.insertThread(
        ChatThreadEntity(
            title = title.take(56).ifBlank { "$subject Doubt" },
            subject = subject,
            cbseClass = cbseClass,
            streamId = streamId
        )
    )

    suspend fun saveMessage(
        threadId: Long,
        role: String,
        text: String,
        localImagePath: String? = null
    ): Long {
        val now = System.currentTimeMillis()
        val id = dao.insertMessage(
            ChatMessageEntity(
                threadId = threadId,
                role = role,
                text = text,
                localImagePath = localImagePath,
                createdAt = now
            )
        )
        dao.touchThread(threadId, now)
        return id
    }

    suspend fun deleteThread(threadId: Long) = dao.deleteThread(threadId)

    suspend fun saveNote(
        title: String,
        subject: String,
        cbseClass: Int,
        streamId: String,
        chapterTopic: String,
        noteType: String,
        content: String
    ): Long {
        preferences.recordStudyActivity()
        return dao.insertNote(
            StudyNoteEntity(
                title = title,
                subject = subject,
                cbseClass = cbseClass,
                streamId = streamId,
                chapterTopic = chapterTopic,
                noteType = noteType,
                content = content
            )
        )
    }

    suspend fun deleteNote(noteId: Long) = dao.deleteNote(noteId)

    suspend fun saveQuizAttempt(
        subject: String,
        cbseClass: Int,
        streamId: String,
        topic: String,
        difficulty: String,
        questions: List<QuizQuestionData>
    ): Long {
        val score = questions.count { it.selectedIndex == it.correctIndex }
        preferences.recordStudyActivity()
        return dao.insertQuizAttempt(
            QuizAttemptEntity(
                subject = subject,
                cbseClass = cbseClass,
                streamId = streamId,
                topic = topic,
                difficulty = difficulty,
                score = score,
                totalQuestions = questions.size,
                questionsJson = questions.toJsonString()
            )
        )
    }

    suspend fun deleteQuizAttempt(attemptId: Long) = dao.deleteQuizAttempt(attemptId)

    suspend fun saveFlashcardDeck(
        title: String,
        subject: String,
        cbseClass: Int,
        streamId: String,
        topic: String,
        cards: List<FlashcardData>
    ): Long {
        preferences.recordStudyActivity()
        val deckId = dao.insertDeck(
            FlashcardDeckEntity(
                title = title,
                subject = subject,
                cbseClass = cbseClass,
                streamId = streamId,
                topic = topic,
                masteredCount = 0,
                totalCount = cards.size
            )
        )
        dao.insertFlashcards(
            cards.map { card ->
                FlashcardEntity(
                    deckId = deckId,
                    frontPrompt = card.frontPrompt,
                    backAnswer = card.backAnswer,
                    hint = card.hint,
                    mastered = false
                )
            }
        )
        return deckId
    }

    suspend fun setCardMastered(deckId: Long, cardId: Long, mastered: Boolean) {
        dao.updateCardMastered(cardId, mastered)
        dao.refreshDeckMasteredCount(deckId)
        preferences.recordStudyActivity()
    }

    suspend fun deleteDeck(deckId: Long) = dao.deleteDeck(deckId)

    suspend fun saveEvaluation(
        subject: String,
        cbseClass: Int,
        streamId: String,
        maxMarks: Int,
        questionText: String,
        studentAnswerText: String,
        localImagePath: String?,
        result: AnswerEvaluationData
    ): Long {
        preferences.recordStudyActivity()
        return dao.insertEvaluation(
            AnswerEvaluationEntity(
                subject = subject,
                cbseClass = cbseClass,
                streamId = streamId,
                maxMarks = maxMarks,
                awardedMarks = result.awardedMarks,
                questionText = questionText,
                studentAnswerText = studentAnswerText,
                localImagePath = localImagePath,
                strengthsJson = result.strengths.toJsonArrayString(),
                improvementsJson = result.improvements.toJsonArrayString(),
                missingKeywordsJson = result.missingKeywords.toJsonArrayString(),
                modelAnswer = result.modelAnswer,
                verdict = result.verdict
            )
        )
    }

    suspend fun deleteEvaluation(evalId: Long) = dao.deleteEvaluation(evalId)

    suspend fun saveSamplePaper(
        cbseClass: Int,
        streamId: String,
        paper: SamplePaperData
    ): Long {
        preferences.recordStudyActivity()
        return dao.insertSamplePaper(
            SamplePaperEntity(
                title = paper.title,
                subject = paper.subject,
                cbseClass = cbseClass,
                streamId = streamId,
                scopeTopic = paper.scopeTopic,
                totalMarks = paper.totalMarks,
                durationMinutes = paper.durationMinutes,
                sectionsJson = paper.sections.sectionsToJson()
            )
        )
    }

    suspend fun deleteSamplePaper(paperId: Long) = dao.deleteSamplePaper(paperId)

    fun parseQuizQuestions(json: String): List<QuizQuestionData> = QuizQuestionData.listFromJson(json)
    fun parseStringList(json: String): List<String> = json.fromJsonArrayString()
    fun parseSamplePaperSections(json: String): List<SamplePaperSectionData> = json.sectionsFromJson()
}
