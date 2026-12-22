package com.example.data.curriculum

enum class CbseStream(val id: String, val label: String, val shortLabel: String) {
    CLASS_10_CORE("class_10_core", "Class 10 Board", "Class 10");

    companion object {
        fun fromId(id: String): CbseStream = CLASS_10_CORE

        fun availableForClass(cbseClass: Int): List<CbseStream> = listOf(CLASS_10_CORE)
    }
}

data class CbseSubject(
    val name: String,
    val code: String,
    val sampleChapters: List<String>,
    val sampleDoubt: String
)

object CbseCurriculum {
    const val ACTIVE_CLASS = 10
    val classes = listOf(ACTIVE_CLASS)

    fun subjectsFor(cbseClass: Int = ACTIVE_CLASS, stream: CbseStream = CbseStream.CLASS_10_CORE): List<CbseSubject> =
        class10Subjects

    private val class10Subjects = listOf(
        CbseSubject(
            name = "Mathematics",
            code = "041",
            sampleChapters = listOf(
                "Quadratic Equations",
                "Trigonometry",
                "Triangles",
                "Arithmetic Progressions",
                "Surface Areas & Volumes"
            ),
            sampleDoubt = "Prove that √2 is an irrational number using contradiction."
        ),
        CbseSubject(
            name = "Science",
            code = "086",
            sampleChapters = listOf(
                "Chemical Reactions",
                "Life Processes",
                "Light: Reflection & Refraction",
                "Electricity",
                "Heredity"
            ),
            sampleDoubt = "Explain Ohm's law with the V-I graph and list factors affecting resistance."
        ),
        CbseSubject(
            name = "Social Science",
            code = "087",
            sampleChapters = listOf(
                "Nationalism in Europe",
                "Resources & Development",
                "Power Sharing",
                "Sectors of Indian Economy",
                "Federalism"
            ),
            sampleDoubt = "Compare the unification of Germany and Italy in 3-4 board-ready points."
        ),
        CbseSubject(
            name = "English",
            code = "184",
            sampleChapters = listOf(
                "A Letter to God",
                "Nelson Mandela",
                "Analytical Paragraph",
                "Formal Letter Writing",
                "Reported Speech"
            ),
            sampleDoubt = "Write a concise analytical paragraph format and tips for 5 marks."
        ),
        CbseSubject(
            name = "Hindi",
            code = "002",
            sampleChapters = listOf(
                "Surdas ke Pad",
                "Netaji ka Chashma",
                "Samas & Muhavare",
                "Aupcharik Patra",
                "Anuchhed Lekhan"
            ),
            sampleDoubt = "Explain the difference between Tatpurush and Karmadharaya Samas with examples."
        )
    )
}
