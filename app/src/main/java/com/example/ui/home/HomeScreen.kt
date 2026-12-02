package com.example.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.collectIsDraggedAsState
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.db.AssessmentMode
import com.example.data.db.MemorizationTrack
import com.example.data.model.AsmaName
import com.example.data.model.HadithEntry
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.CormorantFontFamily
import com.example.ui.theme.LocalAsmaColors
import com.example.ui.viewmodel.HomeUiState
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    allNames: List<AsmaName>,
    allHadiths: List<HadithEntry>,
    onSelectTrack: (MemorizationTrack) -> Unit,
    onStartAssessment: (MemorizationTrack, AssessmentMode, Int) -> Unit,
    onOpenSequentialGame: () -> Unit = {},
    onOpenScoreboard: () -> Unit = {},
    onOpenRules: () -> Unit = {},
    onOpenExplore: () -> Unit,
    onOpenHadithCollection: (Int) -> Unit,
    onOpenNameDetail: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val asmaColors = LocalAsmaColors.current
    val selectedTrack = uiState.selectedTrack
    var selectedDurationMinutes by rememberSaveable { mutableIntStateOf(5) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp,
                bottom = 104.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Editorial Sanctuary Hero Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 1.dp
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_sanctuary_1795448454063),
                            contentDescription = "Serene courtyard archway illustration",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(206.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(206.dp)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xB80E2D21),
                                            Color(0xD9103829)
                                        )
                                    )
                                )
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(206.dp)
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = selectedTrack.arabicTitle,
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 22.sp,
                                    color = Color(0xFFE7CC8C)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = Color(0xFFFDFBF6)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = selectedTrack.shortTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFDCE9E2)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                val streakLabel = when (uiState.currentDailyStreak) {
                                    0 -> "🔥 0 Days"
                                    1 -> "🔥 1 Day Streak"
                                    else -> "🔥 ${uiState.currentDailyStreak} Day Streak"
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    HeroPillStat(streakLabel)
                                    HeroPillStat("${uiState.masteredCount} mastered")
                                    HeroPillStat("${uiState.totalCompletedSessions} sessions")
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            MasteryRingBadge(
                                learnedCount = uiState.learnedCount,
                                totalCount = uiState.totalTrackCount,
                                goldColor = Color(0xFFD9B873)
                            )
                        }
                    }
                }
            }

            // 3-Track Memorization Round Selector
            item {
                MemorizationTrackSwitcher(
                    selectedTrack = selectedTrack,
                    onSelectTrack = onSelectTrack
                )
            }

            // Crash / Reboot Recovery Banner for Active Session in Current Track
            if (uiState.activeSession != null) {
                item {
                    val active = uiState.activeSession
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onStartAssessment(active.trackType, active.mode, active.durationMinutes) }
                            .testTag("resume_active_session_card"),
                        shape = RoundedCornerShape(20.dp),
                        color = asmaColors.goldSoftContainer,
                        border = BorderStroke(1.dp, asmaColors.goldAccent.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.home_resume_assessment),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${active.independentCount} / ${active.trackType.totalCount} recalled · Saved automatically on device",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Resume assessment",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // App Launch "Burn-In" Text Reveal & Auto-Advancing Interactive Hadith Showcase
            item {
                BurnInMovingHadithCarousel(
                    allHadiths = allHadiths,
                    onOpenHadithReader = onOpenHadithCollection
                )
            }

            // Primary CTA: Ready to take the test? + 5 Mins / 10 Mins Duration Selector
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Ready to take the test?",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        // Compact 2-Option Segmented Duration Selector: 5 Mins (Default) | 10 Mins
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(4.dp)
                                .testTag("home_duration_selector"),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(5 to "5 Mins", 10 to "10 Mins").forEach { (mins, label) ->
                                val isSelected = selectedDurationMinutes == mins
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(11.dp))
                                        .clickable { selectedDurationMinutes = mins }
                                        .testTag("home_duration_option_${mins}m"),
                                    shape = RoundedCornerShape(11.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        Color.Transparent
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 9.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Timer,
                                            contentDescription = null,
                                            tint = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { onStartAssessment(selectedTrack, AssessmentMode.SPEAK, selectedDurationMinutes) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("home_start_assessment_cta"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.home_start_assessment),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Master the Order: Clean Card with Title & Primary CTA Only
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, asmaColors.goldAccent.copy(alpha = 0.55f))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Master the Order",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onOpenSequentialGame,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("home_open_sequential_game_cta"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = "Play Now",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Quick Actions: Learn Current Track & Hadith Collection (Icon + Title Only)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EditorialActionTile(
                        title = "Learn ${selectedTrack.shortTitle}",
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        onClick = onOpenExplore,
                        testTag = "home_explore_card",
                        modifier = Modifier.weight(1f)
                    )
                    EditorialActionTile(
                        title = stringResource(R.string.home_hadith_collection_title),
                        icon = Icons.Outlined.AutoStories,
                        onClick = { onOpenHadithCollection(0) },
                        testTag = "home_hadith_collection_card",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Smoothly Auto-Scrolling / Flowing Names Showcase Widget
            if (allNames.isNotEmpty()) {
                item {
                    Flowing99NamesTicker(
                        selectedTrack = selectedTrack,
                        allNames = allNames,
                        onNameClick = onOpenNameDetail
                    )
                }
            }
        }
    }
}

private data class BannerHadithSlide(
    val indexInReader: Int,
    val quoteText: String,
    val sourceText: String
)

/**
 * Top Hadith Banner with:
 * 1. App-Launch "Burn-In" Text Reveal Animation: characters illuminate progressively from warm
 *    ember-gold (`#F59E0B` -> `#FDE68A`) into crisp white-ivory (`#FAF8F2`) with a subtle glowing sweep.
 * 2. Moving Hadith Carousel: starts on the primary 99 Names Hadith (`Sahih al-Bukhari (2736) & Sahih Muslim (2677)`),
 *    then gently auto-advances every ~6.5 seconds through authentic Hadiths from `hadith_50.json`,
 *    supporting horizontal swipe and tap-to-open at that exact Hadith.
 */
@Composable
private fun BurnInMovingHadithCarousel(
    allHadiths: List<HadithEntry>,
    onOpenHadithReader: (Int) -> Unit
) {
    val primaryQuote = stringResource(R.string.home_hadith_quote)
    val primarySource = stringResource(R.string.home_hadith_source)

    val slides = remember(allHadiths, primaryQuote, primarySource) {
        buildList {
            add(
                BannerHadithSlide(
                    indexInReader = 0,
                    quoteText = primaryQuote,
                    sourceText = primarySource
                )
            )
            // Follow with the rest of the 50 authentic narrations from hadith_50.json
            allHadiths.drop(1).forEachIndexed { idx, entry ->
                add(
                    BannerHadithSlide(
                        indexInReader = idx + 1,
                        quoteText = entry.translation,
                        sourceText = "— ${entry.sourceBook} (${entry.hadithNumber})"
                    )
                )
            }
        }
    }

    var currentIndex by remember { mutableIntStateOf(0) }
    var slideDirection by remember { mutableIntStateOf(1) }
    val burnProgress = remember { Animatable(0f) }

    // Trigger warm ember-gold -> white-ivory burn-in text reveal on initial mount and each slide
    LaunchedEffect(currentIndex) {
        burnProgress.snapTo(0f)
        burnProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = if (currentIndex == 0) 2100 else 1350,
                easing = FastOutSlowInEasing
            )
        )
    }

    // Auto-advance every ~6.5 seconds after initial burn-in reading pause
    LaunchedEffect(currentIndex, slides.size) {
        if (slides.size <= 1) return@LaunchedEffect
        delay(6500L)
        slideDirection = 1
        currentIndex = (currentIndex + 1) % slides.size
    }

    val infiniteTransition = rememberInfiniteTransition(label = "burn_glow_sweep")
    val glowOffset by infiniteTransition.animateFloat(
        initialValue = -180f,
        targetValue = 920f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "glow_sweep_offset"
    )

    val activeSlide = slides[currentIndex.coerceIn(0, slides.lastIndex)]
    var dragAccumulated by remember { mutableFloatStateOf(0f) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable { onOpenHadithReader(activeSlide.indexInReader) }
            .pointerInput(slides.size) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccumulated = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccumulated += dragAmount
                    },
                    onDragEnd = {
                        if (slides.size > 1) {
                            if (dragAccumulated < -48f) {
                                slideDirection = 1
                                currentIndex = (currentIndex + 1) % slides.size
                            } else if (dragAccumulated > 48f) {
                                slideDirection = -1
                                currentIndex = (currentIndex - 1 + slides.size) % slides.size
                            }
                        }
                    }
                )
            }
            .testTag("home_hadith_banner"),
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.2.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xCCF59E0B),
                    Color(0x99FDE68A),
                    Color(0x88FAF8F2)
                ),
                start = Offset(glowOffset, 0f),
                end = Offset(glowOffset + 340f, 140f)
            )
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF0E2D24),
                            Color(0xFF143A31),
                            Color(0xFF19352E)
                        )
                    )
                )
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedContent(
                    targetState = activeSlide,
                    transitionSpec = {
                        if (slideDirection >= 0) {
                            (slideInHorizontally(
                                initialOffsetX = { fullWidth -> fullWidth / 3 },
                                animationSpec = tween(420, easing = FastOutSlowInEasing)
                            ) + fadeIn(tween(380))) togetherWith
                                (slideOutHorizontally(
                                    targetOffsetX = { fullWidth -> -fullWidth / 3 },
                                    animationSpec = tween(360, easing = FastOutSlowInEasing)
                                ) + fadeOut(tween(280)))
                        } else {
                            (slideInHorizontally(
                                initialOffsetX = { fullWidth -> -fullWidth / 3 },
                                animationSpec = tween(420, easing = FastOutSlowInEasing)
                            ) + fadeIn(tween(380))) togetherWith
                                (slideOutHorizontally(
                                    targetOffsetX = { fullWidth -> fullWidth / 3 },
                                    animationSpec = tween(360, easing = FastOutSlowInEasing)
                                ) + fadeOut(tween(280)))
                        }
                    },
                    label = "moving_hadith_carousel"
                ) { slide ->
                    val progress = burnProgress.value
                    val burnedAnnotatedQuote = remember(slide.quoteText, progress) {
                        buildBurnInAnnotatedText(slide.quoteText, progress)
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = burnedAnnotatedQuote,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = CormorantFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontStyle = FontStyle.Italic,
                                fontSize = 19.sp,
                                lineHeight = 26.sp
                            ),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        val sourceColor = lerp(
                            start = Color(0xFFF59E0B),
                            stop = Color(0xFFFDE68A),
                            fraction = progress.coerceIn(0f, 1f)
                        )
                        Text(
                            text = slide.sourceText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Medium,
                                color = sourceColor
                            ),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Interactive Hadith Deck Footer Controls (< | Hadith X / 50 | >)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable {
                                if (slides.size > 1) {
                                    slideDirection = -1
                                    currentIndex = (currentIndex - 1 + slides.size) % slides.size
                                }
                            },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.10f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Previous Hadith",
                                tint = Color(0xFFFDE68A),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Text(
                        text = "Hadith ${currentIndex + 1} of ${slides.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xCCFAF8F2)
                    )

                    Surface(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable {
                                if (slides.size > 1) {
                                    slideDirection = 1
                                    currentIndex = (currentIndex + 1) % slides.size
                                }
                            },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.10f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Next Hadith",
                                tint = Color(0xFFFDE68A),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Progressive character-level "Burn-In" text illumination:
 * Each character transitions smoothly from warm ember-gold (`#F59E0B`) -> glowing gold (`#FDE68A`)
 * -> crisp white-ivory (`#FAF8F2`) as the burn wave sweeps across the Hadith text.
 */
private fun buildBurnInAnnotatedText(
    text: String,
    progress: Float
) = buildAnnotatedString {
    if (text.isEmpty()) return@buildAnnotatedString
    val emberGold = Color(0xFFF59E0B)
    val luminousGold = Color(0xFFFDE68A)
    val crispIvory = Color(0xFFFAF8F2)

    val len = text.length
    val waveWidth = 0.28f
    val head = progress * (1f + waveWidth)

    for (i in 0 until len) {
        val charPos = i.toFloat() / len.coerceAtLeast(1).toFloat()
        val localT = ((head - charPos) / waveWidth).coerceIn(0f, 1f)

        val charColor = when {
            localT <= 0f -> emberGold.copy(alpha = 0.28f)
            localT < 0.45f -> {
                val f = (localT / 0.45f).coerceIn(0f, 1f)
                lerp(emberGold.copy(alpha = 0.45f), emberGold, f)
            }
            localT < 0.80f -> {
                val f = ((localT - 0.45f) / 0.35f).coerceIn(0f, 1f)
                lerp(emberGold, luminousGold, f)
            }
            else -> {
                val f = ((localT - 0.80f) / 0.20f).coerceIn(0f, 1f)
                lerp(luminousGold, crispIvory, f)
            }
        }

        withStyle(SpanStyle(color = charColor)) {
            append(text[i])
        }
    }
}

@Composable
private fun MemorizationTrackSwitcher(
    selectedTrack: MemorizationTrack,
    onSelectTrack: (MemorizationTrack) -> Unit
) {
    val asmaColors = LocalAsmaColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_track_switcher")
    ) {
        Text(
            text = "Memorization & Free-Recall Round",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MemorizationTrack.entries.chunked(2).forEach { rowTracks ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowTracks.forEach { track ->
                        val isSelected = selectedTrack == track
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onSelectTrack(track) }
                                .testTag("home_track_card_${track.name.lowercase()}"),
                            shape = RoundedCornerShape(18.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) {
                                    asmaColors.goldAccent
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            tonalElevation = if (isSelected) 4.dp else 0.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isSelected) {
                                        Color.White.copy(alpha = 0.18f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    }
                                ) {
                                    Text(
                                        text = "${track.totalCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) {
                                            Color(0xFFE7CC8C)
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = track.shortTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    if (rowTracks.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun Flowing99NamesTicker(
    selectedTrack: MemorizationTrack,
    allNames: List<AsmaName>,
    onNameClick: (Int) -> Unit
) {
    val asmaColors = LocalAsmaColors.current
    val listState = rememberLazyListState()
    val isDragged by listState.interactionSource.collectIsDraggedAsState()
    val density = LocalDensity.current
    val speedPxPerSec = with(density) { 28.dp.toPx() }

    LaunchedEffect(isDragged, allNames.size, selectedTrack) {
        if (allNames.isEmpty() || isDragged) return@LaunchedEffect
        delay(220L)
        var lastFrameNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos != 0L) {
                    val deltaSec = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val dx = speedPxPerSec * deltaSec
                    if (dx > 0f) {
                        listState.dispatchRawDelta(dx)
                    }
                }
                lastFrameNanos = frameNanos
            }
        }
    }

    val virtualCount = Int.MAX_VALUE

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_flowing_99_names_widget")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = selectedTrack.itemNounPlural,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            state = listState,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(end = 12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(count = virtualCount) { index ->
                val name = allNames[index % allNames.size]
                Surface(
                    modifier = Modifier
                        .width(196.dp)
                        .clickable { onNameClick(name.nameId) }
                        .testTag("home_ticker_name_${name.nameId}"),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, asmaColors.goldAccent.copy(alpha = 0.42f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "#${name.nameId}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = name.arabic,
                            fontFamily = AmiriFontFamily,
                            fontSize = 30.sp,
                            lineHeight = 44.sp,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = name.transliteration,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = name.meaning,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            minLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroPillStat(label: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color(0x2EFDFBF6),
        border = BorderStroke(0.75.dp, Color(0x55E7CC8C))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFFDFBF6),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun MasteryRingBadge(
    learnedCount: Int,
    totalCount: Int,
    goldColor: Color
) {
    val progress = (learnedCount.toFloat() / totalCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    Box(
        modifier = Modifier.size(96.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = Color(0x33FDFBF6),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )
            drawArc(
                color = goldColor,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                style = stroke
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$learnedCount",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFDFBF6)
            )
            Text(
                text = "/ $totalCount",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFDCE9E2)
            )
        }
    }
}

@Composable
private fun EditorialActionTile(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
