package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AsmaName
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalAsmaColors
import com.example.ui.viewmodel.ParticleBurstEvent
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch

private data class ActiveFloatingBubble(
    val id: Long,
    val name: AsmaName,
    val progress: Animatable<Float, *> = Animatable(0f),
    val verticalOffsetFactor: Float
)

/**
 * Serene, 100% silent Floating Name Bubble animation rendered over the Speak/Write recall canvas.
 * Whenever a Name is strongly matched, a large, luminous emerald-and-gold glassmorphic bubble
 * displaying the Arabic Name & Transliteration spawns near the center mic, scales smoothly from
 * 0.7f -> 1.15f, glides rightward toward the Recall Map, and dissolves cleanly over ~1.1 seconds.
 */
@Composable
fun ParticleFlightOverlay(
    particleEvents: SharedFlow<ParticleBurstEvent>,
    modifier: Modifier = Modifier
) {
    val asmaColors = LocalAsmaColors.current
    val activeBubbles = remember { mutableStateListOf<ActiveFloatingBubble>() }

    LaunchedEffect(particleEvents) {
        particleEvents.collect { event ->
            val row = ((event.matchedName.nameId - 1) / 9).coerceIn(0, 10)
            val verticalOffsetFactor = ((row / 10f) - 0.5f) * 0.22f
            val bubble = ActiveFloatingBubble(
                id = event.id,
                name = event.matchedName,
                verticalOffsetFactor = verticalOffsetFactor
            )
            activeBubbles.add(bubble)

            launch {
                bubble.progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 1120,
                        easing = CubicBezierEasing(0.18f, 0.85f, 0.30f, 1.0f)
                    )
                )
                activeBubbles.remove(bubble)
            }
        }
    }

    if (activeBubbles.isNotEmpty()) {
        val density = LocalDensity.current
        BoxWithConstraints(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }

            for (bubble in activeBubbles) {
                val t = bubble.progress.value
                // Scale smoothly from 0.7f -> 1.15f across the flight
                val scale = 0.70f + (0.45f * (1f - (1f - t) * (1f - t)))
                // Fade in briskly (0..0.14), hold luminous (0.14..0.68), dissolve smoothly (0.68..1.0)
                val alpha = when {
                    t < 0.14f -> (t / 0.14f).coerceIn(0f, 1f)
                    t < 0.68f -> 1f
                    else -> ((1f - t) / 0.32f).coerceIn(0f, 1f)
                }

                // Glide from near center orb rightward toward the hidden 99-Circle Recall Map
                val startYOffset = -heightPx * 0.08f
                val translateX = widthPx * 0.44f * (t * t * 0.65f + t * 0.35f)
                val arcLiftY = -heightPx * 0.10f * kotlin.math.sin(t * Math.PI).toFloat()
                val translateY = startYOffset + arcLiftY + (heightPx * bubble.verticalOffsetFactor * t)

                Surface(
                    modifier = Modifier
                        .graphicsLayer {
                            translationX = translateX
                            translationY = translateY
                            scaleX = scale
                            scaleY = scale
                            this.alpha = alpha
                        },
                    shape = RoundedCornerShape(50),
                    color = Color.Transparent,
                    shadowElevation = 10.dp,
                    border = BorderStroke(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                asmaColors.goldAccent.copy(alpha = 0.92f),
                                Color(0xFFE9F7F1).copy(alpha = 0.78f),
                                asmaColors.recallGreen.copy(alpha = 0.90f)
                            )
                        )
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xE8104B36),
                                        Color(0xE6186649),
                                        Color(0xE29E7D3B)
                                    )
                                )
                            )
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = bubble.name.arabic,
                            fontFamily = AmiriFontFamily,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFFBF0)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color(0xFFF3D58D)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = bubble.name.transliteration,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFFDFBF6)
                        )
                    }
                }
            }
        }
    }
}
