package com.example.data.curriculum

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

enum class OfficialPaperCategory(val label: String) {
    ALL("All"),
    PYQ("PYQ"),
    SQP("SQP"),
    MARKING_SCHEME("Marking Scheme")
}

data class OfficialPaperLink(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: OfficialPaperCategory,
    val sessionYear: String,
    val subject: String,
    val sourceHost: String,
    val url: String,
    val isDirectPdf: Boolean = false,
    val navHint: String? = null
)

object OfficialCbsePapers {

    val allLinks: List<OfficialPaperLink> = listOf(
        // Direct Official 2025-26 Class X SQP PDFs (cbseacademic.nic.in)
        OfficialPaperLink(
            id = "sqp_2526_sci_pdf",
            title = "Science (086) Sample Paper",
            subtitle = "Official Class X Sample Question Paper PDF for board exam prep.",
            category = OfficialPaperCategory.SQP,
            sessionYear = "2025–26",
            subject = "Science",
            sourceHost = "cbseacademic.nic.in",
            url = "https://cbseacademic.nic.in/web_material/SQP/ClassX_2025_26/Science-SQP.pdf",
            isDirectPdf = true
        ),
        OfficialPaperLink(
            id = "sqp_2526_maths_std_pdf",
            title = "Mathematics Standard (041) SQP",
            subtitle = "Official Class X Standard Maths Sample Question Paper PDF.",
            category = OfficialPaperCategory.SQP,
            sessionYear = "2025–26",
            subject = "Mathematics",
            sourceHost = "cbseacademic.nic.in",
            url = "https://cbseacademic.nic.in/web_material/SQP/ClassX_2025_26/MathsStandard-SQP.pdf",
            isDirectPdf = true
        ),
        OfficialPaperLink(
            id = "sqp_2526_sst_pdf",
            title = "Social Science (087) Sample Paper",
            subtitle = "Official Class X Social Science Sample Question Paper PDF.",
            category = OfficialPaperCategory.SQP,
            sessionYear = "2025–26",
            subject = "Social Science",
            sourceHost = "cbseacademic.nic.in",
            url = "https://cbseacademic.nic.in/web_material/SQP/ClassX_2025_26/SocialScience-SQP.pdf",
            isDirectPdf = true
        ),

        // Official CBSE Previous Years' Question Papers & Marking Scheme Portals (cbse.gov.in)
        OfficialPaperLink(
            id = "pyq_portal_cbse_gov",
            title = "Previous Years' Question Papers (PYQ)",
            subtitle = "Official board exam question papers archive for Class X across recent years.",
            category = OfficialPaperCategory.PYQ,
            sessionYear = "Board Archive",
            subject = "All Subjects",
            sourceHost = "cbse.gov.in",
            url = "https://www.cbse.gov.in",
            isDirectPdf = false,
            navHint = "Open → Board Examinations → Previous Years' Question Papers → Class X"
        ),
        OfficialPaperLink(
            id = "ms_portal_cbse_gov",
            title = "Board Exam Marking Schemes (MS)",
            subtitle = "Official step-wise model answers and marking guidelines from CBSE.",
            category = OfficialPaperCategory.MARKING_SCHEME,
            sessionYear = "Board Archive",
            subject = "All Subjects",
            sourceHost = "cbse.gov.in",
            url = "https://www.cbse.gov.in",
            isDirectPdf = false,
            navHint = "Open → Board Examinations → Marking Scheme → Class X"
        ),

        // Official Class X Session-wise SQP & Marking Scheme Archives (cbseacademic.nic.in)
        OfficialPaperLink(
            id = "sqp_hub_all",
            title = "Class X SQP Master Portal",
            subtitle = "Official CBSE Academic directory for all Class X Sample Papers & Marking Schemes.",
            category = OfficialPaperCategory.SQP,
            sessionYear = "All Years",
            subject = "All Subjects",
            sourceHost = "cbseacademic.nic.in",
            url = "https://cbseacademic.nic.in/sqp_classx.html",
            isDirectPdf = false
        ),
        OfficialPaperLink(
            id = "sqp_2627_portal",
            title = "SQP & Marking Scheme (2026–27)",
            subtitle = "Latest Class X Maths, Science, SST, English & Hindi SQP + MS PDFs.",
            category = OfficialPaperCategory.SQP,
            sessionYear = "2026–27",
            subject = "All Subjects",
            sourceHost = "cbseacademic.nic.in",
            url = "https://cbseacademic.nic.in/SQP_CLASSX_2026-27.html",
            isDirectPdf = false
        ),
        OfficialPaperLink(
            id = "sqp_2526_portal",
            title = "SQP & Marking Scheme (2025–26)",
            subtitle = "Includes Maths Basic (241), English (184), Hindi A/B & all Marking Schemes.",
            category = OfficialPaperCategory.MARKING_SCHEME,
            sessionYear = "2025–26",
            subject = "All Subjects",
            sourceHost = "cbseacademic.nic.in",
            url = "https://cbseacademic.nic.in/SQP_CLASSX_2025-26.html",
            isDirectPdf = false
        ),
        OfficialPaperLink(
            id = "sqp_2425_portal",
            title = "SQP & Marking Scheme (2024–25)",
            subtitle = "Subject-wise Class X sample question papers and official marking schemes.",
            category = OfficialPaperCategory.SQP,
            sessionYear = "2024–25",
            subject = "All Subjects",
            sourceHost = "cbseacademic.nic.in",
            url = "https://cbseacademic.nic.in/SQP_CLASSX_2024-25.html",
            isDirectPdf = false
        ),
        OfficialPaperLink(
            id = "sqp_2324_portal",
            title = "SQP & Marking Scheme (2023–24)",
            subtitle = "Archived Class X sample papers and official marking scheme PDFs.",
            category = OfficialPaperCategory.MARKING_SCHEME,
            sessionYear = "2023–24",
            subject = "All Subjects",
            sourceHost = "cbseacademic.nic.in",
            url = "https://cbseacademic.nic.in/SQP_CLASSX_2023-24.html",
            isDirectPdf = false
        ),
        OfficialPaperLink(
            id = "sqp_2223_portal",
            title = "SQP & Marking Scheme (2022–23)",
            subtitle = "Previous session Class X sample papers for extra board practice.",
            category = OfficialPaperCategory.SQP,
            sessionYear = "2022–23",
            subject = "All Subjects",
            sourceHost = "cbseacademic.nic.in",
            url = "https://cbseacademic.nic.in/SQP_CLASSX_2022-23.html",
            isDirectPdf = false
        ),
        OfficialPaperLink(
            id = "sqp_2122_portal",
            title = "SQP & MS (2021–22 Term 1 & 2)",
            subtitle = "Extra MCQ + subjective Class X papers from Term 1 and Term 2 exams.",
            category = OfficialPaperCategory.PYQ,
            sessionYear = "2021–22",
            subject = "All Subjects",
            sourceHost = "cbseacademic.nic.in",
            url = "https://cbseacademic.nic.in/SQP_CLASSX_2021-22.html",
            isDirectPdf = false
        ),
        OfficialPaperLink(
            id = "acad_home_qb",
            title = "CBSE Academic Question Banks",
            subtitle = "Official curriculum, competency question banks, and academic circulars.",
            category = OfficialPaperCategory.PYQ,
            sessionYear = "Official",
            subject = "All Subjects",
            sourceHost = "cbseacademic.nic.in",
            url = "https://cbseacademic.nic.in/",
            isDirectPdf = false,
            navHint = "Open → Question Bank → Class X"
        )
    )

    fun filtered(category: OfficialPaperCategory): List<OfficialPaperLink> =
        if (category == OfficialPaperCategory.ALL) allLinks else allLinks.filter { it.category == category }
}

fun openOfficialCbseUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(
            context,
            "No browser found to open official CBSE link.",
            Toast.LENGTH_SHORT
        ).show()
    }
}
