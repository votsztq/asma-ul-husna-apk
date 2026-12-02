package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.db.MemorizationTrack
import com.example.data.db.RecallState
import com.example.data.db.SessionNameSnapshotEntity
import com.example.ui.theme.LocalAsmaColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Subtle geometric Rub el Hizb watermark rendered behind calm editorial surfaces.
 */
fun Modifier.islamicGeometricWatermark(
    tint: Color,
    alpha: Float = 0.045f
): Modifier = this.drawBehind {
    val cx = size.width * 0.5f
    val cy = size.height * 0.44f
    val outerRadius = size.minDimension * 0.42f
    val stroke = Stroke(width = 1.4.dp.toPx())
    val lineColor = tint.copy(alpha = alpha)

    // Draw two overlapping rotated squares forming an 8-pointed Rub el Hizb star
    for (angleOffset in listOf(0.0, PI / 4.0)) {
        val path = Path()
        for (i in 0..3) {
            val angle = angleOffset + i * (PI / 2.0)
            val x = cx + (outerRadius * cos(angle)).toFloat()
            val y = cy + (outerRadius * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path = path, color = lineColor, style = stroke)
    }

    drawCircle(
        color = lineColor,
        radius = outerRadius * 0.72f,
        center = Offset(cx, cy),
        style = stroke
    )
    drawCircle(
        color = lineColor,
        radius = outerRadius * 1.08f,
        center = Offset(cx, cy),
        style = stroke
    )
}

/**
 * Fixed non-sequential Recall Map Grid permanently mapped to canonical name_id:
 * - `9×11` (99 circles) for 99 Names of Allah & 99 Names of Prophet Muhammad ﷺ
 * - `6×19` (114 circles) for 114 Surahs of the Holy Quran
 * NEVER fills sequentially — each circle illuminates in its fixed canonical position.
 */
@Composable
fun Fixed99RecallMapGrid(
    snapshots: List<SessionNameSnapshotEntity>,
    onCircleClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    selectedNameId: Int? = null,
    trackType: MemorizationTrack = MemorizationTrack.ALLAH_NAMES
) {
    val asmaColors = LocalAsmaColors.current
    val snapshotByNameId = snapshots.associateBy { it.nameId }
    val numRows = trackType.gridRows
    val numCols = trackType.gridColumns

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val spacing = if (maxWidth > 420.dp) 7.dp else 5.dp
        val fontSize = if (maxWidth > 420.dp) 12.sp else 10.sp

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("fixed_99_recall_grid"),
            verticalArrangement = Arrangement.spacedBy(spacing)
        ) {
            for (row in 0 until numRows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing)
                ) {
                    for (col in 0 until numCols) {
                        val nameId = row * numCols + col + 1
                        if (nameId > trackType.totalCount) {
                            Spacer(modifier = Modifier.weight(1f))
                            continue
                        }
                        val snapshot = snapshotByNameId[nameId]
                        val state = snapshot?.recallState ?: RecallState.GREY
                        val isSelected = selectedNameId == nameId

                        val bgColor by animateColorAsState(
                            targetValue = when (state) {
                                RecallState.GREEN -> asmaColors.recallGreen
                                RecallState.AMBER -> asmaColors.recallAmber
                                RecallState.GREY -> asmaColors.recallGrey
                            },
                            animationSpec = tween(durationMillis = 320),
                            label = "circle_bg_$nameId"
                        )
                        val textColor by animateColorAsState(
                            targetValue = when (state) {
                                RecallState.GREEN -> asmaColors.recallGreenText
                                RecallState.AMBER -> asmaColors.recallAmberText
                                RecallState.GREY -> asmaColors.recallGreyText
                            },
                            animationSpec = tween(durationMillis = 320),
                            label = "circle_fg_$nameId"
                        )
                        val borderColor = when {
                            isSelected -> MaterialTheme.colorScheme.secondary
                            state == RecallState.GREEN -> asmaColors.goldAccent.copy(alpha = 0.55f)
                            state == RecallState.AMBER -> asmaColors.recallAmber.copy(alpha = 0.85f)
                            else -> asmaColors.recallGreyBorder
                        }
                        val borderWidth = if (isSelected) 2.2.dp else 1.dp

                        val stateDesc = when (state) {
                            RecallState.GREEN -> "Independently recalled"
                            RecallState.AMBER -> "Hint assisted"
                            RecallState.GREY -> "Not yet recalled"
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(CircleShape)
                                .background(bgColor)
                                .border(borderWidth, borderColor, CircleShape)
                                .clickable { onCircleClick(nameId) }
                                .semantics {
                                    contentDescription = "Name $nameId, $stateDesc"
                                }
                                .testTag("recall_circle_$nameId"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = nameId.toString(),
                                color = textColor,
                                fontSize = fontSize,
                                fontWeight = if (state == RecallState.GREY) FontWeight.Medium else FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecallLegendRow(
    independentCount: Int,
    assistedCount: Int,
    unrecalledCount: Int,
    modifier: Modifier = Modifier
) {
    val asmaColors = LocalAsmaColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LegendChip(
            dotColor = asmaColors.recallGreen,
            label = "${stringResource(R.string.legend_independent)} $independentCount"
        )
        LegendChip(
            dotColor = asmaColors.recallAmber,
            label = "${stringResource(R.string.legend_assisted)} $assistedCount"
        )
        LegendChip(
            dotColor = asmaColors.recallGrey,
            borderColor = asmaColors.recallGreyBorder,
            label = "${stringResource(R.string.legend_unrecalled)} $unrecalledCount"
        )
    }
}

@Composable
private fun LegendChip(
    dotColor: Color,
    label: String,
    borderColor: Color = Color.Transparent
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(dotColor)
                    .border(0.75.dp, borderColor, CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
