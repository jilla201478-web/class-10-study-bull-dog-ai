package com.example.data.ai

import android.graphics.Bitmap
import android.os.SystemClock
import android.util.Log
import com.example.data.curriculum.CbseStream
import com.example.data.local.ChatMessageEntity
import com.example.data.model.AnswerEvaluationData
import com.example.data.model.FlashcardData
import com.example.data.model.IndianLanguage
import com.example.data.model.IndianLanguages
import com.example.data.model.NoteFormat
import com.example.data.model.QuizDifficulty
import com.example.data.model.QuizQuestionData
import com.example.data.model.SamplePaperData
import com.example.data.model.SamplePaperPreset
import com.example.data.model.SamplePaperQuestionData
import com.example.data.model.SamplePaperSectionData
import com.example.data.model.TutorDepth
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "BulldogAiRepository"
private const val POWER_MODEL = "gemini-4-hydrogen"
private const val FAST_MODEL = "gemini-3.5-flash-lite"

// Tighter split timeouts so the user never waits 25+ seconds on a slow primary spike.
private const val PRIMARY_TIMEOUT_MS = 14_000L
private const val FALLBACK_TIMEOUT_MS = 28_000L
private const val STREAM_THROTTLE_MS = 65L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

private const val PLAIN_MATH_RULE = """
CRITICAL FORMATTING RULES:
- NEVER write LaTeX commands (\frac, \sqrt, \times, \theta, \text, \vec, \mathrm, $, $$, \(, \), \[, \]) or HTML tags (<br>).
- Write ALL math, physics, and chemistry using clean Unicode symbols: ×, ÷, √, ², ³, ⁴, ₀, ₁, ₂, ₃, ₄, π, θ, Ω, Δ, α, β, γ, μ, λ, ρ, σ, φ, →, ⇌, ⇒, ≤, ≥, ≈, ±, ≠, ∞, °, ∫, ∑, ⁻¹, ⁻², ⁻³ and clear fractions like (a + b) / c.
- Write chemical formulas cleanly like H₂O, CO₂, H₂SO₄, Fe²⁺, SO₄²⁻.
"""

private const val TUTOR_SYSTEM_PROMPT = """
You are Bulldog AI, an accurate, calm, and crystal-clear CBSE Class 10 Board Exam tutor.
Rules:
1. Start immediately with the direct answer or concept — NO greeting or filler ("Sure!", "Great question!").
2. Stay strictly accurate to the latest NCERT syllabus and CBSE marking scheme. Double-check every calculation, sign, and SI unit before stating the final answer.
3. Structure cleanly using short headings (## or ###), numbered steps (1., 2., 3.), crisp bullets, compact markdown tables (| Aspect | ... |) only for comparisons, and one short "Board Exam Tip: ..." line at the end when genuinely useful.
4. For numericals, use exact flow: Given → Formula (on its own line starting with "Formula: ") → Substitution → Calculation → "Final Answer: ... (with SI unit)".
$PLAIN_MATH_RULE
"""

private const val NOTES_SYSTEM_PROMPT = """
You are Bulldog AI, an NCERT textbook editor and CBSE Class 10 topper note-maker.
Produce crisp, accurate, high-yield study notes built for fast mobile revision.
Start immediately with the topic heading. Use clean sub-headings, bold key terms, compact markdown comparison tables where useful, "Formula: ..." lines for equations/laws, concise bullets, and end with one "Board Exam Tip: ..." line.
$PLAIN_MATH_RULE
"""

private const val STRUCTURED_CBSE_SYSTEM_PROMPT = """
You are Bulldog AI, an expert CBSE Class 10 Board Examiner and NCERT paper setter.
Be strictly factually accurate. Double-check all arithmetic, chemical equations, dates, and MCQ answer keys so every explanation matches the correct option exactly.
Keep all JSON string fields clean plain text (no markdown headings, no HTML tags, no code fences).
$PLAIN_MATH_RULE
"""

class BulldogAiRepository {

    // Ultra-fast model (1–2s): Quick doubts, Flashcards, Rapid Revision, Formula Sheets
    private val fastMinimalTutorModel by lazy {
        createTextModel(FAST_MODEL, ThinkingLevel.MINIMAL, TUTOR_SYSTEM_PROMPT, maxTokens = 900)
    }

    // Balanced fast + smart reasoning (2–4s): Board Ready text doubts
    private val fastLowTutorModel by lazy {
        createTextModel(FAST_MODEL, ThinkingLevel.LOW, TUTOR_SYSTEM_PROMPT, maxTokens = 2048)
    }

    // Deep reasoning + vision: Deep Tutor & Photo Doubts, with fast failover
    private val powerTutorModel by lazy {
        createTextModel(POWER_MODEL, ThinkingLevel.LOW, TUTOR_SYSTEM_PROMPT, maxTokens = 3072)
    }

    // Notes models
    private val fastMinimalNotesModel by lazy {
        createTextModel(FAST_MODEL, ThinkingLevel.MINIMAL, NOTES_SYSTEM_PROMPT, maxTokens = 2048)
    }
    private val fastLowNotesModel by lazy {
        createTextModel(FAST_MODEL, ThinkingLevel.LOW, NOTES_SYSTEM_PROMPT, maxTokens = 3072)
    }
    private val powerNotesModel by lazy {
        createTextModel(POWER_MODEL, ThinkingLevel.LOW, NOTES_SYSTEM_PROMPT, maxTokens = 4096)
    }

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Clear CBSE exam-style MCQ question stem in plain Unicode text"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 distinct, concise answer options without A/B/C/D prefix"
                        ),
                        "correctIndex" to Schema.integer(description = "0-based index (0 to 3) matching the exact correct option"),
                        "explanation" to Schema.string(description = "Accurate 1-2 sentence NCERT explanation verifying why correctIndex is right")
                    )
                )
            )
        )
    )

    private val quizModel by lazy {
        createJsonModel(FAST_MODEL, ThinkingLevel.LOW, quizSchema, maxTokens = 6144)
    }
    private val quizFallbackModel by lazy {
        createJsonModel(FAST_MODEL, ThinkingLevel.MINIMAL, quizSchema, maxTokens = 6144)
    }

    private val flashcardSchema = Schema.obj(
        properties = mapOf(
            "deckTitle" to Schema.string(description = "Short descriptive deck title"),
            "cards" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "frontPrompt" to Schema.string(description = "Concise concept, formula question, term, or date"),
                        "backAnswer" to Schema.string(description = "Accurate NCERT answer in 1-2 crisp sentences"),
                        "hint" to Schema.string(description = "Brief 3-7 word memory cue")
                    ),
                    optionalProperties = listOf("hint")
                )
            )
        )
    )

    private val flashcardModel by lazy {
        createJsonModel(FAST_MODEL, ThinkingLevel.MINIMAL, flashcardSchema, maxTokens = 4096)
    }

    private val evaluationSchema = Schema.obj(
        properties = mapOf(
            "awardedMarks" to Schema.double(description = "Score between 0 and maxMarks in 0.5 increments"),
            "verdict" to Schema.string(description = "One concise examiner verdict sentence"),
            "strengths" to Schema.array(items = Schema.string()),
            "improvements" to Schema.array(items = Schema.string()),
            "missingKeywords" to Schema.array(items = Schema.string()),
            "modelAnswer" to Schema.string(description = "Ideal step-wise CBSE board answer for maxMarks using plain Unicode math")
        )
    )

    private val fastEvalModel by lazy {
        createJsonModel(FAST_MODEL, ThinkingLevel.LOW, evaluationSchema, maxTokens = 3072)
    }
    private val powerEvalModel by lazy {
        createJsonModel(POWER_MODEL, ThinkingLevel.LOW, evaluationSchema, maxTokens = 4096)
    }

    private val samplePaperSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Formal CBSE sample question paper title"),
            "sections" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sectionTitle" to Schema.string(description = "e.g., Section A — Multiple Choice"),
                        "instructions" to Schema.string(description = "Short section instruction"),
                        "questions" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "questionNumber" to Schema.string(description = "e.g., Q1"),
                                    "prompt" to Schema.string(description = "Question text in plain Unicode"),
                                    "marks" to Schema.integer(description = "Marks weightage"),
                                    "options" to Schema.array(
                                        items = Schema.string(),
                                        description = "Exactly 4 options for MCQs, empty array for descriptive questions"
                                    ),
                                    "markingSchemeAnswer" to Schema.string(description = "Concise step-marked CBSE answer key")
                                ),
                                optionalProperties = listOf("options")
                            )
                        )
                    )
                )
            )
        )
    )

    private val fastPaperModel by lazy {
        createJsonModel(FAST_MODEL, ThinkingLevel.LOW, samplePaperSchema, maxTokens = 8192)
    }
    private val powerPaperModel by lazy {
        createJsonModel(POWER_MODEL, ThinkingLevel.LOW, samplePaperSchema, maxTokens = 8192)
    }

    private fun createTextModel(
        modelName: String,
        level: ThinkingLevel,
        systemText: String,
        maxTokens: Int
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = content { text(systemText) },
        generationConfig = generationConfig {
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
    )

    private fun createJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = content { text(STRUCTURED_CBSE_SYSTEM_PROMPT) },
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        primaryTimeoutMs: Long = PRIMARY_TIMEOUT_MS,
        block: suspend (GenerativeModel) -> T
    ): T {
        if (primary === fallback) {
            return withTimeout(FALLBACK_TIMEOUT_MS) { block(primary) }
        }
        try {
            return withTimeout(primaryTimeoutMs) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${primaryTimeoutMs}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    /**
     * Ensures Gemini multi-turn chat history strictly alternates user -> model
     * and never ends with an unanswered user message (e.g., after a failed turn).
     */
    private fun sanitizeChatHistory(history: List<ChatMessageEntity>): List<Content> {
        val recent = history.takeLast(8)
        val merged = mutableListOf<Pair<String, String>>()
        for (msg in recent) {
            val role = if (msg.role == "user") "user" else "model"
            val text = msg.text.ifBlank { "[Attached image question]" }.take(1400)
            if (merged.isEmpty()) {
                if (role == "user") merged.add(role to text)
            } else if (merged.last().first == role) {
                val prev = merged.removeAt(merged.lastIndex)
                merged.add(role to "${prev.second}\n\n$text")
            } else {
                merged.add(role to text)
            }
        }
        // Before sendMessageStream(userMessage), history must end on a "model" turn.
        while (merged.isNotEmpty() && merged.last().first == "user") {
            merged.removeAt(merged.lastIndex)
        }
        return merged.takeLast(6).map { (role, text) ->
            content(role = role) { text(text) }
        }
    }

    suspend fun streamDoubtReply(
        cbseClass: Int,
        stream: CbseStream,
        subject: String,
        depth: TutorDepth,
        language: IndianLanguage = IndianLanguages.ENGLISH,
        history: List<ChatMessageEntity>,
        userQuestion: String,
        attachedBitmap: Bitmap?,
        onDelta: (String) -> Unit
    ): String {
        val chatHistory = sanitizeChatHistory(history)

        val contextHeader =
            "Context: CBSE Class $cbseClass (${stream.label}), Subject: $subject.\n" +
                "Mode (${depth.label}): ${depth.instruction}\n" +
                "Language: ${language.promptRule()}\n" +
                "Reminder: Use clean Unicode math/chemical symbols only — NO LaTeX.\n\n"

        val promptContent = content("user") {
            if (attachedBitmap != null) image(attachedBitmap)
            text(
                contextHeader +
                    userQuestion.ifBlank {
                        "Read and solve the question shown in the attached image step by step per CBSE Class $cbseClass marking scheme."
                    }
            )
        }

        val (primary, fallback) = when {
            attachedBitmap != null -> powerTutorModel to fastLowTutorModel
            depth == TutorDepth.QUICK -> fastMinimalTutorModel to fastMinimalTutorModel
            depth == TutorDepth.BOARD_READY -> fastLowTutorModel to fastMinimalTutorModel
            else -> powerTutorModel to fastLowTutorModel
        }

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            var lastEmit = 0L
            chat.sendMessageStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    val now = SystemClock.elapsedRealtime()
                    if (now - lastEmit >= STREAM_THROTTLE_MS) {
                        lastEmit = now
                        onDelta(buffer.toString())
                    }
                }
            }
            val finalText = buffer.toString().trim()
            if (finalText.isNotEmpty()) onDelta(finalText)
            finalText
        }
    }

    suspend fun streamStudyNotes(
        cbseClass: Int,
        stream: CbseStream,
        subject: String,
        chapterTopic: String,
        format: NoteFormat,
        language: IndianLanguage = IndianLanguages.ENGLISH,
        onDelta: (String) -> Unit
    ): String {
        val formatInstruction = when (format) {
            NoteFormat.SUMMARY -> "Create a concise, accurate Chapter Summary covering Core Concepts, Key Definitions, a compact markdown comparison table if helpful, Key Equations/Laws, and one Board Exam Tip."
            NoteFormat.FORMULAS -> "Create a clean Formula & Key Reference Sheet listing every essential formula (each on its own line starting with 'Formula: '), law, theorem, chemical reaction, historical date, or accounting equation with variable meanings and SI units."
            NoteFormat.RAPID_REVISION -> "Create a crisp Rapid Revision sheet with punchy bullet points, one compact differences table, common mistakes to avoid, and 3 likely board questions (1M, 2M, 3M)."
        }

        val prompt = """
            CBSE Class: $cbseClass (${stream.label})
            Subject: $subject
            Chapter / Topic: $chapterTopic
            Format: ${format.label}
            Language: ${language.promptRule()}

            Instructions: $formatInstruction
            Keep everything strictly accurate to NCERT textbooks. Use clean Unicode symbols — NO LaTeX.
        """.trimIndent()

        val (primary, fallback) = when (format) {
            NoteFormat.RAPID_REVISION -> fastMinimalNotesModel to fastMinimalNotesModel
            NoteFormat.FORMULAS -> fastLowNotesModel to fastMinimalNotesModel
            NoteFormat.SUMMARY -> powerNotesModel to fastLowNotesModel
        }

        return runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            var lastEmit = 0L
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    val now = SystemClock.elapsedRealtime()
                    if (now - lastEmit >= STREAM_THROTTLE_MS) {
                        lastEmit = now
                        onDelta(buffer.toString())
                    }
                }
            }
            val finalText = buffer.toString().trim()
            if (finalText.isNotEmpty()) onDelta(finalText)
            finalText
        }
    }

    suspend fun generateQuiz(
        cbseClass: Int,
        stream: CbseStream,
        subject: String,
        topic: String,
        difficulty: QuizDifficulty,
        questionCount: Int,
        language: IndianLanguage = IndianLanguages.ENGLISH,
        sourceContext: String? = null
    ): List<QuizQuestionData> {
        val extra = if (!sourceContext.isNullOrBlank()) {
            "\nBase the questions strictly on this study explanation:\n${sourceContext.take(1600)}"
        } else ""

        val prompt = """
            Generate exactly $questionCount CBSE Class $cbseClass (${stream.label}) MCQs.
            Subject: $subject
            Topic: $topic
            Difficulty: ${difficulty.label}
            Language: ${language.promptRule()}
            $extra

            Requirements:
            - NCERT-accurate conceptual, numerical, or application-based questions.
            - Exactly 4 distinct options per question with NO letter prefixes (no "A)", "B.").
            - Carefully verify the answer and arithmetic so correctIndex (0..3) matches the explanation 100%.
            - Use clean Unicode math/chemistry symbols only — NO LaTeX.
        """.trimIndent()

        val jsonString = runWithFallback(quizModel, quizFallbackModel, primaryTimeoutMs = 18_000L) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonString.isBlank()) throw IllegalStateException("Model returned an empty quiz response.")

        val root = JSONObject(jsonString)
        val questionsArray = root.getJSONArray("questions")
        val result = (0 until questionsArray.length()).mapNotNull { i ->
            val obj = questionsArray.getJSONObject(i)
            val optArray = obj.getJSONArray("options")
            val options = (0 until optArray.length()).map { optArray.getString(it) }
            if (options.size < 2) return@mapNotNull null
            QuizQuestionData(
                question = obj.getString("question"),
                options = options,
                correctIndex = obj.getInt("correctIndex").coerceIn(0, options.lastIndex),
                explanation = obj.optString("explanation", "")
            )
        }
        if (result.isEmpty()) throw IllegalStateException("Could not build quiz questions from response.")
        return result
    }

    suspend fun generateFlashcards(
        cbseClass: Int,
        stream: CbseStream,
        subject: String,
        topic: String,
        cardCount: Int,
        language: IndianLanguage = IndianLanguages.ENGLISH
    ): Pair<String, List<FlashcardData>> {
        val prompt = """
            Generate exactly $cardCount high-yield revision flashcards for CBSE Class $cbseClass (${stream.label}).
            Subject: $subject
            Topic: $topic
            Language: ${language.promptRule()}

            Cover core definitions, formulas/laws, dates, differences, and key board facts.
            Keep frontPrompt crisp and backAnswer clear (1–2 sentences). Use clean Unicode symbols — NO LaTeX.
        """.trimIndent()

        val jsonString = runWithFallback(flashcardModel, flashcardModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonString.isBlank()) throw IllegalStateException("Model returned empty flashcard data.")

        val root = JSONObject(jsonString)
        val title = root.optString("deckTitle", "$topic Revision").ifBlank { "$topic Revision" }
        val cardsArray = root.getJSONArray("cards")
        val cards = (0 until cardsArray.length()).map { i ->
            val obj = cardsArray.getJSONObject(i)
            FlashcardData(
                frontPrompt = obj.getString("frontPrompt"),
                backAnswer = obj.getString("backAnswer"),
                hint = obj.optString("hint", "")
            )
        }
        if (cards.isEmpty()) throw IllegalStateException("No flashcards were generated.")
        return title to cards
    }

    suspend fun evaluateBoardAnswer(
        cbseClass: Int,
        stream: CbseStream,
        subject: String,
        maxMarks: Int,
        questionText: String,
        studentAnswer: String,
        handwrittenBitmap: Bitmap?,
        language: IndianLanguage = IndianLanguages.ENGLISH
    ): AnswerEvaluationData {
        val promptContent = content("user") {
            if (handwrittenBitmap != null) image(handwrittenBitmap)
            text(
                """
                Grade this CBSE Class $cbseClass (${stream.label}) $subject answer strictly against the $maxMarks-mark CBSE marking scheme.
                Check factual accuracy, step presentation, SI units, and required NCERT keywords.
                Language: ${language.promptRule()}

                Question ($maxMarks Marks):
                $questionText

                Student Answer:
                ${studentAnswer.ifBlank { "(Read and evaluate the handwritten answer in the attached image.)" }}

                awardedMarks must be between 0.0 and $maxMarks.0 (in 0.5 steps).
                Use clean Unicode math/chemistry symbols only — NO LaTeX.
                """.trimIndent()
            )
        }

        val (primary, fallback) = if (handwrittenBitmap != null) {
            powerEvalModel to fastEvalModel
        } else {
            fastEvalModel to fastEvalModel
        }

        val jsonString = runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonString.isBlank()) throw IllegalStateException("Model returned an empty evaluation response.")

        val root = JSONObject(jsonString)
        val clampedAwarded = root.optDouble("awardedMarks", 0.0).coerceIn(0.0, maxMarks.toDouble())
        return AnswerEvaluationData(
            awardedMarks = clampedAwarded,
            maxMarks = maxMarks,
            verdict = root.optString("verdict", "Evaluated against CBSE marking scheme."),
            strengths = root.optJSONArray("strengths")?.let { arr ->
                (0 until arr.length()).map { arr.getString(it) }
            }.orEmpty(),
            improvements = root.optJSONArray("improvements")?.let { arr ->
                (0 until arr.length()).map { arr.getString(it) }
            }.orEmpty(),
            missingKeywords = root.optJSONArray("missingKeywords")?.let { arr ->
                (0 until arr.length()).map { arr.getString(it) }
            }.orEmpty(),
            modelAnswer = root.optString("modelAnswer", "")
        )
    }

    suspend fun generateSamplePaper(
        cbseClass: Int,
        stream: CbseStream,
        subject: String,
        scopeTopic: String,
        preset: SamplePaperPreset,
        language: IndianLanguage = IndianLanguages.ENGLISH
    ): SamplePaperData {
        val prompt = """
            Create an authentic CBSE Class $cbseClass (${stream.label}) sample question paper.
            Subject: $subject
            Syllabus Scope: $scopeTopic
            Blueprint: ${preset.structurePrompt}
            Language: ${language.promptRule()}

            Rules:
            - Original, NCERT-accurate, board-realistic questions with verified answers.
            - Section A MCQs: exactly 4 distinct options (no A/B/C/D prefix).
            - Descriptive sections (B, C, D): options must be [].
            - Keep markingSchemeAnswer crisp, accurate, and step-marked (point-wise).
            - Use clean Unicode math/chemistry symbols only — NO LaTeX.
        """.trimIndent()

        val (primary, fallback) = if (preset == SamplePaperPreset.TERM_40) {
            powerPaperModel to fastPaperModel
        } else {
            fastPaperModel to fastPaperModel
        }

        val jsonString = runWithFallback(primary, fallback, primaryTimeoutMs = 20_000L) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonString.isBlank()) throw IllegalStateException("Model returned empty sample paper.")

        val root = JSONObject(jsonString)
        val paperTitle = root.optString("title", "Class $cbseClass $subject Sample Paper")
            .ifBlank { "Class $cbseClass $subject Sample Paper" }
        val sectionsArr = root.getJSONArray("sections")
        val sections = (0 until sectionsArr.length()).map { i ->
            val secObj = sectionsArr.getJSONObject(i)
            val qArr = secObj.getJSONArray("questions")
            val questions = (0 until qArr.length()).map { j ->
                val qObj = qArr.getJSONObject(j)
                val opts = qObj.optJSONArray("options")?.let { oArr ->
                    (0 until oArr.length()).map { oArr.getString(it) }
                }.orEmpty()
                SamplePaperQuestionData(
                    questionNumber = qObj.optString("questionNumber", "Q${j + 1}"),
                    prompt = qObj.getString("prompt"),
                    marks = qObj.optInt("marks", 1),
                    options = opts,
                    markingSchemeAnswer = qObj.optString("markingSchemeAnswer", "")
                )
            }
            SamplePaperSectionData(
                sectionTitle = secObj.getString("sectionTitle"),
                instructions = secObj.optString("instructions", ""),
                questions = questions
            )
        }
        if (sections.isEmpty()) throw IllegalStateException("No paper sections were generated.")

        return SamplePaperData(
            title = paperTitle,
            subject = subject,
            scopeTopic = scopeTopic,
            totalMarks = preset.totalMarks,
            durationMinutes = preset.durationMinutes,
            sections = sections
        )
    }
}
