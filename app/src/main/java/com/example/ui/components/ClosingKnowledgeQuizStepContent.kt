package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ClosingQuizEvaluation
import com.example.data.model.ClosingQuizQuestion
import com.example.data.model.QuizTopic

@Composable
fun ClosingKnowledgeQuizStepContent(
    questions: List<ClosingQuizQuestion>,
    selectedAnswers: Map<String, Int>,
    evaluation: ClosingQuizEvaluation,
    onSelectAnswer: (questionId: String, optionIndex: Int) -> Unit,
    onResetQuiz: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progressRatio by animateFloatAsState(
        targetValue = if (evaluation.totalQuestions > 0) {
            evaluation.answeredCount.toFloat() / evaluation.totalQuestions.toFloat()
        } else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "quiz_progress_ratio"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("wizard_knowledge_quiz_step"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header Score & Readiness Card
        val bannerBg = when {
            evaluation.passed -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
            evaluation.answeredCount == evaluation.totalQuestions && evaluation.totalQuestions > 0 -> Color(0xFFFEF3C7)
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        }
        val bannerBorder = when {
            evaluation.passed -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            evaluation.answeredCount == evaluation.totalQuestions && evaluation.totalQuestions > 0 -> Color(0xFFF59E0B).copy(alpha = 0.55f)
            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        }
        val bannerInk = when {
            evaluation.passed -> MaterialTheme.colorScheme.onPrimaryContainer
            evaluation.answeredCount == evaluation.totalQuestions && evaluation.totalQuestions > 0 -> Color(0xFF78350F)
            else -> MaterialTheme.colorScheme.onSurface
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = bannerBg,
            border = BorderStroke(1.dp, bannerBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("wizard_quiz_score_banner")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (evaluation.passed) Icons.Rounded.CheckCircle else Icons.Rounded.School,
                            contentDescription = null,
                            tint = if (evaluation.passed) MaterialTheme.colorScheme.primary else bannerInk
                        )
                        Column {
                            Text(
                                text = "Pre-Signing Knowledge Check",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = bannerInk
                            )
                            Text(
                                text = if (evaluation.passed) {
                                    "Passed ${evaluation.correctCount}/${evaluation.totalQuestions} (${evaluation.scorePercent}%) — Ready to export binder."
                                } else {
                                    "Score at least ${evaluation.passThreshold}/${evaluation.totalQuestions} to confirm local warranty & escrow readiness."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = bannerInk.copy(alpha = 0.9f)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = "${evaluation.correctCount}/${evaluation.totalQuestions}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { progressRatio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surface
                )

                if (selectedAnswers.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onResetQuiz,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("wizard_quiz_reset_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Retake Quiz")
                    }
                }
            }
        }

        // Question Cards
        questions.forEachIndexed { qIdx, q ->
            val selectedOption = selectedAnswers[q.id]
            val isAnswered = selectedOption != null
            val isCorrect = selectedOption == q.correctIndex

            val topicColor = when (q.topic) {
                QuizTopic.WARRANTY_LAWS -> Color(0xFFFEF3C7) to Color(0xFF92400E)
                QuizTopic.ESCROW_TERMS -> Color(0xFFE0F2FE) to Color(0xFF075985)
                QuizTopic.TITLE_COMPLIANCE -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    when {
                        !isAnswered -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                        isCorrect -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                        else -> Color(0xFFEF4444).copy(alpha = 0.55f)
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wizard_quiz_question_${q.id}")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(shape = RoundedCornerShape(6.dp), color = topicColor.first) {
                                Text(
                                    text = q.topic.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = topicColor.second,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "Q${qIdx + 1} · ${q.audience.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isAnswered) {
                            Icon(
                                imageVector = if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                                contentDescription = if (isCorrect) "Correct answer" else "Incorrect answer",
                                tint = if (isCorrect) MaterialTheme.colorScheme.primary else Color(0xFFDC2626),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Text(
                        text = q.prompt,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    q.options.forEachIndexed { optIdx, optText ->
                        val isPicked = selectedOption == optIdx
                        val isRightOpt = optIdx == q.correctIndex

                        val optBg = when {
                            !isAnswered -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            isRightOpt -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            isPicked && !isRightOpt -> Color(0xFFFEE2E2)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                        }
                        val optBorder = when {
                            !isAnswered -> MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            isRightOpt -> MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                            isPicked && !isRightOpt -> Color(0xFFEF4444).copy(alpha = 0.6f)
                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                        }
                        val optInk = when {
                            isAnswered && isRightOpt -> MaterialTheme.colorScheme.onPrimaryContainer
                            isPicked && !isRightOpt -> Color(0xFF991B1B)
                            else -> MaterialTheme.colorScheme.onSurface
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = optBg,
                            border = BorderStroke(1.dp, optBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { onSelectAnswer(q.id, optIdx) }
                                .testTag("wizard_quiz_opt_${q.id}_$optIdx")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${('A' + optIdx)}.",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = optInk
                                )
                                Text(
                                    text = optText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = optInk,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = isAnswered,
                        enter = expandVertically(spring(dampingRatio = Spring.DampingRatioLowBouncy)) + fadeIn()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isCorrect) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            } else {
                                Color(0xFFFEF3C7).copy(alpha = 0.7f)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Quiz,
                                        contentDescription = null,
                                        tint = if (isCorrect) MaterialTheme.colorScheme.primary else Color(0xFF92400E),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isCorrect) "Correct · ${q.authorityRef}" else "Takeaway · ${q.authorityRef}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isCorrect) MaterialTheme.colorScheme.primary else Color(0xFF92400E)
                                    )
                                }
                                Text(
                                    text = q.explanation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
