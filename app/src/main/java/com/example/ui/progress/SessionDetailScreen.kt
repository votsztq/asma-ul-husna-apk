package com.example.ui.progress

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.db.AssessmentMode
import com.example.data.db.AssessmentSessionEntity
import com.example.data.db.RecallState
import com.example.data.db.SessionNameSnapshotEntity
import com.example.data.model.AsmaName
import com.example.ui.components.Fixed99RecallMapGrid
import com.example.ui.components.RecallLegendRow
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalAsmaColors
import java.text.DateFormat
import java.util.Date

/**
 * Read-only immutable historical 99-circle snapshot map + chronological recall order list.
 */
@Composable
fun SessionDetailScreen(
    session: AssessmentSessionEntity?,
    snapshots: List<SessionNameSnapshotEntity>,
    namesById: Map<Int, AsmaName>,
    onNavigateBack: () -> Unit,
    onOpenNameDetail: (Int) -> Unit
) {
    val asmaColors = LocalAsmaColors.current
    var selectedNameId by remember { mutableStateOf<Int?>(null) }

    val chronologicalRecalls = remember(snapshots) {
        snapshots
            .filter { it.recallState == RecallState.GREEN && it.recallOrder != null }
            .sortedBy { it.recallOrder }
    }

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
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("session_detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.session_summary_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (session != null) {
                            val dateStr = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                                .format(Date(session.startedAt))
                            val modeLabel = if (session.mode == AssessmentMode.SPEAK) "Speak Mode" else "Write Mode"
                            Text(
                                text = "${session.trackType.shortTitle} · ${session.durationMinutes}m Challenge · $dateStr · $modeLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (session != null) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RecallLegendRow(
                            independentCount = session.independentCount,
                            assistedCount = session.assistedCount,
                            unrecalledCount = session.unrecalledCount
                        )
                        if (session.maxStreakMultiplier > 0) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = asmaColors.goldSoftContainer,
                                border = BorderStroke(1.dp, asmaColors.goldAccent),
                                modifier = Modifier.testTag("session_detail_max_streak_badge")
                            ) {
                                Text(
                                    text = "🔥 Highest 30s 5-Name Streak: x${session.maxStreakMultiplier}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Immutable Fixed Grid Snapshot (9x11 or 6x19)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Fixed99RecallMapGrid(
                            snapshots = snapshots,
                            selectedNameId = selectedNameId,
                            trackType = session?.trackType ?: com.example.data.db.MemorizationTrack.ALLAH_NAMES,
                            onCircleClick = { id -> selectedNameId = id }
                        )
                    }
                }
            }

            // Inspected Circle Read-Only Preview Card
            val inspectedId = selectedNameId
            if (inspectedId != null) {
                val inspectedName = namesById[inspectedId]
                val inspectedSnap = snapshots.find { it.nameId == inspectedId }
                if (inspectedName != null && inspectedSnap != null) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenNameDetail(inspectedName.nameId) }
                                .testTag("inspected_snapshot_card"),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, asmaColors.goldAccent.copy(alpha = 0.55f))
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
                                        text = "#${inspectedName.nameId} · ${inspectedName.transliteration}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = inspectedName.meaning,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val statusText = when (inspectedSnap.recallState) {
                                        RecallState.GREEN -> "Independently recalled (#${inspectedSnap.recallOrder ?: "-"} in sequence)"
                                        RecallState.AMBER -> "Hint-assisted (Level ${inspectedSnap.hintLevelUsed}/4)"
                                        RecallState.GREY -> "Not recalled in this session"
                                    }
                                    val statusColor = when (inspectedSnap.recallState) {
                                        RecallState.GREEN -> asmaColors.recallGreen
                                        RecallState.AMBER -> asmaColors.recallAmber
                                        RecallState.GREY -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = statusColor
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = inspectedName.arabic,
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 28.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Chronological Recall Order List (distinct from fixed grid_position!)
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.chronological_recall_order),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Exact order in which you independently recalled Names during this session.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (chronologicalRecalls.isEmpty()) {
                item {
                    Text(
                        text = "No independent recalls were recorded in this session.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            } else {
                items(chronologicalRecalls, key = { it.snapshotId }) { snap ->
                    val name = namesById[snap.nameId] ?: return@items
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenNameDetail(name.nameId) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(asmaColors.recallGreen),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${snap.recallOrder}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = asmaColors.recallGreenText
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = name.transliteration,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Grid Circle #${name.gridPosition} · ${name.meaning}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = name.arabic,
                                fontFamily = AmiriFontFamily,
                                fontSize = 22.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
