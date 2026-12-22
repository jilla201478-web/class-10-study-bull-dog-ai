package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

enum class MainDestination(val label: String) {
    STUDY("Study"),
    ASK("Ask"),
    PRACTICE("Practice"),
    NOTEBOOK("Notebook")
}

enum class PracticeMode(val label: String) {
    QUIZ("Quiz"),
    FLASHCARDS("Cards"),
    GRADER("Grader"),
    PAPER("Paper")
}

enum class NotebookTab(val label: String) {
    NOTES("Notes"),
    DECKS("Flashcards"),
    QUIZZES("Quizzes"),
    EVALUATIONS("Graded"),
    PAPERS("Papers")
}

enum class TutorDepth(val id: String, val label: String, val instruction: String) {
    QUICK(
        id = "quick",
        label = "Quick",
        instruction = "Answer directly in under 100 words: exact definition/formula/final answer plus 2–3 crisp revision bullets."
    ),
    BOARD_READY(
        id = "board_ready",
        label = "Board Ready",
        instruction = "Give an accurate, exam-ready CBSE marking-scheme answer (about 120–240 words) with clear steps, formula/table only if needed, and one short Board Exam Tip."
    ),
    DEEP_TUTOR(
        id = "deep_tutor",
        label = "Deep Tutor",
        instruction = "Teach clearly from first principles with intuition, step-by-step derivation or solved numerical, common mistake to avoid, and a Board Exam Tip."
    );

    companion object {
        fun fromId(id: String): TutorDepth =
            entries.firstOrNull { it.id == id } ?: BOARD_READY
    }
}

enum class NoteFormat(val label: String, val subtitle: String) {
    SUMMARY("Chapter Summary", "Structured concepts, headings & exam tips"),
    FORMULAS("Formula Sheet", "Formulas, laws, dates & key definitions"),
    RAPID_REVISION("Rapid Revision", "Last-minute bullet points & high-yield facts")
}

enum class QuizDifficulty(val label: String) {
    FOUNDATION("Foundation"),
    BOARD_LEVEL("Board Level"),
    CHALLENGE("Challenge")
}

enum class SamplePaperPreset(
    val label: String,
    val totalMarks: Int,
    val durationMinutes: Int,
    val structurePrompt: String
) {
    MINI_20(
        label = "Mini Test • 20M",
        totalMarks = 20,
        durationMinutes = 30,
        structurePrompt = "Section A: 4 MCQs (1 mark each = 4M). Section B: 3 Short Answer Qs (2 marks each = 6M). Section C: 2 Analytical Qs (3 marks each = 6M). Section D: 1 Case/Long Q (4 marks = 4M). Total = 20 marks."
    ),
    SPRINT_25(
        label = "Pre-Board • 25M",
        totalMarks = 25,
        durationMinutes = 40,
        structurePrompt = "Section A: 5 MCQs (1 mark each = 5M). Section B: 3 Short Answer Qs (2 marks each = 6M). Section C: 3 Short Answer II Qs (3 marks each = 9M). Section D: 1 Long Answer Q (5 marks = 5M). Total = 25 marks."
    ),
    TERM_40(
        label = "Half-Yearly • 40M",
        totalMarks = 40,
        durationMinutes = 60,
        structurePrompt = "Section A: 8 MCQs (1 mark each = 8M). Section B: 4 Very Short Qs (2 marks each = 8M). Section C: 3 Short Answer Qs (3 marks each = 9M). Section D: 3 Long/Case Qs (5 marks each = 15M). Total = 40 marks."
    )
}

data class QuizQuestionData(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val selectedIndex: Int? = null
) {
    companion object {
        fun listFromJson(jsonString: String): List<QuizQuestionData> {
            return runCatching {
                val arr = JSONArray(jsonString)
                (0 until arr.length()).map { i ->
                    val obj = arr.getJSONObject(i)
                    val optArr = obj.getJSONArray("options")
                    QuizQuestionData(
                        question = obj.getString("question"),
                        options = (0 until optArr.length()).map { optArr.getString(it) },
                        correctIndex = obj.getInt("correctIndex"),
                        explanation = obj.optString("explanation", ""),
                        selectedIndex = if (obj.has("selectedIndex") && !obj.isNull("selectedIndex")) {
                            obj.getInt("selectedIndex")
                        } else {
                            null
                        }
                    )
                }
            }.getOrDefault(emptyList())
        }
    }
}

fun List<QuizQuestionData>.toJsonString(): String {
    val arr = JSONArray()
    forEach { q ->
        val obj = JSONObject()
        obj.put("question", q.question)
        obj.put("options", JSONArray(q.options))
        obj.put("correctIndex", q.correctIndex)
        obj.put("explanation", q.explanation)
        if (q.selectedIndex != null) {
            obj.put("selectedIndex", q.selectedIndex)
        }
        arr.put(obj)
    }
    return arr.toString()
}

data class FlashcardData(
    val frontPrompt: String,
    val backAnswer: String,
    val hint: String = ""
)

data class AnswerEvaluationData(
    val awardedMarks: Double,
    val maxMarks: Int,
    val verdict: String,
    val strengths: List<String>,
    val improvements: List<String>,
    val missingKeywords: List<String>,
    val modelAnswer: String
)

data class SamplePaperQuestionData(
    val questionNumber: String,
    val prompt: String,
    val marks: Int,
    val options: List<String> = emptyList(),
    val markingSchemeAnswer: String
)

data class SamplePaperSectionData(
    val sectionTitle: String,
    val instructions: String,
    val questions: List<SamplePaperQuestionData>
)

data class SamplePaperData(
    val title: String,
    val subject: String,
    val scopeTopic: String,
    val totalMarks: Int,
    val durationMinutes: Int,
    val sections: List<SamplePaperSectionData>
)

fun List<SamplePaperSectionData>.sectionsToJson(): String {
    val arr = JSONArray()
    forEach { sec ->
        val secObj = JSONObject()
        secObj.put("sectionTitle", sec.sectionTitle)
        secObj.put("instructions", sec.instructions)
        val qArr = JSONArray()
        sec.questions.forEach { q ->
            val qObj = JSONObject()
            qObj.put("questionNumber", q.questionNumber)
            qObj.put("prompt", q.prompt)
            qObj.put("marks", q.marks)
            qObj.put("options", JSONArray(q.options))
            qObj.put("markingSchemeAnswer", q.markingSchemeAnswer)
            qArr.put(qObj)
        }
        secObj.put("questions", qArr)
        arr.put(secObj)
    }
    return arr.toString()
}

fun String.sectionsFromJson(): List<SamplePaperSectionData> {
    return runCatching {
        val arr = JSONArray(this)
        (0 until arr.length()).map { i ->
            val secObj = arr.getJSONObject(i)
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
    }.getOrDefault(emptyList())
}

fun List<String>.toJsonArrayString(): String = JSONArray(this).toString()

fun String.fromJsonArrayString(): List<String> {
    return runCatching {
        val arr = JSONArray(this)
        (0 until arr.length()).map { arr.getString(it) }
    }.getOrDefault(emptyList())
}

sealed interface GenerationState {
    data object Idle : GenerationState
    data object Loading : GenerationState
    data class Streaming(val text: String) : GenerationState
    data class Success(val text: String) : GenerationState
    data class Error(val message: String) : GenerationState
}
