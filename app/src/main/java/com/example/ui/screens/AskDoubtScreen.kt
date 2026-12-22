package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.curriculum.CbseCurriculum
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatThreadEntity
import com.example.data.local.StudyUserPrefs
import com.example.data.model.GenerationState
import com.example.data.model.TutorDepth
import com.example.ui.components.BulldogErrorCard
import com.example.ui.components.BulldogThinkingCard
import com.example.ui.components.FormattedStudyText
import com.example.ui.components.LanguageChipPill
import com.example.ui.components.MascotAvatar
import com.example.ui.components.NotebookCard
import com.example.ui.components.SubjectFilterStrip
import com.example.ui.components.formatStudyDate
import com.example.util.ImageUtils
import com.example.util.shareStudyText
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AskDoubtScreen(
    prefs: StudyUserPrefs,
    selectedSubject: String,
    messages: List<ChatMessageEntity>,
    threads: List<ChatThreadEntity>,
    streamState: GenerationState,
    speakingId: String?,
    onSelectSubject: (String) -> Unit,
    onSelectTutorDepth: (TutorDepth) -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onOpenLiveVoice: () -> Unit,
    onSendDoubt: (String, Bitmap?, String?) -> Unit,
    onNewChat: () -> Unit,
    onOpenThread: (ChatThreadEntity) -> Unit,
    onDeleteThread: (Long) -> Unit,
    onSaveAnswerToNotebook: (String, String, String) -> Unit,
    onTurnIntoMiniQuiz: (String, String) -> Unit,
    onToggleSpeak: (String, String) -> Unit,
    onCopiedNotice: (String) -> Unit,
    onStopGeneration: () -> Unit,
    onRetryError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val subjects = remember(prefs.cbseClass, prefs.stream) {
        CbseCurriculum.subjectsFor(prefs.cbseClass, prefs.stream)
    }
    val currentSubjectObj = remember(subjects, selectedSubject) {
        subjects.firstOrNull { it.name == selectedSubject } ?: subjects.first()
    }

    var inputText by remember { mutableStateOf("") }
    var attachedUri by remember { mutableStateOf<Uri?>(null) }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var attachedLocalPath by remember { mutableStateOf<String?>(null) }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }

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

    val isBusy = streamState is GenerationState.Loading || streamState is GenerationState.Streaming

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }
    LaunchedEffect(streamState is GenerationState.Loading, streamState is GenerationState.Streaming) {
        if (streamState is GenerationState.Loading || streamState is GenerationState.Streaming) {
            listState.scrollToItem(messages.size)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MascotAvatar(size = 38.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Ask",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Class 10 · ${prefs.language.nativeName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenLiveVoice,
                        modifier = Modifier.testTag("open_live_voice_from_ask")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "Start live voice tutor",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    IconButton(
                        onClick = { showHistorySheet = true },
                        modifier = Modifier.testTag("chat_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = stringResource(R.string.cd_chat_history),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onNewChat,
                        modifier = Modifier.testTag("new_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddComment,
                            contentDescription = stringResource(R.string.cd_new_chat),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Subject Strip
            SubjectFilterStrip(
                subjects = subjects,
                selectedSubject = currentSubjectObj.name,
                onSelect = onSelectSubject,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            // Language & Tutor Depth Selector Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LanguageChipPill(
                    language = prefs.language,
                    onClick = onOpenLanguagePicker
                )
                TutorDepth.entries.forEach { depth ->
                    val selected = prefs.tutorDepth == depth
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectTutorDepth(depth) },
                        label = {
                            Text(
                                text = depth.label,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Message List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (messages.isEmpty() && streamState is GenerationState.Idle) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            MascotAvatar(size = 64.dp)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Stuck on a ${currentSubjectObj.name} doubt?",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Ask a concept, derivation, or attach a textbook photo. Tap the speaker icon on replies to listen aloud.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            Spacer(Modifier.height(18.dp))

                            val prompts = listOf(
                                currentSubjectObj.sampleDoubt,
                                "Give 3 important board questions from ${currentSubjectObj.sampleChapters.firstOrNull() ?: currentSubjectObj.name}.",
                                "Create a comparison table of key terms in ${currentSubjectObj.name}."
                            )
                            prompts.forEach { starter ->
                                NotebookCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clip(MaterialTheme.shapes.large)
                                        .clickable { inputText = starter }
                                ) {
                                    Text(
                                        text = starter,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(messages, key = { it.id }) { msg ->
                        val isUser = msg.role == "user"
                        val speakKey = "chat_msg_${msg.id}"
                        val isLastModel = !isUser && msg.id == messages.lastOrNull { it.role == "model" }?.id
                        ChatBubbleItem(
                            isUser = isUser,
                            text = msg.text,
                            localImagePath = msg.localImagePath,
                            isSpeaking = speakingId == speakKey,
                            showFollowUps = isLastModel && !isBusy,
                            onSaveClick = if (!isUser) {
                                {
                                    val prevQuestion = messages.lastOrNull {
                                        it.role == "user" && it.createdAt <= msg.createdAt
                                    }?.text ?: "${currentSubjectObj.name} Answer"
                                    onSaveAnswerToNotebook(prevQuestion, msg.text, currentSubjectObj.name)
                                }
                            } else null,
                            onCopyClick = if (!isUser) {
                                {
                                    clipboard.setText(AnnotatedString(msg.text))
                                    onCopiedNotice("Answer copied to clipboard")
                                }
                            } else null,
                            onShareClick = if (!isUser) {
                                { shareStudyText(context, "Bulldog AI — ${currentSubjectObj.name}", msg.text) }
                            } else null,
                            onListenClick = if (!isUser) {
                                { onToggleSpeak(speakKey, msg.text) }
                            } else null,
                            onQuickFollowUp = { prompt -> onSendDoubt(prompt, null, null) },
                            onQuizThis = { onTurnIntoMiniQuiz(currentSubjectObj.name, msg.text) }
                        )
                    }

                    when (streamState) {
                        is GenerationState.Loading -> {
                            item(key = "thinking") {
                                BulldogThinkingCard(
                                    title = "Working it out...",
                                    subtitle = "Preparing a ${prefs.tutorDepth.label.lowercase()} CBSE ${currentSubjectObj.name} answer"
                                )
                            }
                        }
                        is GenerationState.Streaming -> {
                            item(key = "streaming") {
                                ChatBubbleItem(
                                    isUser = false,
                                    text = streamState.text,
                                    localImagePath = null,
                                    isSpeaking = false,
                                    showFollowUps = false,
                                    onSaveClick = null,
                                    onCopyClick = null,
                                    onShareClick = null,
                                    onListenClick = null,
                                    onQuickFollowUp = {},
                                    onQuizThis = {}
                                )
                            }
                        }
                        is GenerationState.Error -> {
                            item(key = "error") {
                                BulldogErrorCard(message = streamState.message, onRetry = onRetryError)
                            }
                        }
                        else -> Unit
                    }
                }
            }

            // Composer Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 2.dp
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    if (attachedUri != null || isProcessingPhoto) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (attachedUri != null) {
                                AsyncImage(
                                    model = attachedUri,
                                    contentDescription = "Attached study photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(MaterialTheme.shapes.small)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Photo ready to analyze",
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
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.cd_remove_photo)
                                    )
                                }
                            } else {
                                Text(
                                    text = "Preparing photo...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("attach_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = stringResource(R.string.cd_attach_photo),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = {
                                Text(
                                    text = "Ask a ${currentSubjectObj.name} doubt...",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            maxLines = 4,
                            shape = RoundedCornerShape(20.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                focusedContainerColor = MaterialTheme.colorScheme.background,
                                unfocusedContainerColor = MaterialTheme.colorScheme.background
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("doubt_input_field")
                        )

                        if (isBusy) {
                            Surface(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onStopGeneration)
                                    .testTag("stop_doubt_button"),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Stop,
                                        contentDescription = "Stop generating",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        } else {
                            val canSend = !isProcessingPhoto && (inputText.isNotBlank() || attachedBitmap != null)
                            Surface(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = canSend) {
                                        val q = inputText
                                        val bmp = attachedBitmap
                                        val path = attachedLocalPath
                                        inputText = ""
                                        attachedUri = null
                                        attachedBitmap = null
                                        attachedLocalPath = null
                                        onSendDoubt(q, bmp, path)
                                    }
                                    .testTag("send_doubt_button"),
                                shape = CircleShape,
                                color = if (canSend) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = stringResource(R.string.cd_send_question),
                                        tint = if (canSend) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = "Saved Doubts",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(12.dp))
                if (threads.isEmpty()) {
                    Text(
                        text = "Your solved doubt conversations will appear here offline.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(340.dp)
                    ) {
                        items(threads, key = { it.id }) { thread ->
                            NotebookCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.large)
                                    .clickable {
                                        onOpenThread(thread)
                                        showHistorySheet = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = thread.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "${thread.subject} • Class ${thread.cbseClass} • ${formatStudyDate(thread.updatedAt)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteThread(thread.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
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

@Composable
private fun ChatBubbleItem(
    isUser: Boolean,
    text: String,
    localImagePath: String?,
    isSpeaking: Boolean,
    showFollowUps: Boolean,
    onSaveClick: (() -> Unit)?,
    onCopyClick: (() -> Unit)?,
    onShareClick: (() -> Unit)?,
    onListenClick: (() -> Unit)?,
    onQuickFollowUp: (String) -> Unit,
    onQuizThis: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Top
        ) {
            if (!isUser) {
                MascotAvatar(size = 32.dp)
                Spacer(Modifier.width(8.dp))
            }
            Surface(
                modifier = Modifier.widthIn(max = 540.dp),
                shape = RoundedCornerShape(
                    topStart = if (isUser) 18.dp else 4.dp,
                    topEnd = if (isUser) 4.dp else 18.dp,
                    bottomStart = 18.dp,
                    bottomEnd = 18.dp
                ),
                color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = if (isUser) 0.dp else 1.dp
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    if (!localImagePath.isNullOrBlank()) {
                        val file = remember(localImagePath) { File(localImagePath) }
                        if (file.exists()) {
                            AsyncImage(
                                model = file,
                                contentDescription = "Uploaded doubt photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(MaterialTheme.shapes.small)
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                    }

                    if (isUser) {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        FormattedStudyText(markdown = text)
                        if (onSaveClick != null || onListenClick != null) {
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                if (onListenClick != null) {
                                    IconButton(onClick = onListenClick) {
                                        Icon(
                                            imageVector = if (isSpeaking) Icons.Rounded.StopCircle else Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = if (isSpeaking) "Stop reading" else "Read answer aloud",
                                            tint = if (isSpeaking) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                if (onCopyClick != null) {
                                    IconButton(onClick = onCopyClick) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy answer",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                if (onShareClick != null) {
                                    IconButton(onClick = onShareClick) {
                                        Icon(
                                            imageVector = Icons.Rounded.Share,
                                            contentDescription = "Share answer",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                if (onSaveClick != null) {
                                    IconButton(
                                        onClick = onSaveClick,
                                        modifier = Modifier.testTag("save_reply_note_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.BookmarkAdd,
                                            contentDescription = stringResource(R.string.cd_save_note),
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Smart Follow-Up Action Chips under the latest Bulldog AI reply
        if (showFollowUps) {
            Row(
                modifier = Modifier
                    .padding(start = 40.dp, top = 6.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(CircleShape)
                        .clickable { onQuickFollowUp("Explain that much more simply with an everyday analogy.") },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text("Explain Simpler", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Surface(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(CircleShape)
                        .clickable { onQuickFollowUp("Give one solved CBSE board exam example based on this.") },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text("Solved Example", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Surface(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onQuizThis),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Quiz,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Quiz This (3 MCQs)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
            }
        }
    }
}
