package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.curriculum.CbseCurriculum
import com.example.data.local.StudyNoteEntity
import com.example.data.local.StudyUserPrefs
import com.example.data.model.GenerationState
import com.example.data.model.NoteFormat
import com.example.ui.NotesGeneratorState
import com.example.ui.components.BulldogErrorCard
import com.example.ui.components.BulldogThinkingCard
import com.example.ui.components.FormattedStudyText
import com.example.ui.components.NotebookCard
import com.example.ui.components.SubjectFilterStrip
import com.example.ui.components.formatStudyDate
import com.example.util.shareStudyText

@Composable
fun NotesGeneratorScreen(
    prefs: StudyUserPrefs,
    state: NotesGeneratorState,
    speakingId: String?,
    onToggleSpeak: (String, String) -> Unit,
    onCopiedNotice: (String) -> Unit,
    onUpdateDraft: (subject: String?, topic: String?, format: NoteFormat?) -> Unit,
    onGenerate: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val subjects = remember(prefs.cbseClass, prefs.stream) {
        CbseCurriculum.subjectsFor(prefs.cbseClass, prefs.stream)
    }
    val activeSubjectObj = remember(subjects, state.subject) {
        subjects.firstOrNull { it.name == state.subject } ?: subjects.first()
    }
    val isBusy = state.generation is GenerationState.Loading || state.generation is GenerationState.Streaming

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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose, modifier = Modifier.testTag("notes_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Notes & Formula Sheet",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Class ${prefs.cbseClass} • Tables, formulas & voice read-aloud",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SubjectFilterStrip(
                    subjects = subjects,
                    selectedSubject = activeSubjectObj.name,
                    onSelect = { onUpdateDraft(it, null, null) }
                )

                OutlinedTextField(
                    value = state.chapterTopic,
                    onValueChange = { onUpdateDraft(null, it, null) },
                    label = { Text("Chapter or Topic") },
                    placeholder = { Text("e.g., Electrostatics, National Income") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notes_topic_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    activeSubjectObj.sampleChapters.forEach { chapter ->
                        FilterChip(
                            selected = state.chapterTopic == chapter,
                            onClick = { onUpdateDraft(null, chapter, null) },
                            label = { Text(chapter) }
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Note Format",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NoteFormat.entries.forEach { fmt ->
                            val selected = state.format == fmt
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onUpdateDraft(null, null, fmt) },
                                shape = MaterialTheme.shapes.small,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                    Text(
                                        text = fmt.label.replace(" ", "\n"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onGenerate,
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("generate_notes_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isBusy) "Writing notes..." else "Generate ${state.format.label}")
                }

                when (val gen = state.generation) {
                    is GenerationState.Idle -> Unit
                    is GenerationState.Loading -> {
                        BulldogThinkingCard(
                            title = "Drafting your revision sheet...",
                            subtitle = "Organizing NCERT concepts for ${state.chapterTopic}"
                        )
                    }
                    is GenerationState.Streaming -> {
                        NotebookCard(modifier = Modifier.fillMaxWidth()) {
                            FormattedStudyText(
                                markdown = gen.text,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                    is GenerationState.Success -> {
                        val speakKey = "gen_notes_active"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (state.isSaved) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Saved offline",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                }
                            } else {
                                Spacer(Modifier.width(1.dp))
                            }
                            Row {
                                IconButton(onClick = { onToggleSpeak(speakKey, gen.text) }) {
                                    Icon(
                                        imageVector = if (speakingId == speakKey) Icons.Rounded.StopCircle else Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = "Read notes aloud",
                                        tint = if (speakingId == speakKey) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = {
                                    clipboard.setText(AnnotatedString(gen.text))
                                    onCopiedNotice("Notes copied")
                                }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy notes")
                                }
                                IconButton(onClick = {
                                    shareStudyText(context, "${state.chapterTopic} — ${state.format.label}", gen.text)
                                }) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share notes")
                                }
                            }
                        }
                        NotebookCard(modifier = Modifier.fillMaxWidth()) {
                            FormattedStudyText(
                                markdown = gen.text,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                    is GenerationState.Error -> {
                        BulldogErrorCard(message = gen.message, onRetry = onGenerate)
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun SavedNoteReaderScreen(
    note: StudyNoteEntity,
    speakingId: String?,
    onToggleSpeak: (String, String) -> Unit,
    onCopiedNotice: (String) -> Unit,
    onClose: () -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val speakKey = "saved_note_${note.id}"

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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = note.noteType,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "${note.subject} • Class ${note.cbseClass}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = { onToggleSpeak(speakKey, note.content) }) {
                    Icon(
                        imageVector = if (speakingId == speakKey) Icons.Rounded.StopCircle else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Listen to note",
                        tint = if (speakingId == speakKey) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = {
                    clipboard.setText(AnnotatedString(note.content))
                    onCopiedNotice("Note copied")
                }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy note")
                }
                IconButton(onClick = { shareStudyText(context, note.title, note.content) }) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share note")
                }
                IconButton(onClick = { onDelete(note.id) }) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = formatStudyDate(note.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                NotebookCard(modifier = Modifier.fillMaxWidth()) {
                    FormattedStudyText(
                        markdown = note.content,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
