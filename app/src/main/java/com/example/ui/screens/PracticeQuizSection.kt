package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.curriculum.CbseCurriculum
import com.example.data.local.StudyUserPrefs
import com.example.data.model.QuizDifficulty
import com.example.ui.QuizUiState
import com.example.ui.components.BulldogErrorCard
import com.example.ui.components.BulldogThinkingCard
import com.example.ui.components.CircularProgressGauge
import com.example.ui.components.NotebookCard
import com.example.ui.components.SubjectFilterStrip
import com.example.ui.components.cleanStudyMath
import com.example.util.shareStudyText
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun PracticeQuizSection(
    prefs: StudyUserPrefs,
    selectedSubject: String,
    quizState: QuizUiState,
    onSelectSubject: (String) -> Unit,
    onStartQuiz: (subject: String, topic: String, difficulty: QuizDifficulty, count: Int) -> Unit,
    onSelectOption: (Int) -> Unit,
    onMoveQuestion: (Int) -> Unit,
    onJumpToQuestion: (Int) -> Unit,
    onFinishQuiz: () -> Unit,
    onRetryWrong: () -> Unit,
    onResetQuiz: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val subjects = remember(prefs.cbseClass, prefs.stream) {
        CbseCurriculum.subjectsFor(prefs.cbseClass, prefs.stream)
    }
    val activeSubjectObj = remember(subjects, selectedSubject) {
        subjects.firstOrNull { it.name == selectedSubject } ?: subjects.first()
    }

    var topicInput by remember { mutableStateOf("") }
    var difficulty by remember { mutableStateOf(QuizDifficulty.BOARD_LEVEL) }
    var questionCount by remember { mutableIntStateOf(5) }

    if (quizState is QuizUiState.InProgress || quizState is QuizUiState.Review) {
        BackHandler { onResetQuiz() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        when (quizState) {
            is QuizUiState.Setup -> {
                NotebookCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Build a CBSE MCQ Quiz",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Class ${prefs.cbseClass} • Live timer, instant NCERT explanations & retry-wrongs",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        SubjectFilterStrip(
                            subjects = subjects,
                            selectedSubject = activeSubjectObj.name,
                            onSelect = onSelectSubject
                        )

                        OutlinedTextField(
                            value = topicInput,
                            onValueChange = { topicInput = it },
                            label = { Text("Chapter or Topic") },
                            placeholder = { Text("e.g., ${activeSubjectObj.sampleChapters.firstOrNull() ?: "Full Syllabus"}") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quiz_topic_input")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            activeSubjectObj.sampleChapters.forEach { chapter ->
                                FilterChip(
                                    selected = topicInput == chapter,
                                    onClick = { topicInput = chapter },
                                    label = { Text(chapter) }
                                )
                            }
                        }

                        Text(
                            text = "Difficulty",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuizDifficulty.entries.forEach { diff ->
                                val selected = difficulty == diff
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable { difficulty = diff },
                                    shape = MaterialTheme.shapes.small,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = diff.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Questions",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(5, 10, 15).forEach { count ->
                                val selected = questionCount == count
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable { questionCount = count },
                                    shape = MaterialTheme.shapes.small,
                                    color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$count MCQs",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                onStartQuiz(
                                    activeSubjectObj.name,
                                    topicInput.ifBlank { activeSubjectObj.sampleChapters.firstOrNull() ?: activeSubjectObj.name },
                                    difficulty,
                                    questionCount
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("start_quiz_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Generate Quiz")
                        }
                    }
                }
            }

            is QuizUiState.Loading -> {
                BulldogThinkingCard(
                    title = "Setting your question paper...",
                    subtitle = "Preparing ${quizState.subject} MCQs on ${quizState.topic}"
                )
            }

            is QuizUiState.Error -> {
                BulldogErrorCard(message = quizState.message, onRetry = onResetQuiz)
            }

            is QuizUiState.InProgress -> {
                var elapsedSec by remember(quizState.startedAtMillis) { mutableLongStateOf(0L) }
                LaunchedEffect(quizState.startedAtMillis) {
                    while (true) {
                        elapsedSec = ((System.currentTimeMillis() - quizState.startedAtMillis) / 1000L).coerceAtLeast(0L)
                        delay(1000L)
                    }
                }

                val question = quizState.questions[quizState.currentIndex]
                val answeredCount = quizState.questions.count { it.selectedIndex != null }
                val progress = (quizState.currentIndex + 1).toFloat() / quizState.questions.size.toFloat()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${quizState.subject} • ${quizState.difficulty.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = quizState.topic,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = String.format(Locale.US, "%02d:%02d", elapsedSec / 60, elapsedSec % 60),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                // Interactive Question Navigator Dots
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quizState.questions.forEachIndexed { idx, qItem ->
                        val isCurrent = idx == quizState.currentIndex
                        val dotBg = when {
                            qItem.selectedIndex == null -> if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            qItem.selectedIndex == qItem.correctIndex -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.error
                        }
                        val dotText = if (qItem.selectedIndex == null && !isCurrent) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onPrimary
                        }
                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { onJumpToQuestion(idx) },
                            shape = CircleShape,
                            color = dotBg,
                            border = if (isCurrent) BorderStroke(2.dp, MaterialTheme.colorScheme.secondary) else null
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = dotText
                                )
                            }
                        }
                    }
                }

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.secondaryContainer
                )

                NotebookCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = cleanStudyMath(question.question),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        val optionLetters = listOf("A", "B", "C", "D")
                        question.options.forEachIndexed { idx, opt ->
                            val isSelected = question.selectedIndex == idx
                            val isCorrect = idx == question.correctIndex
                            val isAnswered = question.selectedIndex != null

                            val containerColor = when {
                                !isAnswered -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                isCorrect -> MaterialTheme.colorScheme.tertiaryContainer
                                isSelected && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                                else -> MaterialTheme.colorScheme.surface
                            }
                            val borderColor = when {
                                !isAnswered -> MaterialTheme.colorScheme.outlineVariant
                                isCorrect -> MaterialTheme.colorScheme.tertiary
                                isSelected && !isCorrect -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable(enabled = !isAnswered) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectOption(idx)
                                    }
                                    .testTag("quiz_option_$idx"),
                                shape = MaterialTheme.shapes.medium,
                                color = containerColor,
                                border = BorderStroke(1.5.dp, borderColor)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isAnswered && isCorrect) {
                                            MaterialTheme.colorScheme.tertiary
                                        } else if (isAnswered && isSelected) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = optionLetters.getOrElse(idx) { "${idx + 1}" },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = cleanStudyMath(opt),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isAnswered && isCorrect) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = "Correct",
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    } else if (isAnswered && isSelected) {
                                        Icon(
                                            Icons.Rounded.Cancel,
                                            contentDescription = "Incorrect",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (question.selectedIndex != null && question.explanation.isNotBlank()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        Icons.Rounded.Lightbulb,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = cleanStudyMath(question.explanation),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { onMoveQuestion(-1) },
                        enabled = quizState.currentIndex > 0,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Prev")
                    }

                    Text(
                        text = "$answeredCount/${quizState.questions.size} answered",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (quizState.currentIndex < quizState.questions.lastIndex) {
                        Button(
                            onClick = { onMoveQuestion(1) },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Next")
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    } else {
                        Button(
                            onClick = onFinishQuiz,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("finish_quiz_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            )
                        ) {
                            Text("Finish & Save")
                        }
                    }
                }
            }

            is QuizUiState.Review -> {
                val score = quizState.questions.count { it.selectedIndex == it.correctIndex }
                val total = quizState.questions.size.coerceAtLeast(1)
                val wrongCount = total - score
                val pct = (score * 100) / total

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (quizState.isFromHistory) "Saved quiz report" else "Quiz complete",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "$score / $total correct",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Text(
                                text = "${quizState.subject} · ${quizState.topic}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                            )
                            if (quizState.elapsedSeconds > 0L) {
                                Text(
                                    text = "Time ${quizState.elapsedSeconds / 60}m ${quizState.elapsedSeconds % 60}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        CircularProgressGauge(
                            progress = score.toFloat() / total.toFloat(),
                            size = 86.dp,
                            strokeWidth = 8.dp,
                            activeColor = MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (wrongCount > 0) {
                        OutlinedButton(
                            onClick = onRetryWrong,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Retry $wrongCount Wrong")
                        }
                    }
                    IconButton(
                        onClick = {
                            shareStudyText(
                                context,
                                "Bulldog AI Quiz Score",
                                "Scored $score/$total ($pct%) in ${quizState.subject} — ${quizState.topic} (${quizState.difficulty.label})!"
                            )
                        }
                    ) {
                        Icon(
                            Icons.Rounded.Share,
                            contentDescription = "Share quiz score",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                quizState.questions.forEachIndexed { idx, q ->
                    val correct = q.selectedIndex == q.correctIndex
                    NotebookCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Question ${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (correct) "CORRECT" else "REVIEW",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (correct) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                                )
                            }
                            Text(
                                text = cleanStudyMath(q.question),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Text(
                                text = "Answer: ${cleanStudyMath(q.options.getOrElse(q.correctIndex) { "" })}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            if (q.explanation.isNotBlank()) {
                                Text(
                                    text = cleanStudyMath(q.explanation),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = onResetQuiz,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Start New Quiz")
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
