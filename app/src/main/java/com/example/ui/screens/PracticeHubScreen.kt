package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.FlashcardDeckEntity
import com.example.data.local.FlashcardEntity
import com.example.data.local.SamplePaperEntity
import com.example.data.local.StudyUserPrefs
import com.example.data.model.PracticeMode
import com.example.data.model.QuizDifficulty
import com.example.data.model.SamplePaperPreset
import com.example.ui.EvaluatorUiState
import com.example.ui.FlashcardUiState
import com.example.ui.QuizUiState
import com.example.ui.SamplePaperUiState

@Composable
fun PracticeHubScreen(
    prefs: StudyUserPrefs,
    practiceMode: PracticeMode,
    selectedSubject: String,
    quizState: QuizUiState,
    flashcardState: FlashcardUiState,
    evaluatorState: EvaluatorUiState,
    samplePaperState: SamplePaperUiState,
    decks: List<FlashcardDeckEntity>,
    activeCards: List<FlashcardEntity>,
    savedPapers: List<SamplePaperEntity>,
    showOfficialPapers: Boolean,
    onSetShowOfficialPapers: (Boolean) -> Unit,
    onSelectMode: (PracticeMode) -> Unit,
    onSelectSubject: (String) -> Unit,
    onStartQuiz: (String, String, QuizDifficulty, Int) -> Unit,
    onSelectQuizOption: (Int) -> Unit,
    onMoveQuizQuestion: (Int) -> Unit,
    onJumpToQuizQuestion: (Int) -> Unit,
    onFinishQuiz: () -> Unit,
    onRetryWrongQuiz: () -> Unit,
    onResetQuiz: () -> Unit,
    onGenerateDeck: (String, String, Int) -> Unit,
    onOpenDeck: (FlashcardDeckEntity) -> Unit,
    onCloseDeck: () -> Unit,
    onMarkCard: (Long, Long, Boolean) -> Unit,
    onDeleteDeck: (Long) -> Unit,
    onEvaluateAnswer: (String, Int, String, String, Bitmap?, String?) -> Unit,
    onResetEvaluator: () -> Unit,
    onGeneratePaper: (String, String, SamplePaperPreset) -> Unit,
    onOpenSavedPaper: (SamplePaperEntity) -> Unit,
    onDeletePaper: (Long) -> Unit,
    onResetPaper: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                    text = "Practice",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        PracticeMode.entries.forEach { mode ->
                            val selected = practiceMode == mode
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onSelectMode(mode) }
                                    .testTag("practice_mode_${mode.name.lowercase()}"),
                                shape = MaterialTheme.shapes.small,
                                color = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
                                shadowElevation = if (selected) 1.dp else 0.dp
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            when (practiceMode) {
                PracticeMode.QUIZ -> PracticeQuizSection(
                    prefs = prefs,
                    selectedSubject = selectedSubject,
                    quizState = quizState,
                    onSelectSubject = onSelectSubject,
                    onStartQuiz = onStartQuiz,
                    onSelectOption = onSelectQuizOption,
                    onMoveQuestion = onMoveQuizQuestion,
                    onJumpToQuestion = onJumpToQuizQuestion,
                    onFinishQuiz = onFinishQuiz,
                    onRetryWrong = onRetryWrongQuiz,
                    onResetQuiz = onResetQuiz,
                    modifier = Modifier.weight(1f)
                )
                PracticeMode.FLASHCARDS -> PracticeFlashcardsSection(
                    prefs = prefs,
                    selectedSubject = selectedSubject,
                    flashcardState = flashcardState,
                    decks = decks,
                    activeCards = activeCards,
                    onSelectSubject = onSelectSubject,
                    onGenerateDeck = onGenerateDeck,
                    onOpenDeck = onOpenDeck,
                    onCloseDeck = onCloseDeck,
                    onMarkCard = onMarkCard,
                    onDeleteDeck = onDeleteDeck,
                    modifier = Modifier.weight(1f)
                )
                PracticeMode.GRADER -> PracticeGraderSection(
                    prefs = prefs,
                    selectedSubject = selectedSubject,
                    evaluatorState = evaluatorState,
                    onSelectSubject = onSelectSubject,
                    onEvaluate = onEvaluateAnswer,
                    onReset = onResetEvaluator,
                    modifier = Modifier.weight(1f)
                )
                PracticeMode.PAPER -> PracticeSamplePaperSection(
                    prefs = prefs,
                    selectedSubject = selectedSubject,
                    paperState = samplePaperState,
                    savedPapers = savedPapers,
                    showOfficialPapers = showOfficialPapers,
                    onSetShowOfficialPapers = onSetShowOfficialPapers,
                    onSelectSubject = onSelectSubject,
                    onGeneratePaper = onGeneratePaper,
                    onOpenSavedPaper = onOpenSavedPaper,
                    onDeletePaper = onDeletePaper,
                    onReset = onResetPaper,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
