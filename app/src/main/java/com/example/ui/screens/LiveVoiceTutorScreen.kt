package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.curriculum.CbseCurriculum
import com.example.data.local.StudyUserPrefs
import com.example.data.model.IndianLanguage
import com.example.ui.components.BulldogErrorCard
import com.example.ui.components.LanguageChipPill
import com.example.ui.components.MascotAvatar
import com.example.ui.components.NotebookCard
import com.example.ui.components.SubjectFilterStrip
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AudioTranscriptionConfig
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.liveGenerationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private const val TAG = "LiveVoiceTutor"
private const val LIVE_MODEL_NAME = "gemini-4-live"
private val TUTOR_VOICES = listOf("Fola", "Kore", "Puck", "Fenrir")

private sealed interface LiveVoiceState {
    data object Idle : LiveVoiceState
    data object Connecting : LiveVoiceState
    data object Active : LiveVoiceState
    data object PermissionDenied : LiveVoiceState
    data class Error(val message: String) : LiveVoiceState
}

@OptIn(PublicPreviewAPI::class)
@Composable
fun LiveVoiceTutorScreen(
    prefs: StudyUserPrefs,
    selectedSubject: String,
    onSelectSubject: (String) -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onClose: () -> Unit,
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

    var selectedVoice by remember { mutableStateOf("Fola") }
    var liveState by remember { mutableStateOf<LiveVoiceState>(LiveVoiceState.Idle) }
    var activeSession by remember { mutableStateOf<LiveSession?>(null) }
    var sessionSeconds by remember { mutableLongStateOf(0L) }

    fun stopSession() {
        val toClose = activeSession
        activeSession = null
        if (toClose != null) {
            scope.launch {
                runCatching { toClose.stopAudioConversation() }
                runCatching { toClose.close() }
            }
        }
        if (liveState is LiveVoiceState.Active || liveState is LiveVoiceState.Connecting) {
            liveState = LiveVoiceState.Idle
        }
    }

    @SuppressLint("MissingPermission")
    fun startSession(lang: IndianLanguage, subject: String, voiceName: String) {
        if (liveState is LiveVoiceState.Connecting || liveState is LiveVoiceState.Active) return
        liveState = LiveVoiceState.Connecting
        sessionSeconds = 0L

        scope.launch {
            try {
                val systemText = """
                    You are Bulldog AI, a warm, patient, and crisp real-time voice tutor for a CBSE Class ${prefs.cbseClass} (${prefs.stream.label}) student studying $subject.
                    ${lang.promptRule()}
                    Speak naturally in short, clear tutoring turns (2–4 sentences at a time) so the student can interrupt or reply easily.
                    Never read markdown symbols, hashes, or asterisks aloud. Focus on NCERT accuracy, formulas, intuition, and exam readiness.
                """.trimIndent()

                val liveModel = Firebase.ai.liveModel(
                    modelName = LIVE_MODEL_NAME,
                    generationConfig = liveGenerationConfig {
                        responseModality = ResponseModality.AUDIO
                        speechConfig = SpeechConfig(voice = Voice(voiceName))
                        inputAudioTranscription = AudioTranscriptionConfig()
                        outputAudioTranscription = AudioTranscriptionConfig()
                    },
                    systemInstruction = content { text(systemText) }
                )

                val session = liveModel.connect()
                activeSession = session
                session.startAudioConversation()
                liveState = LiveVoiceState.Active
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Live voice session failed", e)
                val msg = e.localizedMessage ?: "Couldn't start live voice session. Check your connection and retry."
                liveState = LiveVoiceState.Error(msg)
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startSession(prefs.language, activeSubjectObj.name, selectedVoice)
        } else {
            liveState = LiveVoiceState.PermissionDenied
        }
    }

    fun requestStartOrPermission() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            startSession(prefs.language, activeSubjectObj.name, selectedVoice)
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(liveState) {
        if (liveState is LiveVoiceState.Active) {
            while (liveState is LiveVoiceState.Active) {
                delay(1000L)
                sessionSeconds++
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            val toClose = activeSession
            activeSession = null
            if (toClose != null) {
                scope.launch {
                    runCatching { toClose.stopAudioConversation() }
                    runCatching { toClose.close() }
                }
            }
        }
    }

    BackHandler {
        stopSession()
        onClose()
    }

    val pulseTransition = rememberInfiniteTransition(label = "voice_pulse")
    val outerScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "outer_scale"
    )
    val midScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mid_scale"
    )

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
            // Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        stopSession()
                        onClose()
                    },
                    modifier = Modifier.testTag("live_voice_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Live Voice Tutor",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Real-time AI • ${prefs.language.nativeName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                LanguageChipPill(
                    language = prefs.language,
                    onClick = {
                        if (liveState is LiveVoiceState.Active) stopSession()
                        onOpenLanguagePicker()
                    }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Subject & Voice Selector
                SubjectFilterStrip(
                    subjects = subjects,
                    selectedSubject = activeSubjectObj.name,
                    onSelect = {
                        if (liveState is LiveVoiceState.Active) stopSession()
                        onSelectSubject(it)
                    }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Voice:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TUTOR_VOICES.forEach { voice ->
                        val selected = selectedVoice == voice
                        FilterChip(
                            selected = selected,
                            onClick = {
                                if (liveState is LiveVoiceState.Active) stopSession()
                                selectedVoice = voice
                            },
                            label = { Text(voice) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        )
                    }
                }

                // Pulsing Live Voice Orb Stage
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val statusText = when (liveState) {
                            is LiveVoiceState.Idle -> "Ready · ${prefs.language.englishName}"
                            is LiveVoiceState.Connecting -> "Connecting…"
                            is LiveVoiceState.Active -> "Live · ${String.format(Locale.US, "%02d:%02d", sessionSeconds / 60, sessionSeconds % 60)}"
                            is LiveVoiceState.PermissionDenied -> "Microphone access needed"
                            is LiveVoiceState.Error -> "Connection interrupted"
                        }

                        Surface(
                            shape = CircleShape,
                            color = when (liveState) {
                                is LiveVoiceState.Active -> MaterialTheme.colorScheme.tertiaryContainer
                                is LiveVoiceState.Connecting -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                        ) {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelMedium,
                                color = when (liveState) {
                                    is LiveVoiceState.Active -> MaterialTheme.colorScheme.onTertiaryContainer
                                    is LiveVoiceState.Connecting -> MaterialTheme.colorScheme.onSecondaryContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }

                        Spacer(Modifier.height(28.dp))

                        Box(
                            modifier = Modifier.size(180.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val active = liveState is LiveVoiceState.Active
                            val connecting = liveState is LiveVoiceState.Connecting
                            val ringColor = MaterialTheme.colorScheme.secondary

                            Box(
                                modifier = Modifier
                                    .size(152.dp)
                                    .scale(if (active) outerScale else if (connecting) midScale else 1f)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(
                                                ringColor.copy(alpha = if (active) 0.28f else 0.12f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                            Box(
                                modifier = Modifier
                                    .size(116.dp)
                                    .scale(if (active) midScale else 1f)
                                    .clip(CircleShape)
                                    .background(ringColor.copy(alpha = if (active) 0.20f else 0.08f))
                            )
                            MascotAvatar(size = 84.dp)
                        }

                        Spacer(Modifier.height(20.dp))

                        Text(
                            text = activeSubjectObj.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (liveState is LiveVoiceState.Active) {
                                "Speak freely — ask formulas, steps, or a quick verbal quiz."
                            } else {
                                "Hands-free conversation in ${prefs.language.nativeName} (${prefs.language.englishName})."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(26.dp))

                        val isRunning = liveState is LiveVoiceState.Active || liveState is LiveVoiceState.Connecting
                        Button(
                            onClick = {
                                if (isRunning) stopSession() else requestStartOrPermission()
                            },
                            modifier = Modifier
                                .height(54.dp)
                                .widthIn(min = 210.dp)
                                .testTag("live_voice_call_button"),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRunning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                                contentColor = if (isRunning) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onSecondary
                            )
                        ) {
                            Icon(
                                imageVector = if (isRunning) Icons.Rounded.CallEnd else Icons.Rounded.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = when (liveState) {
                                    is LiveVoiceState.Active -> "End conversation"
                                    is LiveVoiceState.Connecting -> "Cancel"
                                    else -> "Start voice call"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }

                when (val s = liveState) {
                    is LiveVoiceState.PermissionDenied -> {
                        BulldogErrorCard(
                            message = "Microphone access is needed for live voice conversations. Please allow RECORD_AUDIO permission and try again.",
                            onRetry = { requestStartOrPermission() }
                        )
                    }
                    is LiveVoiceState.Error -> {
                        BulldogErrorCard(
                            message = s.message,
                            onRetry = { requestStartOrPermission() }
                        )
                    }
                    else -> Unit
                }

                // Helpful voice prompt suggestions
                NotebookCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Try Asking Aloud",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        listOf(
                            "\"Explain ${activeSubjectObj.sampleChapters.firstOrNull() ?: activeSubjectObj.name} in simple words.\"",
                            "\"Take my 3-question viva test on ${activeSubjectObj.name}.\"",
                            "\"How should I write a 5-mark board answer on this chapter?\""
                        ).forEach { tip ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = tip,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
