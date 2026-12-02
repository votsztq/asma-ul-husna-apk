package com.example.ui.game

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.db.GameDifficulty
import com.example.data.db.GameScoreRecordEntity
import com.example.ui.theme.LocalAsmaColors
import com.example.ui.viewmodel.ScoreboardUiState
import java.text.DateFormat
import java.util.Date

@Composable
fun GameScoreboardScreen(
    uiState: ScoreboardUiState,
    onNavigateBack: () -> Unit
) {
    val asmaColors = LocalAsmaColors.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Column {
                        Text(
                            text = "Scoreboard & Records",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "100% offline SQLite score history · +10 pts per independent recall",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Hero Summary Metrics: Total Cumulative Score | Highest Exam Score | Highest Names in 1 Min | Levels Passed
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ScoreMetricTile(
                        label = "Total Score",
                        value = "${uiState.totalCumulativeScore}",
                        unit = "pts",
                        accent = asmaColors.recallGreen,
                        modifier = Modifier.weight(1f)
                    )
                    ScoreMetricTile(
                        label = "Best 1-Min Blitz",
                        value = "${uiState.highestBlitzNamesIn1Min}",
                        unit = "${uiState.bestBlitzScoreIn1Min} pts",
                        accent = asmaColors.goldAccent,
                        modifier = Modifier.weight(1f)
                    )
                    ScoreMetricTile(
                        label = "Best 50-Exam",
                        value = "${uiState.highestExamScore}",
                        unit = "/ 500",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 1-Minute Speed Record Summary Card in Scoreboard
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scoreboard_speed_blitz_card"),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, asmaColors.goldAccent.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "1-Minute Speed Blitz Record",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Highest Names in 1 Min: ${uiState.highestBlitzNamesIn1Min} Names · Best Score: ${uiState.bestBlitzScoreIn1Min} pts",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (uiState.bestBlitzMaxStreak > 0) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = asmaColors.goldSoftContainer,
                                    border = BorderStroke(1.dp, asmaColors.goldAccent)
                                ) {
                                    Text(
                                        text = "🔥 x${uiState.bestBlitzMaxStreak}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Per-Difficulty Best Scores Breakdown
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Best Score by Difficulty Tier",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        GameDifficulty.entries.forEachIndexed { idx, diff ->
                            if (idx > 0) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 6.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                            val best = uiState.bestScoreByDifficulty[diff] ?: 0
                            val maxPts = diff.sequenceLength * 10
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${diff.label} (${diff.sequenceLength} Names in order)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$best / $maxPts pts",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Chronological Match & Score History",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (uiState.history.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EmojiEvents,
                                contentDescription = null,
                                tint = asmaColors.goldAccent,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No sequential scores recorded yet",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Complete any Sequential Level, 50-Name Exam, or Puzzle Bonus Round to log your score and accuracy here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(uiState.history, key = { it.recordId }) { record ->
                    ScoreHistoryRow(record = record)
                }
            }
        }
    }
}

@Composable
private fun ScoreMetricTile(
    label: String,
    value: String,
    unit: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ScoreHistoryRow(record: GameScoreRecordEntity) {
    val asmaColors = LocalAsmaColors.current
    val dateStr = remember(record.completedAt) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(record.completedAt))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("score_history_row_${record.recordId}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.levelTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${record.independentCorrectCount}×10 pts · ${record.skippedOrHintedCount} skipped/hinted (0 pts) · ${record.accuracyPercent}% accuracy",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${record.trackType.shortTitle} · $dateStr",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${record.scorePoints} pts",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (record.passed) asmaColors.recallGreen else asmaColors.recallAmber
                )
                Text(
                    text = if (record.passed) "PASSED" else "PRACTICE",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (record.passed) asmaColors.recallGreen else asmaColors.recallAmber
                )
            }
        }
    }
}

/**
 * Dedicated Rules & "How to Play" Page explaining:
 * 1. Scoring System (+10 pts independent, 0 pts for Skip/Hint/Tap-to-reveal)
 * 2. Sequential Order vs Free Recall & Orbiting Green Ring
 * 3. Difficulty Tiers & 50-Name Exam Structure
 * 4. The Circular 99 -> 1 Wrap-Around Rule
 */
@Composable
fun GameRulesScreen(onNavigateBack: () -> Unit) {
    val asmaColors = LocalAsmaColors.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Column {
                        Text(
                            text = "Rules & How to Play",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Master the Order · Levels, 50-Name Exam & Circular Puzzle",
                            style = MaterialTheme.typography.labelSmall,
                            color = asmaColors.goldAccent
                        )
                    }
                }
            }

            item {
                RuleSectionCard(
                    number = "1",
                    title = "Scoring System (+10 Points Formula)",
                    bullets = listOf(
                        "Every Name you independently speak or write in the exact expected order awards +10 points (Total Score = Independent Correct × 10).",
                        "Using a Skip button, a Puzzle Hint button, or tapping an unlit circle node on the orbiting ring to reveal the Name awards 0 points for that Name so you can learn it and keep moving forward."
                    )
                )
            }

            item {
                RuleSectionCard(
                    number = "2",
                    title = "Sequential Order vs. Free-Recall & Orbiting Ring",
                    bullets = listOf(
                        "In Free-Recall Assessment, you can recite Names in any order and your 99-circle map illuminates non-sequentially.",
                        "In Master the Order (Sequential Mode), an orbiting ring of target circles surrounds the central microphone.",
                        "Each circle expects the exact next Name in sequence. When recalled, that circle illuminates glowing emerald green with a calming 750ms ease-in-out light-up animation before advancing to the next circle.",
                        "Stuck on a Name? Tap the active unlit circle on the ring to illuminate it in Amber (0 pts), view its Arabic calligraphy & transliteration, hear its pronunciation, and advance to the next Name."
                    )
                )
            }

            item {
                RuleSectionCard(
                    number = "3",
                    title = "Difficulty Tiers, 50-Name Exam & Puzzle Bonus",
                    bullets = listOf(
                        "Easy (20 Levels): 5 consecutive Names per level (#1–#5 through #96–#99 + #1). Requires 5 in order to pass, with 1 Skip allowance (0 pts).",
                        "Medium (11 Levels): 10 consecutive Names per level. Minimum 5 Names in order to pass, with 1 Skip allowance.",
                        "Hard (6 Levels): 20 consecutive Names per level. Minimum 5+ Names in order to pass, with 1 Skip allowance.",
                        "Very Hard (V.Hard — 3 Levels): 33 consecutive Names per level (1–33, 34–66, 67–99). Minimum 5+ Names in order to pass, with 1 Skip allowance.",
                        "50-Name Exam (3 Exam Levels): Tests 50 consecutive Names in strict order (50 × 10 = 500 max points) with full accuracy grading.",
                        "Puzzle Bonus Round (4 Difficulties): Easy lets you pick or speak ANY starting Name and recall the next 5 in order; Medium (next 10), Hard (next 20), and V.Hard (next 33) give a random starting anchor Name with 2 Hint buttons (0 pts per hint)."
                    )
                )
            }

            item {
                RuleSectionCard(
                    number = "4",
                    title = "The Circular 99 → 1 Wrap-Around Rule",
                    bullets = listOf(
                        "The 99 Names form an unbroken circle: #99 As-Sabur wraps seamlessly back to #1 Ar-Rahman.",
                        "Whenever any Level, Exam, or Puzzle sequence reaches #99 As-Sabur and still has remaining steps, continue immediately with #1 Ar-Rahman, #2 Ar-Raheem, #3 Al-Malik, and so on—#99 is never a dead end."
                    )
                )
            }
        }
    }
}

@Composable
private fun RuleSectionCard(
    number: String,
    title: String,
    bullets: List<String>
) {
    val asmaColors = LocalAsmaColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = asmaColors.goldSoftContainer
                ) {
                    Text(
                        text = "RULE $number",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            bullets.forEachIndexed { idx, line ->
                if (idx > 0) Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "• $line",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
