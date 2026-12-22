package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.curriculum.CbseCurriculum
import com.example.data.curriculum.OfficialCbsePapers
import com.example.data.curriculum.OfficialPaperCategory
import com.example.data.curriculum.OfficialPaperLink
import com.example.data.curriculum.openOfficialCbseUrl
import com.example.data.local.SamplePaperEntity
import com.example.data.local.StudyUserPrefs
import com.example.data.model.SamplePaperPreset
import com.example.ui.SamplePaperUiState
import com.example.ui.components.BulldogErrorCard
import com.example.ui.components.BulldogThinkingCard
import com.example.ui.components.FormattedStudyText
import com.example.ui.components.NotebookCard
import com.example.ui.components.SubjectFilterStrip
import com.example.ui.components.cleanStudyMath
import com.example.ui.components.formatStudyDate
import com.example.util.shareStudyText
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun PracticeSamplePaperSection(
    prefs: StudyUserPrefs,
    selectedSubject: String,
    paperState: SamplePaperUiState,
    savedPapers: List<SamplePaperEntity>,
    showOfficialPapers: Boolean,
    onSetShowOfficialPapers: (Boolean) -> Unit,
    onSelectSubject: (String) -> Unit,
    onGeneratePaper: (subject: String, scope: String, preset: SamplePaperPreset) -> Unit,
    onOpenSavedPaper: (SamplePaperEntity) -> Unit,
    onDeletePaper: (Long) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val subjects = remember(prefs.cbseClass, prefs.stream) {
        CbseCurriculum.subjectsFor(prefs.cbseClass, prefs.stream)
    }
    val activeSubjectObj = remember(subjects, selectedSubject) {
        subjects.firstOrNull { it.name == selectedSubject } ?: subjects.first()
    }

    var scopeInput by remember { mutableStateOf("") }
    var selectedPreset by remember { mutableStateOf(SamplePaperPreset.MINI_20) }
    var officialCategory by remember { mutableStateOf(OfficialPaperCategory.ALL) }
    val officialLinks = remember(officialCategory) {
        OfficialCbsePapers.filtered(officialCategory)
    }

    if (paperState is SamplePaperUiState.Viewing) {
        BackHandler { onReset() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (paperState is SamplePaperUiState.Setup) {
            // Source toggle: Official CBSE Web vs AI Mock Paper
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val officialSelected = showOfficialPapers
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(MaterialTheme.shapes.small)
                            .clickable { onSetShowOfficialPapers(true) }
                            .testTag("paper_tab_official"),
                        shape = MaterialTheme.shapes.small,
                        color = if (officialSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                        shadowElevation = if (officialSelected) 1.dp else 0.dp
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = if (officialSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Official CBSE",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (officialSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(MaterialTheme.shapes.small)
                            .clickable { onSetShowOfficialPapers(false) }
                            .testTag("paper_tab_ai_mock"),
                        shape = MaterialTheme.shapes.small,
                        color = if (!officialSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                        shadowElevation = if (!officialSelected) 1.dp else 0.dp
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = if (!officialSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "AI Mock",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (!officialSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        when {
            paperState is SamplePaperUiState.Setup && showOfficialPapers -> {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Official CBSE Class 10",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Verified PYQ archives, SQP PDFs, and marking schemes from cbse.gov.in and cbseacademic.nic.in.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Category Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OfficialPaperCategory.entries.forEach { category ->
                        FilterChip(
                            selected = officialCategory == category,
                            onClick = { officialCategory = category },
                            label = { Text(category.label) },
                            modifier = Modifier.testTag("official_filter_${category.name.lowercase()}")
                        )
                    }
                }

                officialLinks.forEach { link ->
                    OfficialPaperLinkCard(
                        link = link,
                        onOpen = { openOfficialCbseUrl(context, link.url) }
                    )
                }
            }

            paperState is SamplePaperUiState.Setup -> {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "AI mock paper",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Timed Class 10 blueprint papers (Sections A–D) with revealable marking schemes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                NotebookCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SubjectFilterStrip(
                            subjects = subjects,
                            selectedSubject = activeSubjectObj.name,
                            onSelect = onSelectSubject
                        )

                        OutlinedTextField(
                            value = scopeInput,
                            onValueChange = { scopeInput = it },
                            label = { Text("Chapters / Scope (optional)") },
                            placeholder = { Text("e.g., Full Syllabus or Units 1–3") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("paper_scope_input")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = scopeInput == "Full Syllabus",
                                onClick = { scopeInput = "Full Syllabus" },
                                label = { Text("Full Syllabus") }
                            )
                            activeSubjectObj.sampleChapters.take(3).forEach { chapter ->
                                FilterChip(
                                    selected = scopeInput == chapter,
                                    onClick = { scopeInput = chapter },
                                    label = { Text(chapter) }
                                )
                            }
                        }

                        Text(
                            text = "Paper Blueprint",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SamplePaperPreset.entries.forEach { preset ->
                                val selected = selectedPreset == preset
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable { selectedPreset = preset },
                                    shape = MaterialTheme.shapes.small,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "${preset.totalMarks} Marks",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${preset.durationMinutes} min",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                onGeneratePaper(
                                    activeSubjectObj.name,
                                    scopeInput.ifBlank { "Full Syllabus" },
                                    selectedPreset
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("generate_paper_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Generate ${selectedPreset.totalMarks}-Mark Paper")
                        }
                    }
                }

                if (savedPapers.isNotEmpty()) {
                    Text(
                        text = "Saved Sample Papers",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    savedPapers.forEach { entity ->
                        NotebookCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.large)
                                .clickable { onOpenSavedPaper(entity) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "${entity.totalMarks}M",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 12.dp)
                                ) {
                                    Text(
                                        text = entity.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "${entity.subject} • ${entity.durationMinutes} min • ${formatStudyDate(entity.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeletePaper(entity.id) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.cd_delete),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }

            paperState is SamplePaperUiState.Loading -> {
                BulldogThinkingCard(
                    title = "Typesetting your mock paper...",
                    subtitle = "Building CBSE Class 10 Sections A–D for ${paperState.subject} (${paperState.scope})"
                )
            }

            paperState is SamplePaperUiState.Error -> {
                BulldogErrorCard(message = paperState.message, onRetry = onReset)
            }

            paperState is SamplePaperUiState.Viewing -> {
                val paper = paperState.paper
                var remainingSeconds by remember(paper.title) { mutableIntStateOf(paper.durationMinutes * 60) }
                var timerRunning by remember(paper.title) { mutableStateOf(false) }
                val expandedMap = remember(paper.title) { mutableStateMapOf<String, Boolean>() }

                LaunchedEffect(timerRunning, remainingSeconds) {
                    if (timerRunning && remainingSeconds > 0) {
                        delay(1000L)
                        remainingSeconds -= 1
                        if (remainingSeconds == 0) timerRunning = false
                    }
                }

                // Exam Header + Countdown Timer
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${paper.subject} · ${paper.totalMarks} marks",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Timer,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = String.format(
                                            Locale.US,
                                            "%02d:%02d",
                                            remainingSeconds / 60,
                                            remainingSeconds % 60
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                        Text(
                            text = cleanStudyMath(paper.title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { timerRunning = !timerRunning },
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.35f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onPrimary),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(
                                    if (timerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (timerRunning) "Pause timer" else "Start timer")
                            }
                            IconButton(
                                onClick = {
                                    val sb = StringBuilder()
                                    paper.sections.forEach { sec ->
                                        sb.appendLine(sec.sectionTitle)
                                        sec.questions.forEach { q ->
                                            sb.appendLine("${q.questionNumber} [${q.marks}M]: ${q.prompt}")
                                            q.options.forEachIndexed { i, opt ->
                                                sb.appendLine("  ${('A' + i)}) $opt")
                                            }
                                            sb.appendLine()
                                        }
                                    }
                                    shareStudyText(context, paper.title, sb.toString())
                                }
                            ) {
                                Icon(
                                    Icons.Rounded.Share,
                                    contentDescription = "Share sample paper",
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }

                // Sections A–D
                paper.sections.forEach { section ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = section.sectionTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (section.instructions.isNotBlank()) {
                            Text(
                                text = section.instructions,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        section.questions.forEach { q ->
                            val key = "${section.sectionTitle}_${q.questionNumber}"
                            val isExpanded = expandedMap[key] == true
                            NotebookCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = q.questionNumber,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Surface(
                                            shape = MaterialTheme.shapes.extraSmall,
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = "${q.marks} ${if (q.marks == 1) "Mark" else "Marks"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = cleanStudyMath(q.prompt),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                    )
                                    if (q.options.isNotEmpty()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            q.options.forEachIndexed { idx, opt ->
                                                Text(
                                                    text = "${('A' + idx)})  ${cleanStudyMath(opt)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(MaterialTheme.shapes.small)
                                            .clickable { expandedMap[key] = !isExpanded },
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (isExpanded) "Hide Marking Scheme" else "Reveal Marking Scheme",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            Icon(
                                                if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    AnimatedVisibility(visible = isExpanded) {
                                        FormattedStudyText(
                                            markdown = q.markingSchemeAnswer,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onReset,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Generate Another Paper")
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun OfficialPaperLinkCard(
    link: OfficialPaperLink,
    onOpen: () -> Unit
) {
    NotebookCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onOpen)
            .testTag("official_link_${link.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = if (link.isDirectPdf) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (link.isDirectPdf) Icons.Rounded.PictureAsPdf else Icons.Rounded.Public,
                        contentDescription = if (link.isDirectPdf) "Official PDF" else "Official CBSE webpage",
                        tint = if (link.isDirectPdf) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                    ) {
                        Text(
                            text = link.sessionYear,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = if (link.isDirectPdf) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Text(
                            text = if (link.isDirectPdf) "DIRECT PDF" else link.category.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (link.isDirectPdf) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = link.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = link.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!link.navHint.isNullOrBlank()) {
                    Text(
                        text = link.navHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                } else {
                    Text(
                        text = link.sourceHost,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = "Open official CBSE link",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

