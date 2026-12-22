package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AnswerEvaluationEntity
import com.example.data.local.FlashcardDeckEntity
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.SamplePaperEntity
import com.example.data.local.StudyNoteEntity
import com.example.data.model.NotebookTab
import com.example.data.model.PracticeMode
import com.example.ui.components.EmptyNotebookBanner
import com.example.ui.components.NotebookCard
import com.example.ui.components.formatMarks
import com.example.ui.components.formatStudyDate

@Composable
fun NotebookLibraryScreen(
    activeTab: NotebookTab,
    notes: List<StudyNoteEntity>,
    decks: List<FlashcardDeckEntity>,
    quizzes: List<QuizAttemptEntity>,
    evaluations: List<AnswerEvaluationEntity>,
    papers: List<SamplePaperEntity>,
    onSelectTab: (NotebookTab) -> Unit,
    onOpenNote: (StudyNoteEntity) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onOpenDeck: (FlashcardDeckEntity) -> Unit,
    onDeleteDeck: (Long) -> Unit,
    onOpenQuiz: (QuizAttemptEntity) -> Unit,
    onDeleteQuiz: (Long) -> Unit,
    onOpenEvaluation: (AnswerEvaluationEntity) -> Unit,
    onDeleteEvaluation: (Long) -> Unit,
    onOpenPaper: (SamplePaperEntity) -> Unit,
    onDeletePaper: (Long) -> Unit,
    onLaunchNotesGenerator: () -> Unit,
    onLaunchPractice: (PracticeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    val q = searchQuery.trim().lowercase()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Notebook",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search notes, decks, scores & papers...") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.cd_search_notebook))
                    },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_clear_search))
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.secondary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notebook_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NotebookTab.entries.forEach { tab ->
                        val count = when (tab) {
                            NotebookTab.NOTES -> notes.size
                            NotebookTab.DECKS -> decks.size
                            NotebookTab.QUIZZES -> quizzes.size
                            NotebookTab.EVALUATIONS -> evaluations.size
                            NotebookTab.PAPERS -> papers.size
                        }
                        val selected = activeTab == tab
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
                            label = { Text("${tab.label} ($count)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            when (activeTab) {
                NotebookTab.NOTES -> {
                    val filtered = notes.filter {
                        q.isEmpty() || it.title.lowercase().contains(q) ||
                            it.subject.lowercase().contains(q) || it.chapterTopic.lowercase().contains(q)
                    }
                    if (filtered.isEmpty()) {
                        EmptyNotebookBanner(
                            title = if (q.isEmpty()) "No saved notes yet" else "No matching notes",
                            subtitle = "Generate NCERT summaries, formula sheets, or bookmark answers from Ask Bulldog AI.",
                            actionLabel = "Create Chapter Notes",
                            onAction = onLaunchNotesGenerator
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filtered, key = { it.id }) { note ->
                                NotebookCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.large)
                                        .clickable { onOpenNote(note) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${note.subject} • ${note.noteType}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = note.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = "Class ${note.cbseClass} • ${formatStudyDate(note.createdAt)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onDeleteNote(note.id) }) {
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
                }

                NotebookTab.DECKS -> {
                    val filtered = decks.filter {
                        q.isEmpty() || it.title.lowercase().contains(q) ||
                            it.subject.lowercase().contains(q) || it.topic.lowercase().contains(q)
                    }
                    if (filtered.isEmpty()) {
                        EmptyNotebookBanner(
                            title = if (q.isEmpty()) "No flashcard decks yet" else "No matching decks",
                            subtitle = "Build quick-recall flip decks saved right on your device for exam-day revision.",
                            actionLabel = "Create Flashcards",
                            onAction = { onLaunchPractice(PracticeMode.FLASHCARDS) }
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filtered, key = { it.id }) { deck ->
                                val ratio = if (deck.totalCount == 0) 0f else deck.masteredCount.toFloat() / deck.totalCount.toFloat()
                                NotebookCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.large)
                                        .clickable { onOpenDeck(deck) }
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${deck.subject} • Class ${deck.cbseClass}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.secondary
                                                )
                                                Text(
                                                    text = deck.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            IconButton(onClick = { onDeleteDeck(deck.id) }) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = stringResource(R.string.cd_delete),
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        LinearProgressIndicator(
                                            progress = { ratio },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp)),
                                            color = MaterialTheme.colorScheme.tertiary,
                                            trackColor = MaterialTheme.colorScheme.tertiaryContainer
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "${deck.masteredCount}/${deck.totalCount} mastered • ${formatStudyDate(deck.createdAt)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                NotebookTab.QUIZZES -> {
                    val filtered = quizzes.filter {
                        q.isEmpty() || it.topic.lowercase().contains(q) || it.subject.lowercase().contains(q)
                    }
                    if (filtered.isEmpty()) {
                        EmptyNotebookBanner(
                            title = if (q.isEmpty()) "No quiz attempts yet" else "No matching quizzes",
                            subtitle = "Test yourself with CBSE-style MCQs and keep your accuracy history offline.",
                            actionLabel = "Start MCQ Quiz",
                            onAction = { onLaunchPractice(PracticeMode.QUIZ) }
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filtered, key = { it.id }) { attempt ->
                                val pct = if (attempt.totalQuestions == 0) 0 else (attempt.score * 100) / attempt.totalQuestions
                                NotebookCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.large)
                                        .clickable { onOpenQuiz(attempt) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = if (pct >= 75) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Text(
                                                text = "${attempt.score}/${attempt.totalQuestions}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (pct >= 75) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                            )
                                        }
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(horizontal = 12.dp)
                                        ) {
                                            Text(
                                                text = attempt.topic,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${attempt.subject} • ${attempt.difficulty} • $pct%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onDeleteQuiz(attempt.id) }) {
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
                }

                NotebookTab.EVALUATIONS -> {
                    val filtered = evaluations.filter {
                        q.isEmpty() || it.questionText.lowercase().contains(q) || it.subject.lowercase().contains(q)
                    }
                    if (filtered.isEmpty()) {
                        EmptyNotebookBanner(
                            title = if (q.isEmpty()) "No graded answers yet" else "No matching evaluations",
                            subtitle = "Submit typed or handwritten answers to get CBSE marking-scheme scorecards.",
                            actionLabel = "Grade an Answer",
                            onAction = { onLaunchPractice(PracticeMode.GRADER) }
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filtered, key = { it.id }) { eval ->
                                NotebookCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.large)
                                        .clickable { onOpenEvaluation(eval) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = "${formatMarks(eval.awardedMarks)}/${eval.maxMarks}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                            )
                                        }
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(horizontal = 12.dp)
                                        ) {
                                            Text(
                                                text = eval.questionText,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${eval.subject} • Class ${eval.cbseClass} • ${formatStudyDate(eval.createdAt)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onDeleteEvaluation(eval.id) }) {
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
                }

                NotebookTab.PAPERS -> {
                    val filtered = papers.filter {
                        q.isEmpty() || it.title.lowercase().contains(q) ||
                            it.subject.lowercase().contains(q) || it.scopeTopic.lowercase().contains(q)
                    }
                    if (filtered.isEmpty()) {
                        EmptyNotebookBanner(
                            title = if (q.isEmpty()) "No mock papers yet" else "No matching papers",
                            subtitle = "Generate timed CBSE Sections A–D sample papers with marking schemes saved offline.",
                            actionLabel = "Generate Sample Paper",
                            onAction = { onLaunchPractice(PracticeMode.PAPER) }
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filtered, key = { it.id }) { paper ->
                                NotebookCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.large)
                                        .clickable { onOpenPaper(paper) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = "${paper.totalMarks}M",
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
                                                text = paper.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${paper.subject} • ${paper.durationMinutes} min • ${formatStudyDate(paper.createdAt)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onDeletePaper(paper.id) }) {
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
                }
            }
        }
    }
}
