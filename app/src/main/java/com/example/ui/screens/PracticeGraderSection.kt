package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.curriculum.CbseCurriculum
import com.example.data.local.StudyUserPrefs
import com.example.ui.EvaluatorUiState
import com.example.ui.components.BulldogErrorCard
import com.example.ui.components.BulldogThinkingCard
import com.example.ui.components.FormattedStudyText
import com.example.ui.components.NotebookCard
import com.example.ui.components.SubjectFilterStrip
import com.example.ui.components.formatMarks
import com.example.util.ImageUtils
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PracticeGraderSection(
    prefs: StudyUserPrefs,
    selectedSubject: String,
    evaluatorState: EvaluatorUiState,
    onSelectSubject: (String) -> Unit,
    onEvaluate: (
        subject: String,
        maxMarks: Int,
        question: String,
        studentAnswer: String,
        bitmap: Bitmap?,
        savedPath: String?
    ) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val subjects = remember(prefs.cbseClass, prefs.stream) {
        CbseCurriculum.subjectsFor(prefs.cbseClass, prefs.stream)
    }
    val activeSubjectObj = remember(subjects, selectedSubject) {
        subjects.firstOrNull { it.name == selectedSubject } ?: subjects.first()
    }

    var questionInput by remember { mutableStateOf("") }
    var answerInput by remember { mutableStateOf("") }
    var maxMarks by remember { mutableIntStateOf(3) }
    var attachedUri by remember { mutableStateOf<Uri?>(null) }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var attachedLocalPath by remember { mutableStateOf<String?>(null) }
    var isProcessingPhoto by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isProcessingPhoto = true
            scope.launch {
                val prepared = ImageUtils.prepareAndSaveImage(context, uri)
                if (prepared != null) {
                    attachedUri = uri
                    attachedBitmap = prepared.bitmap
                    attachedLocalPath = prepared.savedLocalPath
                }
                isProcessingPhoto = false
            }
        }
    }

    if (evaluatorState is EvaluatorUiState.Result) {
        BackHandler { onReset() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        when (evaluatorState) {
            is EvaluatorUiState.Idle -> {
                NotebookCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "CBSE Answer Evaluator",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Get step-wise board marking feedback, missing keywords, and a model answer.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        SubjectFilterStrip(
                            subjects = subjects,
                            selectedSubject = activeSubjectObj.name,
                            onSelect = onSelectSubject
                        )

                        Text(
                            text = "Question Marks Weightage",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(1, 2, 3, 4, 5).forEach { m ->
                                val selected = maxMarks == m
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable { maxMarks = m },
                                    shape = MaterialTheme.shapes.small,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${m}M",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = questionInput,
                            onValueChange = { questionInput = it },
                            label = { Text("Board Question") },
                            placeholder = { Text("Paste or type the exam question...") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("grader_question_input")
                        )

                        OutlinedTextField(
                            value = answerInput,
                            onValueChange = { answerInput = it },
                            label = { Text("Your Answer (or attach handwritten photo)") },
                            placeholder = { Text("Write your answer here...") },
                            minLines = 4,
                            maxLines = 8,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("grader_answer_input")
                        )

                        if (attachedUri != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = attachedUri,
                                    contentDescription = "Handwritten answer photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(MaterialTheme.shapes.small)
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = "Handwritten sheet attached",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        attachedUri = null
                                        attachedBitmap = null
                                        attachedLocalPath = null
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.cd_remove_photo)
                                    )
                                }
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (isProcessingPhoto) "Preparing photo..." else "Upload Handwritten Answer Photo")
                            }
                        }

                        Button(
                            onClick = {
                                onEvaluate(
                                    activeSubjectObj.name,
                                    maxMarks,
                                    questionInput,
                                    answerInput,
                                    attachedBitmap,
                                    attachedLocalPath
                                )
                            },
                            enabled = !isProcessingPhoto,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("grade_answer_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(Icons.Rounded.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Evaluate Against CBSE Rubric")
                        }
                    }
                }
            }

            is EvaluatorUiState.Loading -> {
                BulldogThinkingCard(
                    title = "Grading like a board examiner...",
                    subtitle = "Checking steps, accuracy & NCERT keywords"
                )
            }

            is EvaluatorUiState.Error -> {
                BulldogErrorCard(
                    message = evaluatorState.message,
                    onRetry = onReset
                )
            }

            is EvaluatorUiState.Result -> {
                val eval = evaluatorState.evaluation
                val ratio = if (eval.maxMarks == 0) 0.0 else eval.awardedMarks / eval.maxMarks.toDouble()
                val badgeColor = when {
                    ratio >= 0.8 -> MaterialTheme.colorScheme.tertiary
                    ratio >= 0.5 -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.error
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = badgeColor
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (evaluatorState.isFromHistory) "SAVED EVALUATION" else "EXAMINER SCORE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${formatMarks(eval.awardedMarks)} / ${eval.maxMarks}",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = eval.verdict,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
                        )
                    }
                }

                if (!evaluatorState.localImagePath.isNullOrBlank()) {
                    val file = remember(evaluatorState.localImagePath) { File(evaluatorState.localImagePath) }
                    if (file.exists()) {
                        AsyncImage(
                            model = file,
                            contentDescription = "Evaluated handwritten answer",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(MaterialTheme.shapes.large)
                        )
                    }
                }

                if (eval.strengths.isNotEmpty()) {
                    NotebookCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Strengths",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            eval.strengths.forEach { item ->
                                Text("• $item", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                if (eval.missingKeywords.isNotEmpty()) {
                    NotebookCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Missing NCERT Keywords",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                eval.missingKeywords.forEach { kw ->
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.errorContainer
                                    ) {
                                        Text(
                                            text = kw,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (eval.improvements.isNotEmpty()) {
                    NotebookCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.TrendingUp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "How to Score Full Marks",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            eval.improvements.forEach { item ->
                                Text("• $item", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                if (eval.modelAnswer.isNotBlank()) {
                    NotebookCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Model Board Answer (${eval.maxMarks} Marks)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            FormattedStudyText(markdown = eval.modelAnswer)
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
                    Text("Grade Another Answer")
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
