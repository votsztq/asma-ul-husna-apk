package com.example.ui.assessment

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.db.AssessmentMode
import com.example.data.db.MemorizationTrack
import com.example.data.model.AsmaName
import com.example.ui.components.Fixed99RecallMapGrid
import com.example.ui.components.ParticleFlightOverlay
import com.example.ui.components.ProgressiveHintBottomSheet
import com.example.ui.components.RecallLegendRow
import com.example.ui.components.islamicGeometricWatermark
import com.example.ui.theme.LocalAsmaColors
import com.example.ui.viewmodel.AssessmentUiState
import com.example.ui.viewmodel.AssessmentViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AssessmentScreen(
    viewModel: AssessmentViewModel,
    initialTrack: MemorizationTrack,
    initialMode: AssessmentMode,
    initialDurationMinutes: Int = 5,
    onNavigateBackHome: () -> Unit,
    onSessionCompleted: (Long) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.rmsLevel.collectAsStateWithLifecycle()
    val playingNameId by viewModel.playingNameId.collectAsStateWithLifecycle()

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var showEndConfirmation by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            viewModel.startListeningIfEligible(hasMicPermission = true)
        }
    }

    LaunchedEffect(initialTrack, initialMode, initialDurationMinutes) {
        viewModel.startOrResumeAssessment(
            track = initialTrack,
            initialMode = initialMode,
            durationMinutes = initialDurationMinutes
        )
    }

    LaunchedEffect(uiState.sessionId, uiState.mode, hasMicPermission) {
        if (uiState.sessionId != null && uiState.mode == AssessmentMode.SPEAK && hasMicPermission) {
            viewModel.startListeningIfEligible(true)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.hapticTrigger.collect {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.autoCompletedSessionEvent.collect { completedSessionId ->
            showEndConfirmation = false
            onSessionCompleted(completedSessionId)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.pauseListening()
        }
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })

    BackHandler {
        if (pagerState.currentPage == 1) {
            scope.launch { pagerState.animateScrollToPage(0) }
        } else {
            viewModel.pauseListening()
            onNavigateBackHome()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            when (page) {
                0 -> ActiveRecallCanvasPage(
                    uiState = uiState,
                    isListening = isListening,
                    rmsLevel = rmsLevel,
                    hasMicPermission = hasMicPermission,
                    onRequestMicPermission = {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onModeSelected = { mode ->
                        viewModel.setMode(mode)
                        if (mode == AssessmentMode.SPEAK && !hasMicPermission) {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onToggleMic = {
                        if (!hasMicPermission) {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            viewModel.toggleListening(true)
                        }
                    },
                    onWriteInputChanged = viewModel::onWriteInputChanged,
                    onSubmitWriteInput = { viewModel.submitWriteInput(autoTriggered = false) },
                    onOpenRecallMap = { scope.launch { pagerState.animateScrollToPage(1) } },
                    onNavigateHome = {
                        viewModel.pauseListening()
                        onNavigateBackHome()
                    },
                    onRequestEndAssessment = { showEndConfirmation = true }
                )

                1 -> LiveRecallMapPage(
                    uiState = uiState,
                    isListening = isListening,
                    onBackToMic = { scope.launch { pagerState.animateScrollToPage(0) } },
                    onCircleTapped = viewModel::onRecallCircleTapped,
                    onRequestEndAssessment = { showEndConfirmation = true }
                )
            }
        }

        // Glowing emerald-gold particle flight overlay above Page 0
        if (pagerState.currentPage == 0) {
            ParticleFlightOverlay(
                particleEvents = viewModel.particleEvents,
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    // Progressive Contextual Hint Bottom Sheet
    uiState.activeHintSheet?.let { sheetState ->
        ProgressiveHintBottomSheet(
            state = sheetState,
            isPlayingAudio = playingNameId == sheetState.name.nameId,
            onHearHint = viewModel::onHearHintAudio,
            onShowTransliteration = viewModel::onShowTransliterationHint,
            onRevealFullName = viewModel::onRevealFullNameHint,
            onDismiss = viewModel::dismissHintSheet
        )
    }

    AnimatedVisibility(
        visible = showEndConfirmation,
        enter = fadeIn(tween(220)) + scaleIn(
            initialScale = 0.92f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ),
        exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.94f, animationSpec = tween(180))
    ) {
        LiquidGlassEndAssessmentModal(
            independentCount = uiState.independentCount,
            assistedCount = uiState.assistedCount,
            totalTrackCount = uiState.totalTrackCount,
            trackShortTitle = uiState.trackType.shortTitle,
            onContinueRecalling = { showEndConfirmation = false },
            onSaveAndViewSummary = {
                showEndConfirmation = false
                viewModel.endAssessment(onCompleted = onSessionCompleted)
            }
        )
    }
}

@Composable
private fun ActiveRecallCanvasPage(
    uiState: AssessmentUiState,
    isListening: Boolean,
    rmsLevel: Float,
    hasMicPermission: Boolean,
    onRequestMicPermission: () -> Unit,
    onModeSelected: (AssessmentMode) -> Unit,
    onToggleMic: () -> Unit,
    onToggleHighPrecisionOfflineVoice: () -> Unit = {},
    onWriteInputChanged: (String) -> Unit,
    onSubmitWriteInput: () -> Unit,
    onOpenRecallMap: () -> Unit,
    onNavigateHome: () -> Unit,
    onRequestEndAssessment: () -> Unit
) {
    val asmaColors = LocalAsmaColors.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .islamicGeometricWatermark(tint = MaterialTheme.colorScheme.primary)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar: Back + Track Title + Live 5-Minute (05:00) Countdown Timer Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onNavigateHome,
                        modifier = Modifier.testTag("assessment_back_home_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Return to Home",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = uiState.trackType.shortTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                AssessmentCountdownTimerPill(remainingSeconds = uiState.remainingSeconds)
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Mode Toggle (Speak | Write)
            ModeSegmentedPill(
                currentMode = uiState.mode,
                onModeSelected = onModeSelected
            )

            Spacer(modifier = Modifier.weight(1f))

            // Celebratory 100% Auto-Completion Highlight, Streak Multiplier Pop Badge, & Already-Completed Liquid Glass Pill
            if (uiState.isAutoCompletingFullRecall) {
                FullRecallCompletedCelebrationBanner(
                    recalledCount = uiState.independentCount + uiState.assistedCount,
                    totalCount = uiState.totalTrackCount
                )
                Spacer(modifier = Modifier.height(14.dp))
            } else {
                StreakMultiplierPopOverlay(
                    streakMultiplier = uiState.streakMultiplier,
                    popTriggerId = uiState.streakPopTriggerId
                )
                AlreadyCompletedLiquidGlassPill(
                    duplicateName = uiState.alreadyCompletedBannerName
                )
            }

            // Serene, Distraction-Free Centerpiece (No transcript pill, no warning banner)
            AnimatedContent(
                targetState = uiState.mode,
                label = "assessment_mode_content"
            ) { mode ->
                when (mode) {
                    AssessmentMode.SPEAK -> SpeakModeCenterpiece(
                        trackType = uiState.trackType,
                        isListening = isListening,
                        rmsLevel = rmsLevel,
                        hasMicPermission = hasMicPermission,
                        isUncertainPulse = uiState.isUncertainPulse,
                        micErrorCaption = uiState.micErrorCaption,
                        useHighPrecisionOfflineVoice = uiState.useHighPrecisionOfflineVoice,
                        onToggleMic = onToggleMic,
                        onToggleHighPrecisionOfflineVoice = onToggleHighPrecisionOfflineVoice,
                        onRequestMicPermission = onRequestMicPermission
                    )

                    AssessmentMode.WRITE -> WriteModeCenterpiece(
                        trackType = uiState.trackType,
                        inputText = uiState.writeInput,
                        isUncertainPulse = uiState.isUncertainPulse,
                        onInputChanged = onWriteInputChanged,
                        onSubmit = onSubmitWriteInput
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Quiet Progress Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenRecallMap)
                    .testTag("quiet_progress_card"),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "${uiState.independentCount}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = asmaColors.recallGreen,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = " / ${uiState.totalTrackCount}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 3.dp)
                                )
                            }

                            AnimatedVisibility(
                                visible = uiState.streakMultiplier > 0,
                                enter = scaleIn(
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                ) + fadeIn(tween(220)),
                                exit = scaleOut(tween(200)) + fadeOut(tween(200))
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = asmaColors.goldSoftContainer,
                                    border = BorderStroke(1.dp, asmaColors.goldAccent),
                                    modifier = Modifier.testTag("persistent_streak_pill")
                                ) {
                                    Text(
                                        text = "🔥 Streak x${uiState.streakMultiplier}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (uiState.isAutoCompletingFullRecall) {
                                "${uiState.totalTrackCount} / ${uiState.totalTrackCount} Completed!"
                            } else {
                                stringResource(R.string.progress_quietly_recorded)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (uiState.isAutoCompletingFullRecall) {
                                asmaColors.recallGreen
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        if (uiState.assistedCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = asmaColors.recallAmber.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "${uiState.assistedCount} assisted",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = asmaColors.recallAmber,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                        Text(
                            text = stringResource(R.string.see_score_cta),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Bottom Action: Transparent Liquid Glass "End Assessment" Pill Button
            LiquidGlassEndAssessmentButton(
                text = stringResource(R.string.end_assessment),
                enabled = !uiState.isFinishing,
                onClick = onRequestEndAssessment,
                testTag = "end_assessment_button"
            )
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun ModeSegmentedPill(
    currentMode: AssessmentMode,
    onModeSelected: (AssessmentMode) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ModeOptionChip(
                label = stringResource(R.string.mode_speak),
                icon = Icons.Rounded.Mic,
                selected = currentMode == AssessmentMode.SPEAK,
                onClick = { onModeSelected(AssessmentMode.SPEAK) },
                testTag = "mode_toggle_speak"
            )
            ModeOptionChip(
                label = stringResource(R.string.mode_write),
                icon = Icons.Rounded.Edit,
                selected = currentMode == AssessmentMode.WRITE,
                onClick = { onModeSelected(AssessmentMode.WRITE) },
                testTag = "mode_toggle_write"
            )
        }
    }
}

@Composable
private fun ModeOptionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val bg = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 9.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = fg
        )
    }
}

@Composable
private fun SpeakModeCenterpiece(
    trackType: MemorizationTrack,
    isListening: Boolean,
    rmsLevel: Float,
    hasMicPermission: Boolean,
    isUncertainPulse: Boolean,
    micErrorCaption: String?,
    useHighPrecisionOfflineVoice: Boolean,
    onToggleMic: () -> Unit,
    onToggleHighPrecisionOfflineVoice: () -> Unit,
    onRequestMicPermission: () -> Unit
) {
    val asmaColors = LocalAsmaColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "mic_pulse")
    val idlePulse by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val rmsScale by animateFloatAsState(
        targetValue = 1f + rmsLevel * 0.28f,
        animationSpec = tween(110),
        label = "rms_scale"
    )

    val outerScale = if (isListening) maxOf(idlePulse, rmsScale) else 1f
    val ringColor = when {
        isUncertainPulse -> asmaColors.recallAmber
        isListening -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outline
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Pulsing Emerald Microphone Orb
        Box(
            modifier = Modifier.size(210.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isListening || isUncertainPulse) {
                Box(
                    modifier = Modifier
                        .size(180.dp)
                        .scale(outerScale)
                        .clip(CircleShape)
                        .background(ringColor.copy(alpha = if (isUncertainPulse) 0.22f else 0.10f))
                )
                Box(
                    modifier = Modifier
                        .size(148.dp)
                        .scale(1f + (outerScale - 1f) * 0.6f)
                        .clip(CircleShape)
                        .border(
                            width = if (isUncertainPulse) 3.dp else 1.5.dp,
                            color = ringColor.copy(alpha = if (isUncertainPulse) 0.9f else 0.35f),
                            shape = CircleShape
                        )
                )
            }

            Box(
                modifier = Modifier
                    .size(118.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = if (isListening) {
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.86f)
                                )
                            } else {
                                listOf(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                            }
                        )
                    )
                    .border(
                        width = 2.dp,
                        color = if (isUncertainPulse) asmaColors.recallAmber else asmaColors.goldAccent.copy(alpha = 0.65f),
                        shape = CircleShape
                    )
                    .clickable(onClick = onToggleMic)
                    .testTag("mic_pulse_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        !hasMicPermission -> Icons.Rounded.MicOff
                        isListening -> Icons.Rounded.Mic
                        else -> Icons.Rounded.Pause
                    },
                    contentDescription = if (isListening) "Listening microphone, tap to pause" else "Tap to start listening",
                    tint = if (isListening) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = when {
                !hasMicPermission -> stringResource(R.string.mic_permission_needed)
                isListening -> "Listening — Speak any ${trackType.itemNounSingular}"
                else -> stringResource(R.string.paused_status)
            },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        if (micErrorCaption != null) {
            Text(
                text = "Mic error: $micErrorCaption (Tap mic to retry)",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.testTag("mic_error_caption")
            )
        } else {
            AnimatedContent(targetState = isUncertainPulse, label = "helper_text") { uncertain ->
                if (uncertain) {
                    Text(
                        text = stringResource(R.string.uncertain_repeat_prompt),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = asmaColors.recallAmber,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Text(
                        text = stringResource(R.string.recall_helper_text),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        FilterChip(
            selected = useHighPrecisionOfflineVoice,
            onClick = onToggleHighPrecisionOfflineVoice,
            label = {
                Text(
                    text = if (useHighPrecisionOfflineVoice) {
                        "High-Precision Offline Voice: ON"
                    } else {
                        "High-Precision Offline Voice"
                    },
                    style = MaterialTheme.typography.labelMedium
                )
            }
        )

        if (!hasMicPermission) {
            Spacer(modifier = Modifier.height(16.dp))
            FilledTonalButton(
                onClick = onRequestMicPermission,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("request_mic_permission_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(stringResource(R.string.grant_mic_permission))
            }
        }
    }
}

@Composable
private fun WriteModeCenterpiece(
    trackType: MemorizationTrack,
    inputText: String,
    isUncertainPulse: Boolean,
    onInputChanged: (String) -> Unit,
    onSubmit: () -> Unit
) {
    val asmaColors = LocalAsmaColors.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Write any ${trackType.itemNounSingular}",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Arabic (with or without diacritics) or English transliteration",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(22.dp))

        OutlinedTextField(
            value = inputText,
            onValueChange = onInputChanged,
            singleLine = true,
            placeholder = {
                Text(
                    text = stringResource(R.string.write_input_placeholder),
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            trailingIcon = {
                IconButton(
                    onClick = onSubmit,
                    enabled = inputText.isNotBlank(),
                    modifier = Modifier.testTag("write_submit_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Submit Name",
                        tint = if (inputText.isNotBlank()) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = if (isUncertainPulse) asmaColors.recallAmber else MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = if (isUncertainPulse) asmaColors.recallAmber else MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("write_name_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = if (isUncertainPulse) {
                stringResource(R.string.uncertain_repeat_prompt)
            } else {
                "Matched names auto-clear silently in the background"
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (isUncertainPulse) asmaColors.recallAmber else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun LiveRecallMapPage(
    uiState: AssessmentUiState,
    isListening: Boolean,
    onBackToMic: () -> Unit,
    onCircleTapped: (Int) -> Unit,
    onRequestEndAssessment: () -> Unit
) {
    val asmaColors = LocalAsmaColors.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    onClick = onBackToMic,
                    modifier = Modifier.testTag("map_back_to_recall_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.back_to_recall))
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssessmentCountdownTimerPill(remainingSeconds = uiState.remainingSeconds)

                    if (isListening) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = asmaColors.recallGreen.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(asmaColors.recallGreen)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Listening",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = asmaColors.recallGreen,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            RecallLegendRow(
                independentCount = uiState.independentCount,
                assistedCount = uiState.assistedCount,
                unrecalledCount = uiState.unrecalledCount
            )

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Fixed99RecallMapGrid(
                    snapshots = uiState.snapshots,
                    onCircleClick = onCircleTapped,
                    trackType = uiState.trackType,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            LiquidGlassEndAssessmentButton(
                text = stringResource(R.string.end_assessment),
                enabled = !uiState.isFinishing,
                onClick = onRequestEndAssessment,
                testTag = "map_end_assessment_button"
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun AssessmentCountdownTimerPill(
    remainingSeconds: Int,
    modifier: Modifier = Modifier
) {
    val asmaColors = LocalAsmaColors.current
    val minutes = remainingSeconds.coerceAtLeast(0) / 60
    val seconds = remainingSeconds.coerceAtLeast(0) % 60
    val formattedTime = remember(minutes, seconds) {
        "%02d:%02d".format(minutes, seconds)
    }

    val timerAccent by animateColorAsState(
        targetValue = when {
            remainingSeconds < 20 -> MaterialTheme.colorScheme.error
            remainingSeconds < 60 -> asmaColors.recallAmber
            else -> MaterialTheme.colorScheme.primary
        },
        animationSpec = tween(280),
        label = "assessment_timer_accent"
    )

    Surface(
        modifier = modifier.testTag("assessment_countdown_timer_pill"),
        shape = RoundedCornerShape(50),
        color = timerAccent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, timerAccent.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = "5-minute assessment countdown timer",
                tint = timerAccent,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = formattedTime,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = timerAccent,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Celebratory Streak Multiplier Animation (`🔥 x1`, `🔥 x2`, `🔥 x3`, ...):
 * When a 5-name set completes within 30 seconds, animates a bold, luminous gold-and-emerald
 * badge with a spring scale pop (`0.5f -> 1.25f -> 1.0f`) and subtle radiant ring pulse above
 * the microphone / progress centerpiece.
 */
@Composable
private fun StreakMultiplierPopOverlay(
    streakMultiplier: Int,
    popTriggerId: Long
) {
    val asmaColors = LocalAsmaColors.current
    var showPopBadge by remember { mutableStateOf(false) }
    val popScale = remember { Animatable(0.5f) }
    val ringScale = remember { Animatable(0.85f) }
    val ringAlpha = remember { Animatable(0f) }

    LaunchedEffect(popTriggerId) {
        if (popTriggerId != 0L && streakMultiplier > 0) {
            showPopBadge = true
            popScale.snapTo(0.5f)
            ringScale.snapTo(0.85f)
            ringAlpha.snapTo(0.85f)

            launch {
                ringScale.animateTo(
                    targetValue = 1.65f,
                    animationSpec = tween(680, easing = FastOutSlowInEasing)
                )
            }
            launch {
                ringAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(680, easing = FastOutSlowInEasing)
                )
            }

            popScale.animateTo(
                targetValue = 1.25f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
            popScale.animateTo(
                targetValue = 1.0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            delay(1350L)
            showPopBadge = false
        }
    }

    AnimatedVisibility(
        visible = showPopBadge && streakMultiplier > 0,
        enter = fadeIn(tween(140)),
        exit = fadeOut(tween(280)) + scaleOut(targetScale = 0.85f, animationSpec = tween(280))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                // Radiant expanding gold-emerald pulse ring
                Box(
                    modifier = Modifier
                        .size(width = 148.dp, height = 52.dp)
                        .scale(ringScale.value)
                        .border(
                            width = 2.dp,
                            color = asmaColors.goldAccent.copy(alpha = ringAlpha.value),
                            shape = RoundedCornerShape(50)
                        )
                )

                Surface(
                    modifier = Modifier
                        .scale(popScale.value)
                        .testTag("streak_multiplier_pop_badge"),
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary,
                    border = BorderStroke(1.8.dp, asmaColors.goldAccent),
                    shadowElevation = 10.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "🔥 x$streakMultiplier",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = Color(0xFFFDE68A)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "5-NAME STREAK!",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FullRecallCompletedCelebrationBanner(
    recalledCount: Int,
    totalCount: Int
) {
    val asmaColors = LocalAsmaColors.current
    Surface(
        modifier = Modifier.testTag("full_recall_completed_banner"),
        shape = RoundedCornerShape(50),
        color = asmaColors.recallGreen.copy(alpha = 0.16f),
        border = BorderStroke(1.5.dp, asmaColors.recallGreen)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = asmaColors.recallGreen,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "$recalledCount / $totalCount Completed!",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = asmaColors.recallGreen
            )
        }
    }
}

/**
 * Translucent Liquid Glass status pill shown for ~2.2 seconds whenever an already-recalled
 * (`INDEPENDENT` or `ASSISTED`) Name/Surah is spoken or typed again:
 * Format: `✓ #${matchedItem.id} · ${matchedItem.transliteration} — Already completed`
 */
@Composable
private fun AlreadyCompletedLiquidGlassPill(
    duplicateName: AsmaName?
) {
    val asmaColors = LocalAsmaColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val pillShape = RoundedCornerShape(50)

    val borderBrush = remember(primaryColor, asmaColors.goldAccent) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.65f),
                asmaColors.goldAccent.copy(alpha = 0.48f),
                primaryColor.copy(alpha = 0.30f),
                Color.White.copy(alpha = 0.16f)
            ),
            start = Offset(0f, 0f),
            end = Offset(800f, 180f)
        )
    }

    val topGlassSheen = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.28f),
                Color.White.copy(alpha = 0.06f)
            )
        )
    }

    AnimatedVisibility(
        visible = duplicateName != null,
        enter = fadeIn(tween(180)) + slideInVertically(
            initialOffsetY = { it / 2 },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        ),
        exit = fadeOut(tween(220)) + slideOutVertically(
            targetOffsetY = { -it / 3 },
            animationSpec = tween(220)
        )
    ) {
        val item = duplicateName ?: return@AnimatedVisibility
        Box(
            modifier = Modifier
                .padding(bottom = 12.dp)
                .clip(pillShape)
                .background(surfaceColor.copy(alpha = 0.30f))
                .background(topGlassSheen)
                .border(width = 1.dp, brush = borderBrush, shape = pillShape)
                .padding(horizontal = 16.dp, vertical = 9.dp)
                .testTag("already_completed_status_pill"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "✓ #${item.nameId} · ${item.transliteration} — Already completed",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = primaryColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Transparent Liquid Glass `"End Assessment"` Pill Button:
 * - Translucent Frosted Surface: `MaterialTheme.colorScheme.surface.copy(alpha = 0.22f)` overlaid with a
 *   vertical linear gradient sheen from `Color.White.copy(alpha = 0.28f)` at the top edge to
 *   `Color.White.copy(alpha = 0.06f)` at the bottom.
 * - Luminous Specular Hairline Border: `1.dp` `RoundedCornerShape(50)` diagonal `Brush.linearGradient`
 *   (`Color.White.copy(alpha = 0.55f)` -> `MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)` -> `Color.White.copy(alpha = 0.12f)`).
 * - Fluid Press & Shimmer Physics: ambient light reflection gliding along the glass rim + tactile
 *   spring compression (`0.96f` on press) with soft glow response.
 */
@Composable
private fun LiquidGlassEndAssessmentButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.96f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "liquid_glass_press_scale"
    )

    val shimmerTransition = rememberInfiniteTransition(label = "liquid_glass_shimmer")
    val shimmerPhase by shimmerTransition.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_phase"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val pillShape = RoundedCornerShape(50)

    val specularBorderBrush = remember(primaryColor, isPressed) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isPressed) 0.72f else 0.55f),
                primaryColor.copy(alpha = if (isPressed) 0.42f else 0.25f),
                Color.White.copy(alpha = if (isPressed) 0.22f else 0.12f)
            ),
            start = Offset(0f, 0f),
            end = Offset(900f, 220f)
        )
    }

    val verticalGlassSheen = remember(isPressed) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isPressed) 0.36f else 0.28f),
                Color.White.copy(alpha = if (isPressed) 0.12f else 0.06f)
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .scale(pressScale)
            .clip(pillShape)
            .background(surfaceColor.copy(alpha = if (isPressed) 0.32f else 0.22f))
            .background(verticalGlassSheen)
            .drawWithContent {
                drawContent()
                val bandWidth = size.width * 0.34f
                val bandStart = size.width * shimmerPhase - bandWidth * 0.5f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.14f),
                            primaryColor.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        start = Offset(bandStart, 0f),
                        end = Offset(bandStart + bandWidth, size.height)
                    )
                )
            }
            .border(width = 1.dp, brush = specularBorderBrush, shape = pillShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 22.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(primaryColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = primaryColor
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = primaryColor
            )
        }
    }
}

/**
 * `"End Assessment?"` Confirmation Modal in Liquid Glass UI:
 * - Frosted Translucent Card (`alpha = 0.84f` with inner specular top-edge highlight and `1.dp`
 *   luminous glass border, `RoundedCornerShape(28.dp)`).
 * - Balanced Action Buttons:
 *   1. `"Continue Recalling"` (Secondary Liquid Glass Pill: transparent frosted glass `alpha = 0.18f`
 *      with fine `1.dp` specular glass border and theme-primary text).
 *   2. `"Save & View Summary"` (Primary Tinted Liquid Glass Pill: jewel-toned glass fill
 *      `MaterialTheme.colorScheme.primary.copy(alpha = 0.88f)` with glossy top-half specular
 *      highlight gradient and `1.dp` inner rim glow).
 */
@Composable
private fun LiquidGlassEndAssessmentModal(
    independentCount: Int,
    assistedCount: Int,
    totalTrackCount: Int,
    trackShortTitle: String,
    onContinueRecalling: () -> Unit,
    onSaveAndViewSummary: () -> Unit
) {
    val asmaColors = LocalAsmaColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val cardShape = RoundedCornerShape(28.dp)

    val cardGlassBorder = remember(primaryColor, asmaColors.goldAccent) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.65f),
                asmaColors.goldAccent.copy(alpha = 0.45f),
                primaryColor.copy(alpha = 0.30f),
                Color.White.copy(alpha = 0.18f)
            ),
            start = Offset(0f, 0f),
            end = Offset(900f, 900f)
        )
    }

    val cardTopSpecularSheen = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.26f),
                Color.White.copy(alpha = 0.07f),
                Color.Transparent
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.46f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onContinueRecalling
            )
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { }
                )
                .testTag("liquid_glass_end_assessment_modal"),
            shape = cardShape,
            color = surfaceColor.copy(alpha = 0.84f),
            shadowElevation = 20.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cardTopSpecularSheen)
                    .border(width = 1.dp, brush = cardGlassBorder, shape = cardShape)
                    .padding(horizontal = 24.dp, vertical = 24.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Subtle top specular glass reflection bar
                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.75f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "End Assessment?",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "You have independently recalled $independentCount of $totalTrackCount ($trackShortTitle)" +
                            (if (assistedCount > 0) " ($assistedCount hint-assisted)" else "") +
                            ". Completing will lock this $totalTrackCount-circle map into your history and update your mastery progress.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    // Balanced Liquid Glass Action Pills
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Primary Tinted Liquid Glass Pill: "Save & View Summary"
                        val primaryInteraction = remember { MutableInteractionSource() }
                        val primaryPressed by primaryInteraction.collectIsPressedAsState()
                        val primaryScale by animateFloatAsState(
                            targetValue = if (primaryPressed) 0.97f else 1.0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "primary_glass_pill_scale"
                        )
                        val primaryPillShape = RoundedCornerShape(50)
                        val primaryRimBrush = remember(asmaColors.goldAccent) {
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.72f),
                                    asmaColors.goldAccent.copy(alpha = 0.55f),
                                    Color.White.copy(alpha = 0.25f)
                                )
                            )
                        }
                        val primaryTopGlossBrush = remember {
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.30f),
                                    Color.White.copy(alpha = 0.08f),
                                    Color.Transparent
                                )
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .scale(primaryScale)
                                .clip(primaryPillShape)
                                .background(primaryColor.copy(alpha = 0.88f))
                                .background(primaryTopGlossBrush)
                                .border(width = 1.dp, brush = primaryRimBrush, shape = primaryPillShape)
                                .clickable(
                                    interactionSource = primaryInteraction,
                                    indication = null,
                                    onClick = onSaveAndViewSummary
                                )
                                .testTag("confirm_end_assessment_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Save & View Summary",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = onPrimaryColor
                            )
                        }

                        // Secondary Frosted Liquid Glass Pill: "Continue Recalling"
                        val secondaryInteraction = remember { MutableInteractionSource() }
                        val secondaryPressed by secondaryInteraction.collectIsPressedAsState()
                        val secondaryScale by animateFloatAsState(
                            targetValue = if (secondaryPressed) 0.97f else 1.0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "secondary_glass_pill_scale"
                        )
                        val secondaryPillShape = RoundedCornerShape(50)
                        val secondaryBorderBrush = remember(primaryColor) {
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.60f),
                                    primaryColor.copy(alpha = 0.32f),
                                    Color.White.copy(alpha = 0.16f)
                                )
                            )
                        }
                        val secondaryGlassSheen = remember {
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.25f),
                                    Color.White.copy(alpha = 0.05f)
                                )
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .scale(secondaryScale)
                                .clip(secondaryPillShape)
                                .background(surfaceColor.copy(alpha = 0.18f))
                                .background(secondaryGlassSheen)
                                .border(width = 1.dp, brush = secondaryBorderBrush, shape = secondaryPillShape)
                                .clickable(
                                    interactionSource = secondaryInteraction,
                                    indication = null,
                                    onClick = onContinueRecalling
                                )
                                .testTag("continue_recalling_glass_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Continue Recalling",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryColor
                            )
                        }
                    }
                }
            }
        }
    }
}
