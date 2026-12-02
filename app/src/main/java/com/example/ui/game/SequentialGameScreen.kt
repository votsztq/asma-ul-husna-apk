package com.example.ui.game

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.db.AssessmentMode
import com.example.data.db.GameCategory
import com.example.data.db.GameDifficulty
import com.example.data.db.RecallState
import com.example.data.model.AsmaName
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalAsmaColors
import com.example.ui.viewmodel.CompletedRoundSummary
import com.example.ui.viewmodel.LevelSpec
import com.example.ui.viewmodel.OrbitNodeState
import com.example.ui.viewmodel.ScoreboardUiState
import com.example.ui.viewmodel.SequentialGameUiState
import com.example.ui.viewmodel.SequentialGameViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun SequentialGameScreen(
    viewModel: SequentialGameViewModel,
    onNavigateBack: () -> Unit,
    onOpenScoreboard: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenRules: () -> Unit = {}
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scoreboardState by viewModel.scoreboardState.collectAsStateWithLifecycle()
    val userSettings by viewModel.userSettings.collectAsStateWithLifecycle()
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.rmsLevel.collectAsStateWithLifecycle()

    var showRulesPopup by rememberSaveable { mutableStateOf(false) }
    var showDifficultyModal by rememberSaveable { mutableStateOf(false) }

    // First-Time Auto-Popup Dialog when hasSeenGameRules == false
    LaunchedEffect(userSettings.hasSeenGameRules) {
        if (!userSettings.hasSeenGameRules) {
            showRulesPopup = true
        }
    }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            viewModel.startListeningIfEligible(true)
        }
    }

    LaunchedEffect(uiState.activeLevel, uiState.mode, hasMicPermission, uiState.completedSummary) {
        if (uiState.activeLevel != null &&
            uiState.completedSummary == null &&
            uiState.mode == AssessmentMode.SPEAK &&
            hasMicPermission
        ) {
            viewModel.startListeningIfEligible(true)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.hapticTrigger.collect {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.pauseListening()
        }
    }

    BackHandler {
        when {
            showDifficultyModal -> showDifficultyModal = false
            showRulesPopup -> {
                showRulesPopup = false
                viewModel.markGameRulesSeen()
            }
            uiState.activeLevel != null -> viewModel.exitActiveLevel()
            else -> onNavigateBack()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (uiState.activeLevel == null) {
            SequentialGameHubContent(
                uiState = uiState,
                scoreboardState = scoreboardState,
                levelsForDifficulty = remember(uiState.selectedDifficulty, uiState.trackType) {
                    viewModel.buildSequentialLevels(uiState.selectedDifficulty)
                },
                examLevels = remember(uiState.trackType) {
                    viewModel.buildSequentialLevels(GameDifficulty.EXAM)
                },
                onNavigateBack = onNavigateBack,
                onOpenScoreboard = onOpenScoreboard,
                onOpenRulesPopup = { showRulesPopup = true },
                onOpenDifficultyModal = { showDifficultyModal = true },
                onSelectCategory = viewModel::selectCategory,
                onStartLevel = viewModel::startSequentialOrExamLevel,
                onStartPuzzle = { diff -> viewModel.startPuzzleRound(diff, null) },
                onStartSpeedBlitz = viewModel::startSpeedBlitzRound
            )
        } else {
            ActiveSequentialOrbitView(
                uiState = uiState,
                allTrackNames = remember(uiState.trackType) { viewModel.getNamesForCurrentTrack() },
                isListening = isListening,
                rmsLevel = rmsLevel,
                hasMicPermission = hasMicPermission,
                onExitLevel = viewModel::exitActiveLevel,
                onOpenScoreboard = onOpenScoreboard,
                onOpenRulesPopup = { showRulesPopup = true },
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
                onOrbitNodeTapped = viewModel::onOrbitNodeTapped,
                onUseSkip = viewModel::useSkipOption,
                onUsePuzzleHint = viewModel::usePuzzleHint,
                onSelectEasyPuzzleAnchor = { nameId ->
                    viewModel.startPuzzleRound(GameDifficulty.EASY, nameId)
                },
                onWriteInputChanged = viewModel::onWriteInputChanged,
                onSubmitWriteInput = viewModel::submitWriteInput,
                onFinishAndScore = viewModel::finishLevelEarlyAndScore,
                onRetryLevel = viewModel::retryCurrentLevel,
                onNextLevel = viewModel::startNextSequentialLevel,
                onReplayPuzzle = {
                    viewModel.startPuzzleRound(uiState.selectedDifficulty, null)
                }
            )
        }

        // Centered "Select Difficulty Level" Modal Popup (Image 4)
        AnimatedVisibility(
            visible = showDifficultyModal,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(160))
        ) {
            SelectDifficultyModalDialog(
                currentDifficulty = uiState.selectedDifficulty,
                onDismiss = { showDifficultyModal = false },
                onConfirmDifficulty = { chosen ->
                    viewModel.selectDifficulty(chosen)
                    showDifficultyModal = false
                }
            )
        }

        // First-Time & `(i)` Info Triggered "How to Play" Popup Dialog (Image 3)
        AnimatedVisibility(
            visible = showRulesPopup,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(160))
        ) {
            HowToPlayRulesPopupDialog(
                onGotIt = {
                    showRulesPopup = false
                    viewModel.markGameRulesSeen()
                }
            )
        }
    }
}

@Composable
private fun SequentialGameHubContent(
    uiState: SequentialGameUiState,
    scoreboardState: ScoreboardUiState,
    levelsForDifficulty: List<LevelSpec>,
    examLevels: List<LevelSpec>,
    onNavigateBack: () -> Unit,
    onOpenScoreboard: () -> Unit,
    onOpenRulesPopup: () -> Unit,
    onOpenDifficultyModal: () -> Unit,
    onSelectCategory: (GameCategory) -> Unit,
    onStartLevel: (LevelSpec) -> Unit,
    onStartPuzzle: (GameDifficulty) -> Unit,
    onStartSpeedBlitz: () -> Unit = {}
) {
    val context = LocalContext.current
    val asmaColors = LocalAsmaColors.current
    val categories = GameCategory.entries
    val currentCatIdx = categories.indexOf(uiState.selectedCategory).coerceAtLeast(0)
    var dragAccum by remember { mutableFloatStateOf(0f) }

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Bar: Back + Title + Single-Line Scoreboard Chip (softWrap=false, maxLines=1) + Subtle (i) Info Icon
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                        Column {
                            Text(
                                text = "Master the Order",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = uiState.trackType.shortTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = asmaColors.goldAccent,
                                maxLines = 1
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Trophy Score Chip — guaranteed single-line ("0 pts"), never wraps vertically
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onOpenScoreboard)
                                .testTag("open_scoreboard_button"),
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, asmaColors.goldAccent.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.EmojiEvents,
                                    contentDescription = "Scoreboard",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "${scoreboardState.totalCumulativeScore} pts",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // Subtle `(i)` Info Icon Trigger for Rules Popup
                        IconButton(
                            onClick = onOpenRulesPopup,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("open_rules_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "How to Play Rules",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }

            // Sleek `< >` Single-Mode Header Switcher with Crossfade & Subtle Dot Indicators (Image 7)
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(currentCatIdx) {
                            detectHorizontalDragGestures(
                                onDragStart = { dragAccum = 0f },
                                onHorizontalDrag = { _, amount -> dragAccum += amount },
                                onDragEnd = {
                                    if (dragAccum < -48f) {
                                        val next = (currentCatIdx + 1) % categories.size
                                        onSelectCategory(categories[next])
                                    } else if (dragAccum > 48f) {
                                        val prev = (currentCatIdx - 1 + categories.size) % categories.size
                                        onSelectCategory(categories[prev])
                                    }
                                }
                            )
                        },
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            OutlinedIconButton(
                                onClick = {
                                    val prev = (currentCatIdx - 1 + categories.size) % categories.size
                                    onSelectCategory(categories[prev])
                                },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("mode_switcher_prev")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Previous Game Mode"
                                )
                            }

                            AnimatedContent(
                                targetState = uiState.selectedCategory,
                                transitionSpec = {
                                    fadeIn(tween(240)) togetherWith fadeOut(tween(180))
                                },
                                label = "mode_header_crossfade",
                                modifier = Modifier.weight(1f)
                            ) { category ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = category.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                    val modeCaption = when (category) {
                                        GameCategory.SEQUENTIAL_LEVEL -> "${uiState.selectedDifficulty.label} · ${uiState.selectedDifficulty.totalLevels} Levels (${uiState.selectedDifficulty.sequenceLength} Names/Level)"
                                        GameCategory.EXAM_50 -> "3 Timed Exams (05:00) · All 50 Names in Order (500 pts)"
                                        GameCategory.PUZZLE_BONUS -> "Circular Wrap-Around Challenge"
                                        GameCategory.SPEED_BLITZ -> "60-Second Rapid Recall · Free Order (+10 pts/Name)"
                                    }
                                    Text(
                                        text = modeCaption,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                }
                            }

                            OutlinedIconButton(
                                onClick = {
                                    val next = (currentCatIdx + 1) % categories.size
                                    onSelectCategory(categories[next])
                                },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("mode_switcher_next")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Next Game Mode"
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Subtle Dot Indicators
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            categories.forEach { cat ->
                                val active = cat == uiState.selectedCategory
                                Box(
                                    modifier = Modifier
                                        .size(if (active) 8.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) asmaColors.goldAccent
                                            else MaterialTheme.colorScheme.outlineVariant
                                        )
                                )
                            }
                        }
                    }
                }
            }

            // Dedicated 1-Minute Speed Blitz Quick-Launch Card in Game Hub
            if (uiState.selectedCategory != GameCategory.SPEED_BLITZ) {
                item {
                    val trackBlitzBest = scoreboardState.recentBlitzRuns
                        .filter { it.trackType == uiState.trackType }
                        .maxOfOrNull { it.namesCount } ?: 0

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(onClick = onStartSpeedBlitz)
                            .testTag("hub_speed_blitz_quick_card"),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.2.dp, asmaColors.goldAccent.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(asmaColors.goldSoftContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "1-Minute Speed Blitz",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "01:00 Rapid Recall · Best: $trackBlitzBest / ${uiState.trackType.totalCount} Names (${trackBlitzBest * 10} pts)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "Start 01:00",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Crossfade Mode Body Content
            item {
                AnimatedContent(
                    targetState = uiState.selectedCategory,
                    transitionSpec = {
                        fadeIn(tween(240)) togetherWith fadeOut(tween(180))
                    },
                    label = "mode_body_crossfade"
                ) { category ->
                    when (category) {
                        GameCategory.SEQUENTIAL_LEVEL -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // Difficulty Selector Trigger Bar (opens Image 4 Select Difficulty Level Modal)
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(onClick = onOpenDifficultyModal)
                                        .testTag("open_difficulty_modal_button"),
                                    shape = RoundedCornerShape(16.dp),
                                    color = asmaColors.goldSoftContainer.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, asmaColors.goldAccent.copy(alpha = 0.6f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.Tune,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = "Difficulty: ${uiState.selectedDifficulty.label.uppercase()}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "${uiState.selectedDifficulty.totalLevels} Levels (${uiState.selectedDifficulty.sequenceLength} Names/Level)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.primary
                                        ) {
                                            Text(
                                                text = "Change",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }

                                // Clean 2-Column Locked Level Grid (L1, L2, L3, L4... — Image 6)
                                TwoColumnLockedLevelGrid(
                                    levels = levelsForDifficulty,
                                    passedLevelKeys = scoreboardState.passedLevelKeys,
                                    onLevelClick = { level, isUnlocked ->
                                        if (isUnlocked) {
                                            onStartLevel(level)
                                        } else {
                                            Toast.makeText(
                                                context,
                                                "Complete L${level.levelNumber - 1} first to unlock L${level.levelNumber}",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                )
                            }
                        }

                        GameCategory.EXAM_50 -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                TwoColumnLockedLevelGrid(
                                    levels = examLevels,
                                    passedLevelKeys = scoreboardState.passedLevelKeys,
                                    prefixLabel = "EXAM ",
                                    unlockAll = true,
                                    onLevelClick = { examSpec, _ ->
                                        onStartLevel(examSpec)
                                    }
                                )
                            }
                        }

                        GameCategory.PUZZLE_BONUS -> {
                            val puzzleModes = listOf(
                                Triple(
                                    GameDifficulty.EASY,
                                    "EASY",
                                    "Start Anywhere → Next 5 Names"
                                ),
                                Triple(
                                    GameDifficulty.MEDIUM,
                                    "MEDIUM",
                                    "Random Anchor → Next 10 Names"
                                ),
                                Triple(
                                    GameDifficulty.HARD,
                                    "HARD",
                                    "Random Anchor → Next 20 Names"
                                ),
                                Triple(
                                    GameDifficulty.VERY_HARD,
                                    "V. HARD",
                                    "Random Anchor → Next 33 Names"
                                )
                            )
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                puzzleModes.chunked(2).forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        rowItems.forEach { (diff, title, sub) ->
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1.18f)
                                                    .clip(RoundedCornerShape(22.dp))
                                                    .clickable { onStartPuzzle(diff) }
                                                    .testTag("start_puzzle_${diff.name.lowercase()}"),
                                                shape = RoundedCornerShape(22.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.2.dp, asmaColors.goldAccent.copy(alpha = 0.6f))
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(14.dp),
                                                    verticalArrangement = Arrangement.Center,
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text(
                                                        text = title,
                                                        style = MaterialTheme.typography.titleLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    Text(
                                                        text = sub,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        GameCategory.SPEED_BLITZ -> {
                            val trackBlitzRuns = remember(scoreboardState.recentBlitzRuns, uiState.trackType) {
                                scoreboardState.recentBlitzRuns.filter { it.trackType == uiState.trackType }
                            }
                            val bestNamesCount = trackBlitzRuns.maxOfOrNull { it.namesCount } ?: 0
                            val bestScore = trackBlitzRuns.maxOfOrNull { it.score } ?: 0
                            val bestStreak = trackBlitzRuns.maxOfOrNull { it.maxStreak } ?: 0

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("speed_blitz_mode_card"),
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.5.dp, asmaColors.goldAccent.copy(alpha = 0.75f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(asmaColors.goldSoftContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bolt,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Text(
                                        text = "1-Minute Speed Blitz (01:00)",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center
                                    )

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Text(
                                        text = "Speak or type as many ${uiState.trackType.shortTitle} as possible in any order within 60 seconds. Every unique Name awards +10 pts, and every 5 Names recalled within 30 seconds triggers a Streak Multiplier (x1, x2, x3…).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )

                                    Spacer(modifier = Modifier.height(16.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = "$bestNamesCount / ${uiState.trackType.totalCount}",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = asmaColors.recallGreen
                                                )
                                                Text(
                                                    text = "Highest in 1 Min",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = "$bestScore pts",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = if (bestStreak > 0) "Best Score · 🔥 x$bestStreak" else "Best 1-Min Score",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(18.dp))

                                    Button(
                                        onClick = onStartSpeedBlitz,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("start_speed_blitz_button"),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bolt,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (bestNamesCount > 0) "Beat Record ($bestNamesCount Names)" else "Start 1-Minute Speed Blitz",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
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

/**
 * Clean 2-Column Locked Level Grid (`L1`, `L2`, `L3`, `L4`... — Image 6):
 * - `L1` starts unlocked (`Current` with glowing gold border).
 * - `L2, L3, L4...` remain `Locked` (dimmed card with lock icon) until the preceding level is passed.
 * - Passed levels show `Completed ✓` with gold border and remain replayable anytime.
 */
@Composable
private fun TwoColumnLockedLevelGrid(
    levels: List<LevelSpec>,
    passedLevelKeys: Set<String>,
    prefixLabel: String = "L",
    unlockAll: Boolean = false,
    onLevelClick: (LevelSpec, Boolean) -> Unit
) {
    val asmaColors = LocalAsmaColors.current
    val rows = remember(levels) { levels.chunked(2) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { level ->
                    val thisKey = SequentialGameViewModel.levelKey(
                        level.category,
                        level.difficulty,
                        level.levelNumber
                    )
                    val isCompleted = thisKey in passedLevelKeys
                    val prevPassed = if (level.levelNumber <= 1) {
                        true
                    } else {
                        val prevKey = SequentialGameViewModel.levelKey(
                            level.category,
                            level.difficulty,
                            level.levelNumber - 1
                        )
                        prevKey in passedLevelKeys
                    }
                    val isUnlocked = unlockAll || level.levelNumber == 1 || isCompleted || prevPassed
                    val isCurrent = isUnlocked && !isCompleted

                    val borderColor = when {
                        isCompleted -> asmaColors.goldAccent
                        isCurrent -> asmaColors.goldAccent.copy(alpha = 0.85f)
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                    val borderWidth = if (isCompleted || isCurrent) 1.6.dp else 1.dp

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1.22f)
                            .alpha(if (isUnlocked) 1f else 0.58f)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { onLevelClick(level, isUnlocked) }
                            .testTag("level_grid_tile_${level.difficulty.name.lowercase()}_${level.levelNumber}"),
                        shape = RoundedCornerShape(22.dp),
                        color = if (isCurrent) {
                            asmaColors.goldSoftContainer.copy(alpha = 0.32f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(borderWidth, borderColor)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "$prefixLabel${level.levelNumber}",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isUnlocked) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            when {
                                isCompleted -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Completed",
                                            tint = asmaColors.recallGreen,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "Completed ✓",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = asmaColors.recallGreen
                                        )
                                    }
                                }

                                isCurrent -> {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = asmaColors.goldSoftContainer
                                    ) {
                                        Text(
                                            text = "Current",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                else -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = "Locked",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Locked",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * Centered "Select Difficulty Level" Modal Popup matching Image 4:
 * - EASY — 20 Sequential Levels (5 Names/Level)
 * - MEDIUM — 11 Levels (10 Names/Level)
 * - HARD — 6 Levels (20 Names/Level)
 * - V. HARD — 3 Levels (33 Names/Level)
 * - Bottom row: CANCEL (outlined pill) and START ASSESSMENT (solid pill)
 */
@Composable
private fun SelectDifficultyModalDialog(
    currentDifficulty: GameDifficulty,
    onDismiss: () -> Unit,
    onConfirmDifficulty: (GameDifficulty) -> Unit
) {
    val asmaColors = LocalAsmaColors.current
    var pendingDifficulty by remember(currentDifficulty) {
        mutableStateOf(
            if (currentDifficulty == GameDifficulty.EXAM) GameDifficulty.EASY else currentDifficulty
        )
    }

        val options = listOf(
        Triple(GameDifficulty.EASY, "EASY", "20 Sequential Levels (5 Names/Level)"),
        Triple(GameDifficulty.MEDIUM, "MEDIUM", "11 Levels (10 Names/Level)"),
        Triple(GameDifficulty.HARD, "HARD", "6 Levels (20 Names/Level)"),
        Triple(GameDifficulty.VERY_HARD, "V. HARD", "3 Levels (33 Names/Level)")
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(22.dp),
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
                .testTag("select_difficulty_modal"),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, asmaColors.goldAccent.copy(alpha = 0.7f)),
            shadowElevation = 20.dp
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Select Difficulty Level",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    options.forEach { (diff, title, subtitle) ->
                        val selected = pendingDifficulty == diff
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { pendingDifficulty = diff }
                                .testTag("modal_diff_${diff.name.lowercase()}"),
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) {
                                asmaColors.goldSoftContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            },
                            border = BorderStroke(
                                width = if (selected) 1.6.dp else 1.dp,
                                color = if (selected) asmaColors.goldAccent else MaterialTheme.colorScheme.outlineVariant
                            )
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
                                        text = title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("difficulty_modal_cancel"),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "CANCEL",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = { onConfirmDifficulty(pendingDifficulty) },
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("difficulty_modal_start"),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(
                            text = "START ASSESSMENT",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact First-Time & `(i)`-Triggered "How to Play" Popup Dialog (Image 3)
 */
@Composable
private fun HowToPlayRulesPopupDialog(
    onGotIt: () -> Unit
) {
    val asmaColors = LocalAsmaColors.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onGotIt
            )
            .padding(22.dp),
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
                .testTag("how_to_play_popup_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, asmaColors.goldAccent.copy(alpha = 0.7f)),
            shadowElevation = 20.dp
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "How to Play",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Master the Order · Quick Guide",
                    style = MaterialTheme.typography.labelSmall,
                    color = asmaColors.goldAccent
                )

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "• +10 Points in Order: Speak or write each expected Name in strict canonical sequence to light up its orbiting ring node emerald green (+10 pts).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "• Tap Node / Skip / Hint (0 pts): Tap the active unlit circle on the ring (or use Skip/Hint) to illuminate it in Amber, reveal the Name, and advance for 0 points.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "• Unlock Levels: Pass each level (5+ Names in order) to unlock the next level (L1 → L2 → L3...).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "• 50-Name Exam (05:00 Timer): Complete all 50 consecutive Names in exact order before the 5-minute countdown hits 00:00 to pass.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "• 1-Minute Speed Blitz (01:00 Timer): Speak or type as many unique Names as possible in any order within 60 seconds (+10 pts/Name + 30s 5-Name Streak Multiplier).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "• Circular Wrap-Around Rule: Sequences wrap seamlessly from the final item back to #1.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onGotIt,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("rules_popup_got_it_button"),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "Got It",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveSequentialOrbitView(
    uiState: SequentialGameUiState,
    allTrackNames: List<AsmaName>,
    isListening: Boolean,
    rmsLevel: Float,
    hasMicPermission: Boolean,
    onExitLevel: () -> Unit,
    onOpenScoreboard: () -> Unit,
    onOpenRulesPopup: () -> Unit,
    onModeSelected: (AssessmentMode) -> Unit,
    onToggleMic: () -> Unit,
    onOrbitNodeTapped: (Int) -> Unit,
    onUseSkip: () -> Unit,
    onUsePuzzleHint: () -> Unit,
    onSelectEasyPuzzleAnchor: (Int) -> Unit,
    onWriteInputChanged: (String) -> Unit,
    onSubmitWriteInput: () -> Unit,
    onFinishAndScore: () -> Unit,
    onRetryLevel: () -> Unit,
    onNextLevel: () -> Unit,
    onReplayPuzzle: () -> Unit
) {
    val asmaColors = LocalAsmaColors.current
    val level = uiState.activeLevel ?: return

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Row: Back + Level Title + Countdown Timer Pill (Exam) + Live Score Pill + (i) Info Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onExitLevel) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Exit level"
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = level.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = level.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    uiState.examRemainingSeconds?.let { remainingSec ->
                        val minutes = remainingSec / 60
                        val seconds = remainingSec % 60
                        val formattedTime = remember(minutes, seconds) {
                            "%02d:%02d".format(minutes, seconds)
                        }
                        val isBlitz = level.category == GameCategory.SPEED_BLITZ
                        val timerAccent by animateColorAsState(
                            targetValue = when {
                                isBlitz && remainingSec <= 5 -> MaterialTheme.colorScheme.error
                                isBlitz && remainingSec <= 15 -> asmaColors.recallAmber
                                !isBlitz && remainingSec < 20 -> MaterialTheme.colorScheme.error
                                !isBlitz && remainingSec < 60 -> asmaColors.recallAmber
                                else -> MaterialTheme.colorScheme.primary
                            },
                            animationSpec = tween(280),
                            label = "exam_timer_color"
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = timerAccent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, timerAccent.copy(alpha = 0.65f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("exam_countdown_timer_pill"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = "Exam countdown timer",
                                    tint = timerAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = formattedTime,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = timerAccent,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = asmaColors.recallGreen.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, asmaColors.recallGreen.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "${uiState.scorePoints} pts",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = asmaColors.recallGreen,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                                .testTag("live_game_score_badge")
                        )
                    }

                    IconButton(
                        onClick = onOpenRulesPopup,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "How to Play",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Mode Toggle (Speak | Write)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    AssessmentMode.SPEAK to "Speak",
                    AssessmentMode.WRITE to "Write"
                ).forEach { (mode, label) ->
                    val selected = uiState.mode == mode
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onModeSelected(mode) },
                        shape = RoundedCornerShape(50),
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (mode == AssessmentMode.SPEAK) Icons.Rounded.Mic else Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Anchor Banner for Puzzle Rounds
            if (level.anchorName != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = asmaColors.goldSoftContainer,
                    border = BorderStroke(1.dp, asmaColors.goldAccent)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "STARTING ANCHOR NAME (#${level.anchorName.nameId})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${level.anchorName.transliteration} · ${level.anchorName.meaning}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = level.anchorName.arabic,
                            fontFamily = AmiriFontFamily,
                            fontSize = 26.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Easy Puzzle Anchor Selector
            if (uiState.waitingForEasyPuzzleAnchor) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, asmaColors.goldAccent.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Speak or tap ANY starting Name below to anchor your 5-Name sequence:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(allTrackNames, key = { it.nameId }) { candidateName ->
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectEasyPuzzleAnchor(candidateName.nameId) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "#${candidateName.nameId} ${candidateName.arabic}",
                                            fontFamily = AmiriFontFamily,
                                            fontSize = 16.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = candidateName.transliteration,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Revealed Name Banner (0 pts)
            AnimatedVisibility(
                visible = uiState.revealedBannerName != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                val revealed = uiState.revealedBannerName ?: return@AnimatedVisibility
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = asmaColors.recallAmber.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, asmaColors.recallAmber)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Revealed (#${revealed.nameId} · 0 pts)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = asmaColors.recallAmber
                            )
                            Text(
                                text = "${revealed.transliteration} — ${revealed.meaning}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = revealed.arabic,
                            fontFamily = AmiriFontFamily,
                            fontSize = 26.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (uiState.isSpeedBlitzActive) {
                SpeedBlitzActiveStage(
                    uiState = uiState,
                    isListening = isListening,
                    rmsLevel = rmsLevel,
                    hasMicPermission = hasMicPermission,
                    onToggleMic = onToggleMic
                )
            } else {
                // Orbiting Ring UI around Central Pulsing Microphone
                OrbitingTargetRingWithMic(
                    nodes = uiState.nodes,
                    currentStepIndex = uiState.currentStepIndex,
                    isListening = isListening,
                    rmsLevel = rmsLevel,
                    hasMicPermission = hasMicPermission,
                    onToggleMic = onToggleMic,
                    onNodeTapped = onOrbitNodeTapped
                )

                Spacer(modifier = Modifier.height(10.dp))

                val activeNode = uiState.nodes.getOrNull(uiState.currentStepIndex)
                if (activeNode != null) {
                    Text(
                        text = "Step ${uiState.currentStepIndex + 1} of ${uiState.nodes.size} · Expected: Circle #${activeNode.name.nameId}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Tap the active ring circle #${activeNode.name.nameId} to reveal & advance (0 pts)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            val activeNode = uiState.nodes.getOrNull(uiState.currentStepIndex)

            if (uiState.statusFeedback != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = uiState.statusFeedback,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (uiState.isUncertainPulse) asmaColors.recallAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            if (uiState.mode == AssessmentMode.WRITE) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = uiState.writeInput,
                    onValueChange = onWriteInputChanged,
                    singleLine = true,
                    placeholder = {
                        Text(
                            when {
                                uiState.isSpeedBlitzActive -> "Type any ${uiState.trackType.itemNounSingular} in Arabic or English…"
                                uiState.waitingForEasyPuzzleAnchor -> "Type any starting Name or #1–#99…"
                                else -> "Type Name #${activeNode?.name?.nameId ?: ""} in Arabic or English…"
                            }
                        )
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = onSubmitWriteInput,
                            enabled = uiState.writeInput.isNotBlank()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Submit"
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onSubmitWriteInput() }),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sequential_write_input")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (uiState.skipsRemaining > 0 && activeNode != null) {
                    OutlinedButton(
                        onClick = onUseSkip,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sequential_skip_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Skip (${uiState.skipsRemaining} left · 0 pts)")
                    }
                }

                if (uiState.hintsRemaining > 0 && activeNode != null) {
                    OutlinedButton(
                        onClick = onUsePuzzleHint,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("puzzle_hint_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lightbulb,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Hint (${uiState.hintsRemaining} left · 0 pts)")
                    }
                }

                if (!uiState.waitingForEasyPuzzleAnchor) {
                    FilledTonalButton(
                        onClick = onFinishAndScore,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("finish_level_score_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Finish & Score")
                    }
                }
            }
        }

        uiState.completedSummary?.let { summary ->
            CompletedRoundModal(
                summary = summary,
                isPuzzle = level.category == GameCategory.PUZZLE_BONUS,
                isExam = level.category == GameCategory.EXAM_50,
                isSpeedBlitz = level.category == GameCategory.SPEED_BLITZ || summary.isSpeedBlitz,
                onOpenScoreboard = onOpenScoreboard,
                onRetryLevel = onRetryLevel,
                onNextLevel = onNextLevel,
                onReplayPuzzle = onReplayPuzzle,
                onBackToHub = onExitLevel
            )
        }
    }
}

@Composable
private fun SpeedBlitzActiveStage(
    uiState: SequentialGameUiState,
    isListening: Boolean,
    rmsLevel: Float,
    hasMicPermission: Boolean,
    onToggleMic: () -> Unit
) {
    val asmaColors = LocalAsmaColors.current
    var showPopBadge by remember { mutableStateOf(false) }
    val popScale = remember { Animatable(0.5f) }

    LaunchedEffect(uiState.blitzStreakPopTriggerId) {
        if (uiState.blitzStreakPopTriggerId != 0L && uiState.blitzStreakMultiplier > 0) {
            showPopBadge = true
            popScale.snapTo(0.5f)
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
            delay(1300L)
            showPopBadge = false
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "blitz_mic_pulse")
    val idlePulse by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blitz_mic_scale"
    )
    val rmsScale by animateFloatAsState(
        targetValue = 1f + rmsLevel * 0.26f,
        animationSpec = tween(100),
        label = "blitz_rms"
    )
    val micScale = if (isListening) maxOf(idlePulse, rmsScale) else 1f

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedVisibility(
            visible = showPopBadge && uiState.blitzStreakMultiplier > 0,
            enter = fadeIn(tween(140)),
            exit = fadeOut(tween(240)) + scaleOut(targetScale = 0.85f)
        ) {
            Surface(
                modifier = Modifier
                    .padding(bottom = 10.dp)
                    .scale(popScale.value)
                    .testTag("blitz_streak_pop_badge"),
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary,
                border = BorderStroke(1.8.dp, asmaColors.goldAccent),
                shadowElevation = 10.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🔥 x${uiState.blitzStreakMultiplier}",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color(0xFFFDE68A)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "5-NAME BLITZ STREAK!",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }

        // Live Counter + Persistent Streak Pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "${uiState.independentCorrectCount} / ${uiState.trackType.totalCount} Recalled",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = asmaColors.recallGreen
            )

            AnimatedVisibility(
                visible = uiState.blitzStreakMultiplier > 0,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = asmaColors.goldSoftContainer,
                    border = BorderStroke(1.dp, asmaColors.goldAccent)
                ) {
                    Text(
                        text = "🔥 Streak x${uiState.blitzStreakMultiplier}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Pulsing Microphone Centerpiece
        Box(
            modifier = Modifier.size(160.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isListening) {
                Box(
                    modifier = Modifier
                        .size(144.dp)
                        .scale(micScale)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                )
            }
            Box(
                modifier = Modifier
                    .size(106.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = if (isListening) {
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                )
                            } else {
                                listOf(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                            }
                        )
                    )
                    .border(2.dp, asmaColors.goldAccent.copy(alpha = 0.75f), CircleShape)
                    .clickable(onClick = onToggleMic)
                    .testTag("blitz_mic_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        !hasMicPermission -> Icons.Rounded.MicOff
                        isListening -> Icons.Rounded.Mic
                        else -> Icons.Rounded.Pause
                    },
                    contentDescription = "Microphone",
                    tint = if (isListening) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(38.dp)
                )
            }
        }

        if (uiState.blitzCreditedNames.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                items(uiState.blitzCreditedNames, key = { it.nameId }) { credited ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = asmaColors.recallGreen.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, asmaColors.recallGreen.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "#${credited.nameId} ${credited.transliteration}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = asmaColors.recallGreen
                            )
                            Text(
                                text = credited.arabic,
                                fontFamily = AmiriFontFamily,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrbitingTargetRingWithMic(
    nodes: List<OrbitNodeState>,
    currentStepIndex: Int,
    isListening: Boolean,
    rmsLevel: Float,
    hasMicPermission: Boolean,
    onToggleMic: () -> Unit,
    onNodeTapped: (Int) -> Unit
) {
    val asmaColors = LocalAsmaColors.current
    val density = LocalDensity.current

    val infiniteTransition = rememberInfiniteTransition(label = "orbit_mic_pulse")
    val idlePulse by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbit_mic_scale"
    )
    val rmsScale by animateFloatAsState(
        targetValue = 1f + rmsLevel * 0.25f,
        animationSpec = tween(110),
        label = "orbit_rms"
    )
    val micScale = if (isListening) maxOf(idlePulse, rmsScale) else 1f

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(340.dp),
        contentAlignment = Alignment.Center
    ) {
        val containerSize = minOf(maxWidth, 340.dp)
        val totalNodes = nodes.size

        val outerRingNodes = if (totalNodes <= 20) nodes else nodes.take(24)
        val innerRingNodes = if (totalNodes <= 20) emptyList() else nodes.drop(24)

        val outerRadiusPx = with(density) { (containerSize * 0.41f).toPx() }
        val innerRadiusPx = with(density) { (containerSize * 0.28f).toPx() }

        val outerNodeSize = when {
            totalNodes <= 6 -> 46.dp
            totalNodes <= 12 -> 38.dp
            totalNodes <= 20 -> 30.dp
            else -> 26.dp
        }
        val innerNodeSize = 24.dp

        outerRingNodes.forEachIndexed { i, node ->
            val count = outerRingNodes.size.coerceAtLeast(1)
            val angleRad = -PI / 2.0 + (2.0 * PI * i.toDouble() / count.toDouble())
            val offsetX = (outerRadiusPx * cos(angleRad)).roundToInt()
            val offsetY = (outerRadiusPx * sin(angleRad)).roundToInt()

            OrbitCircleNode(
                node = node,
                isActiveTarget = node.stepIndex == currentStepIndex,
                nodeSize = outerNodeSize,
                onClick = { onNodeTapped(node.stepIndex) },
                modifier = Modifier.offset { IntOffset(offsetX, offsetY) }
            )
        }

        innerRingNodes.forEachIndexed { i, node ->
            val count = innerRingNodes.size.coerceAtLeast(1)
            val angleRad = -PI / 2.0 + (2.0 * PI * i.toDouble() / count.toDouble())
            val offsetX = (innerRadiusPx * cos(angleRad)).roundToInt()
            val offsetY = (innerRadiusPx * sin(angleRad)).roundToInt()

            OrbitCircleNode(
                node = node,
                isActiveTarget = node.stepIndex == currentStepIndex,
                nodeSize = innerNodeSize,
                onClick = { onNodeTapped(node.stepIndex) },
                modifier = Modifier.offset { IntOffset(offsetX, offsetY) }
            )
        }

        Box(
            modifier = Modifier.size(126.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isListening) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .scale(micScale)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                )
            }
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = if (isListening) {
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                )
                            } else {
                                listOf(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                            }
                        )
                    )
                    .border(2.dp, asmaColors.goldAccent.copy(alpha = 0.7f), CircleShape)
                    .clickable(onClick = onToggleMic)
                    .testTag("sequential_orbit_mic_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        !hasMicPermission -> Icons.Rounded.MicOff
                        isListening -> Icons.Rounded.Mic
                        else -> Icons.Rounded.Pause
                    },
                    contentDescription = "Microphone",
                    tint = if (isListening) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}

@Composable
private fun OrbitCircleNode(
    node: OrbitNodeState,
    isActiveTarget: Boolean,
    nodeSize: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val asmaColors = LocalAsmaColors.current

    val bgColor by animateColorAsState(
        targetValue = when (node.state) {
            RecallState.GREEN -> asmaColors.recallGreen
            RecallState.AMBER -> asmaColors.recallAmber
            RecallState.GREY -> if (isActiveTarget) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                asmaColors.recallGrey
            }
        },
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "orbit_node_bg_${node.stepIndex}"
    )

    val textColor by animateColorAsState(
        targetValue = when (node.state) {
            RecallState.GREEN -> asmaColors.recallGreenText
            RecallState.AMBER -> asmaColors.recallAmberText
            RecallState.GREY -> if (isActiveTarget) {
                MaterialTheme.colorScheme.primary
            } else {
                asmaColors.recallGreyText
            }
        },
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "orbit_node_fg_${node.stepIndex}"
    )

    val nodeScale by animateFloatAsState(
        targetValue = when {
            node.state == RecallState.GREEN -> 1.08f
            isActiveTarget -> 1.12f
            else -> 1.0f
        },
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "orbit_node_scale_${node.stepIndex}"
    )

    val borderColor = when {
        node.state == RecallState.GREEN -> asmaColors.goldAccent
        node.state == RecallState.AMBER -> asmaColors.recallAmber
        isActiveTarget -> asmaColors.goldAccent
        else -> asmaColors.recallGreyBorder
    }

    Box(
        modifier = modifier
            .size(nodeSize)
            .scale(nodeScale)
            .clip(CircleShape)
            .background(bgColor)
            .border(if (isActiveTarget || node.state == RecallState.GREEN) 2.dp else 1.dp, borderColor, CircleShape)
            .clickable(onClick = onClick)
            .testTag("orbit_node_${node.stepIndex}"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "${node.name.nameId}",
            color = textColor,
            fontSize = if (nodeSize >= 36.dp) 12.sp else 9.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun CompletedRoundModal(
    summary: CompletedRoundSummary,
    isPuzzle: Boolean,
    isExam: Boolean,
    isSpeedBlitz: Boolean = false,
    onOpenScoreboard: () -> Unit,
    onRetryLevel: () -> Unit,
    onNextLevel: () -> Unit,
    onReplayPuzzle: () -> Unit,
    onBackToHub: () -> Unit
) {
    val asmaColors = LocalAsmaColors.current
    val rec = summary.record
    val statusAccent = when {
        isSpeedBlitz && summary.isNewPersonalBest -> asmaColors.goldAccent
        isSpeedBlitz -> asmaColors.recallGreen
        rec.passed -> asmaColors.recallGreen
        summary.isTimeExpired -> MaterialTheme.colorScheme.error
        else -> asmaColors.recallAmber
    }
    val statusBadgeText = when {
        isSpeedBlitz && summary.isNewPersonalBest -> "🏆 NEW 1-MINUTE PERSONAL RECORD!"
        isSpeedBlitz -> "1-MINUTE BLITZ RESULTS"
        rec.passed && isExam -> "EXAM PASSED"
        rec.passed -> "LEVEL PASSED"
        summary.isTimeExpired -> "TIME EXPIRED (INCOMPLETE)"
        isExam -> "EXAM INCOMPLETE"
        else -> "KEEP PRACTICING"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.58f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .testTag("completed_round_modal"),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, statusAccent),
            shadowElevation = 18.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = statusAccent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = statusBadgeText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = statusAccent,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = if (isSpeedBlitz) "1-Minute Speed Blitz" else rec.levelTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                if (summary.isTimeExpired && !isSpeedBlitz) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "The 05:00 countdown reached 00:00 before all 50 Names were completed. Your progress score has been saved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (isSpeedBlitz) {
                    Text(
                        text = "${rec.independentCorrectCount} Names",
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                        color = asmaColors.recallGreen
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Recalled in 1 Minute · ${rec.scorePoints} pts (+10 pts/Name)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = asmaColors.goldSoftContainer,
                            border = BorderStroke(1.dp, asmaColors.goldAccent)
                        ) {
                            Text(
                                text = "🔥 Peak Streak: x${summary.blitzMaxStreak}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                        if (summary.isNewPersonalBest) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = asmaColors.recallGreen.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, asmaColors.recallGreen)
                            ) {
                                Text(
                                    text = "Prev Best: ${summary.previousBestBlitzNamesCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = asmaColors.recallGreen,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "${rec.scorePoints} / ${rec.maxPossiblePoints} pts",
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "${rec.independentCorrectCount} Independent (+10 pts) · ${rec.skippedOrHintedCount} Skipped/Missed (0 pts) · ${rec.accuracyPercent}% Accuracy",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                if (isSpeedBlitz) {
                    Button(
                        onClick = onRetryLevel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("play_again_speed_blitz_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Play 1-Minute Blitz Again")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                } else if (isExam && !rec.passed) {
                    Button(
                        onClick = onRetryLevel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("retry_exam_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Retry Exam")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                } else if (summary.hasNextLevel && rec.passed) {
                    Button(
                        onClick = onNextLevel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(if (isExam) "Next Exam (Exam ${summary.nextLevelNumber})" else "Next Level (L${summary.nextLevelNumber})")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                } else if (isPuzzle) {
                    Button(
                        onClick = onReplayPuzzle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("New Random Puzzle Anchor")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                } else if (!rec.passed) {
                    Button(
                        onClick = onRetryLevel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Retry Level")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onOpenScoreboard,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Scoreboard")
                    }

                    OutlinedButton(
                        onClick = onBackToHub,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("All Levels")
                    }
                }
            }
        }
    }
}
