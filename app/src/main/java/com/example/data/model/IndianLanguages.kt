package com.example.data.model

/**
 * All 22 official languages listed in the Eighth Schedule of the Constitution of India,
 * plus English (associate official language widely used in CBSE examinations).
 */
data class IndianLanguage(
    val id: String,
    val englishName: String,
    val nativeName: String,
    val shortBadge: String,
    val bcp47Tag: String,
    val isRtl: Boolean = false
) {
    fun promptRule(): String = if (id == "en") {
        "Respond in clear, natural Indian English suitable for CBSE Class 10 students."
    } else {
        "Respond strictly in $englishName ($nativeName) using its authentic native script. Keep standard mathematical symbols, formulas, chemical equations, SI units, and essential CBSE technical keywords in English in parentheses where helpful for board exams."
    }
}

object IndianLanguages {
    val ENGLISH = IndianLanguage("en", "English", "English", "EN", "en-IN")

    val all: List<IndianLanguage> = listOf(
        ENGLISH,
        IndianLanguage("hi", "Hindi", "हिन्दी", "हि", "hi-IN"),
        IndianLanguage("as", "Assamese", "অসমীয়া", "অস", "as-IN"),
        IndianLanguage("bn", "Bengali", "বাংলা", "বা", "bn-IN"),
        IndianLanguage("brx", "Bodo", "बड़ो", "बड़ो", "brx-IN"),
        IndianLanguage("doi", "Dogri", "डोगरी", "डो", "doi-IN"),
        IndianLanguage("gu", "Gujarati", "ગુજરાતી", "ગુ", "gu-IN"),
        IndianLanguage("kn", "Kannada", "ಕನ್ನಡ", "ಕ", "kn-IN"),
        IndianLanguage("ks", "Kashmiri", "کٲشُر", "کٲ", "ks-IN", isRtl = true),
        IndianLanguage("kok", "Konkani", "कोंकणी", "कों", "kok-IN"),
        IndianLanguage("mai", "Maithili", "मैथिली", "मै", "mai-IN"),
        IndianLanguage("ml", "Malayalam", "മലയാളം", "മ", "ml-IN"),
        IndianLanguage("mni", "Manipuri (Meitei)", "মৈতৈলোন্", "মৈ", "mni-IN"),
        IndianLanguage("mr", "Marathi", "मराठी", "म", "mr-IN"),
        IndianLanguage("ne", "Nepali", "नेपाली", "ने", "ne-IN"),
        IndianLanguage("or", "Odia", "ଓଡ଼ିଆ", "ଓ", "or-IN"),
        IndianLanguage("pa", "Punjabi", "ਪੰਜਾਬੀ", "ਪੰ", "pa-IN"),
        IndianLanguage("sa", "Sanskrit", "संस्कृतम्", "सं", "sa-IN"),
        IndianLanguage("sat", "Santali", "ᱥᱟᱱᱛᱟᱲᱤ", "ᱥᱟ", "sat-IN"),
        IndianLanguage("sd", "Sindhi", "سنڌي", "س", "sd-IN", isRtl = true),
        IndianLanguage("ta", "Tamil", "தமிழ்", "த", "ta-IN"),
        IndianLanguage("te", "Telugu", "తెలుగు", "తె", "te-IN"),
        IndianLanguage("ur", "Urdu", "اردو", "ار", "ur-IN", isRtl = true)
    )

    fun fromId(id: String?): IndianLanguage =
        all.firstOrNull { it.id == id } ?: ENGLISH
}
