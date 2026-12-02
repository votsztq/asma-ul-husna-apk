package com.example.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.AppContainer
import com.example.R
import com.example.data.db.AssessmentMode
import com.example.data.db.MemorizationTrack
import com.example.data.preferences.ThemePreference
import com.example.notifications.DailyReminderScheduler
import com.example.ui.assessment.AssessmentScreen
import com.example.ui.explore.ExploreScreen
import com.example.ui.explore.NameDetailScreen
import com.example.ui.game.GameRulesScreen
import com.example.ui.game.GameScoreboardScreen
import com.example.ui.game.SequentialGameScreen
import com.example.ui.hadith.HadithReaderScreen
import com.example.ui.home.HomeScreen
import com.example.ui.progress.MasteryCategoryScreen
import com.example.ui.progress.ProgressScreen
import com.example.ui.progress.SessionDetailScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.components.islamicGeometricWatermark
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.AsmaUlHusnaTheme
import com.example.ui.theme.CormorantFontFamily
import com.example.ui.viewmodel.AssessmentViewModel
import com.example.ui.viewmodel.ExploreFilter
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.MasteryCategory
import com.example.ui.viewmodel.SequentialGameViewModel
import kotlinx.coroutines.delay

object NavRoutes {
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val PROGRESS = "progress"
    const val SETTINGS = "settings"
    const val HADITH_COLLECTION = "hadith_collection/{initialIndex}"
    const val SEQUENTIAL_GAME = "sequential_game"
    const val GAME_SCOREBOARD = "game_scoreboard"
    const val GAME_RULES = "game_rules"
    const val ASSESSMENT = "assessment/{track}/{mode}/{durationMinutes}"
    const val NAME_DETAIL = "name_detail/{track}/{nameId}"
    const val SESSION_DETAIL = "session_detail/{sessionId}"
    const val MASTERY_CATEGORY = "mastery_category/{category}"

    fun hadithCollection(initialIndex: Int = 0) = "hadith_collection/$initialIndex"
    fun assessment(track: MemorizationTrack, mode: AssessmentMode, durationMinutes: Int = 5) =
        "assessment/${track.name}/${mode.name}/$durationMinutes"
    fun nameDetail(track: MemorizationTrack, nameId: Int) =
        "name_detail/${track.name}/$nameId"
    fun sessionDetail(sessionId: Long) = "session_detail/$sessionId"
    fun masteryCategory(category: MasteryCategory) = "mastery_category/${category.name}"
}

private data class HubDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val HubDestinations = listOf(
    HubDestination(NavRoutes.HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    HubDestination(
        NavRoutes.EXPLORE,
        R.string.nav_explore,
        Icons.AutoMirrored.Filled.MenuBook,
        Icons.AutoMirrored.Outlined.MenuBook,
        "nav_explore"
    ),
    HubDestination(NavRoutes.PROGRESS, R.string.nav_progress, Icons.Filled.Insights, Icons.Outlined.Insights, "nav_progress"),
    HubDestination(NavRoutes.SETTINGS, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
)

private const val FIRST_LAUNCH_PREFS = "asma_app_onboarding_prefs"
private const val KEY_NOTIF_PERMISSION_PROMPTED = "notif_permission_prompted"

@Composable
fun AsmaUlHusnaApp(
    container: AppContainer,
    deepLinkAllahNameId: Int? = null,
    onConsumeDeepLinkAllahNameId: () -> Unit = {}
) {
    val context = LocalContext.current
    val mainViewModel: MainViewModel = viewModel(
        factory = MainViewModel.Factory(
            repository = container.repository,
            settingsRepository = container.settingsRepository,
            backupManager = container.backupManager,
            audioFeedbackManager = container.audioFeedbackManager
        )
    )
    val assessmentViewModel: AssessmentViewModel = viewModel(
        factory = AssessmentViewModel.Factory(
            repository = container.repository,
            matcherEnginesByTrack = container.matcherEnginesByTrack,
            speechManager = container.arabicSpeechManager,
            audioFeedbackManager = container.audioFeedbackManager,
            settingsRepository = container.settingsRepository
        )
    )
    val sequentialGameViewModel: SequentialGameViewModel = viewModel(
        factory = SequentialGameViewModel.Factory(
            repository = container.repository,
            matcherEnginesByTrack = container.matcherEnginesByTrack,
            speechManager = container.arabicSpeechManager,
            audioFeedbackManager = container.audioFeedbackManager,
            settingsRepository = container.settingsRepository
        )
    )

    val settings by mainViewModel.userSettings.collectAsStateWithLifecycle()
    val useDarkTheme = when (settings.themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.DARK -> true
        ThemePreference.LIGHT,
        ThemePreference.ROSE_PINK,
        ThemePreference.ROYAL_GOLDEN -> false
    }

    // Show full-screen Hadith burn-text opening intro once on cold start
    var showOpeningHadithIntro by rememberSaveable {
        mutableStateOf(deepLinkAllahNameId == null)
    }

    // Gracefully request POST_NOTIFICATIONS once on first launch on Android 13+
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            DailyReminderScheduler.setEnabledFlag(context.applicationContext, true)
            DailyReminderScheduler.scheduleNext24HourReminder(context.applicationContext)
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val prefs = context.getSharedPreferences(FIRST_LAUNCH_PREFS, Context.MODE_PRIVATE)
            val alreadyPrompted = prefs.getBoolean(KEY_NOTIF_PERMISSION_PROMPTED, false)
            val alreadyGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!alreadyPrompted && !alreadyGranted) {
                prefs.edit().putBoolean(KEY_NOTIF_PERMISSION_PROMPTED, true).apply()
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    AsmaUlHusnaTheme(
        themePreference = settings.themePreference,
        darkTheme = useDarkTheme
    ) {
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = navBackStackEntry?.destination
        val currentRoute = currentDestination?.route

        LaunchedEffect(deepLinkAllahNameId) {
            if (deepLinkAllahNameId != null) {
                showOpeningHadithIntro = false
                mainViewModel.selectTrack(MemorizationTrack.ALLAH_NAMES)
                navController.navigate(NavRoutes.nameDetail(MemorizationTrack.ALLAH_NAMES, deepLinkAllahNameId)) {
                    launchSingleTop = true
                }
                onConsumeDeepLinkAllahNameId()
            }
        }

        val showHubChrome = currentRoute in HubDestinations.map { it.route }
        // Keep the bottom navigation bar open and persistent across tab switches.
        // It only hides or expands when the user explicitly taps the chevron button (^ / v).
        var isBottomNavExpanded by rememberSaveable { mutableStateOf(true) }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 680.dp

            Box(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = if (showHubChrome) WindowInsets.safeDrawing else WindowInsets(0, 0, 0, 0)
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (showHubChrome && useNavRail) {
                            NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                                HubDestinations.forEach { dest ->
                                    val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(dest.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(dest.labelRes)) },
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = NavRoutes.HOME,
                            modifier = Modifier.weight(1f),
                            enterTransition = {
                                slideInHorizontally(
                                    initialOffsetX = { fullWidth -> fullWidth / 7 },
                                    animationSpec = tween(240)
                                ) + fadeIn(animationSpec = tween(220))
                            },
                            exitTransition = {
                                slideOutHorizontally(
                                    targetOffsetX = { fullWidth -> -fullWidth / 9 },
                                    animationSpec = tween(200)
                                ) + fadeOut(animationSpec = tween(170))
                            },
                            popEnterTransition = {
                                slideInHorizontally(
                                    initialOffsetX = { fullWidth -> -fullWidth / 7 },
                                    animationSpec = tween(240)
                                ) + fadeIn(animationSpec = tween(220))
                            },
                            popExitTransition = {
                                slideOutHorizontally(
                                    targetOffsetX = { fullWidth -> fullWidth / 7 },
                                    animationSpec = tween(200)
                                ) + fadeOut(animationSpec = tween(170))
                            }
                        ) {
                            composable(NavRoutes.HOME) {
                                val homeState by mainViewModel.homeUiState.collectAsStateWithLifecycle()
                                val currentNames by mainViewModel.currentTrackNames.collectAsStateWithLifecycle()
                                HomeScreen(
                                    uiState = homeState,
                                    allNames = currentNames,
                                    allHadiths = mainViewModel.allHadiths,
                                    onSelectTrack = { track ->
                                        mainViewModel.selectTrack(track)
                                        sequentialGameViewModel.setTrack(track)
                                    },
                                    onStartAssessment = { track, mode, durationMinutes ->
                                        navController.navigate(NavRoutes.assessment(track, mode, durationMinutes))
                                    },
                                    onOpenSequentialGame = {
                                        sequentialGameViewModel.setTrack(homeState.selectedTrack)
                                        navController.navigate(NavRoutes.SEQUENTIAL_GAME)
                                    },
                                    onOpenScoreboard = {
                                        navController.navigate(NavRoutes.GAME_SCOREBOARD)
                                    },
                                    onOpenRules = {
                                        navController.navigate(NavRoutes.GAME_RULES)
                                    },
                                    onOpenExplore = {
                                        mainViewModel.updateExploreFilter(ExploreFilter.ALL)
                                        navController.navigate(NavRoutes.EXPLORE) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    onOpenHadithCollection = { initialIndex ->
                                        navController.navigate(NavRoutes.hadithCollection(initialIndex))
                                    },
                                    onOpenNameDetail = { nameId ->
                                        navController.navigate(NavRoutes.nameDetail(homeState.selectedTrack, nameId))
                                    }
                                )
                            }

                            composable(
                                route = NavRoutes.HADITH_COLLECTION,
                                arguments = listOf(navArgument("initialIndex") { type = NavType.IntType })
                            ) { entry ->
                                val initialIndex = entry.arguments?.getInt("initialIndex") ?: 0
                                HadithReaderScreen(
                                    hadiths = mainViewModel.allHadiths,
                                    initialPage = initialIndex,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }

                            composable(NavRoutes.SEQUENTIAL_GAME) {
                                SequentialGameScreen(
                                    viewModel = sequentialGameViewModel,
                                    onNavigateBack = { navController.popBackStack() },
                                    onOpenScoreboard = {
                                        navController.navigate(NavRoutes.GAME_SCOREBOARD)
                                    },
                                    onOpenRules = {
                                        navController.navigate(NavRoutes.GAME_RULES)
                                    }
                                )
                            }

                            composable(NavRoutes.GAME_SCOREBOARD) {
                                val scoreboardState by sequentialGameViewModel.scoreboardState.collectAsStateWithLifecycle()
                                GameScoreboardScreen(
                                    uiState = scoreboardState,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }

                            composable(NavRoutes.GAME_RULES) {
                                GameRulesScreen(
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }

                            composable(NavRoutes.EXPLORE) {
                                val selectedTrack by mainViewModel.selectedTrack.collectAsStateWithLifecycle()
                                val filtered by mainViewModel.filteredNames.collectAsStateWithLifecycle()
                                val query by mainViewModel.searchQuery.collectAsStateWithLifecycle()
                                val filter by mainViewModel.exploreFilter.collectAsStateWithLifecycle()
                                val progressMap by mainViewModel.allProgress.collectAsStateWithLifecycle()
                                val playingId by mainViewModel.playingNameId.collectAsStateWithLifecycle()

                                ExploreScreen(
                                    selectedTrack = selectedTrack,
                                    names = filtered,
                                    searchQuery = query,
                                    selectedFilter = filter,
                                    viewMode = settings.exploreViewMode,
                                    progressMap = progressMap,
                                    playingNameId = playingId,
                                    onSelectTrack = mainViewModel::selectTrack,
                                    onSearchQueryChange = mainViewModel::updateSearchQuery,
                                    onFilterSelected = mainViewModel::updateExploreFilter,
                                    onToggleViewMode = mainViewModel::setExploreViewMode,
                                    onNameClick = { nameId ->
                                        navController.navigate(NavRoutes.nameDetail(selectedTrack, nameId))
                                    },
                                    onPlayAudio = { name ->
                                        mainViewModel.playPronunciation(name, selectedTrack)
                                    }
                                )
                            }

                            composable(NavRoutes.PROGRESS) {
                                val progressState by mainViewModel.progressUiState.collectAsStateWithLifecycle()
                                ProgressScreen(
                                    uiState = progressState,
                                    onSelectTrack = mainViewModel::selectTrack,
                                    onCategoryClick = { category ->
                                        navController.navigate(NavRoutes.masteryCategory(category))
                                    },
                                    onNameClick = { nameId ->
                                        navController.navigate(NavRoutes.nameDetail(progressState.selectedTrack, nameId))
                                    },
                                    onSessionClick = { sessionId ->
                                        navController.navigate(NavRoutes.sessionDetail(sessionId))
                                    },
                                    onLaunchSpeedBlitz = {
                                        sequentialGameViewModel.setTrack(progressState.selectedTrack)
                                        sequentialGameViewModel.startSpeedBlitzRound()
                                        navController.navigate(NavRoutes.SEQUENTIAL_GAME)
                                    }
                                )
                            }

                            composable(NavRoutes.SETTINGS) {
                                SettingsScreen(
                                    settings = settings,
                                    onVoiceLanguageChange = mainViewModel::setVoiceLanguage,
                                    onHapticsChange = mainViewModel::setHapticsEnabled,
                                    onDailyRemindersChange = { enabled ->
                                        mainViewModel.setDailyRemindersEnabled(enabled, context)
                                    },
                                    onThemeChange = mainViewModel::setThemePreference
                                )
                            }

                            composable(
                                route = NavRoutes.MASTERY_CATEGORY,
                                arguments = listOf(navArgument("category") { type = NavType.StringType })
                            ) { entry ->
                                val categoryArg = entry.arguments?.getString("category")
                                val category = runCatching {
                                    MasteryCategory.valueOf(categoryArg ?: MasteryCategory.MASTERED.name)
                                }.getOrDefault(MasteryCategory.MASTERED)
                                val selectedTrack by mainViewModel.selectedTrack.collectAsStateWithLifecycle()
                                val progressMap by mainViewModel.allProgress.collectAsStateWithLifecycle()
                                val categoryNames = remember(category, progressMap, selectedTrack) {
                                    mainViewModel.getNamesForCategory(category, progressMap, selectedTrack)
                                }

                                MasteryCategoryScreen(
                                    category = category,
                                    names = categoryNames,
                                    progressMap = progressMap,
                                    onNavigateBack = { navController.popBackStack() },
                                    onNameClick = { nameId ->
                                        navController.navigate(NavRoutes.nameDetail(selectedTrack, nameId))
                                    }
                                )
                            }

                            composable(
                                route = NavRoutes.ASSESSMENT,
                                arguments = listOf(
                                    navArgument("track") { type = NavType.StringType },
                                    navArgument("mode") { type = NavType.StringType },
                                    navArgument("durationMinutes") {
                                        type = NavType.IntType
                                        defaultValue = 5
                                    }
                                )
                            ) { entry ->
                                val trackArg = entry.arguments?.getString("track")
                                val initialTrack = runCatching {
                                    MemorizationTrack.valueOf(trackArg ?: MemorizationTrack.ALLAH_NAMES.name)
                                }.getOrDefault(MemorizationTrack.ALLAH_NAMES)
                                val modeArg = entry.arguments?.getString("mode")
                                val initialMode = runCatching {
                                    AssessmentMode.valueOf(modeArg ?: AssessmentMode.SPEAK.name)
                                }.getOrDefault(AssessmentMode.SPEAK)
                                val durationMinutesArg = entry.arguments?.getInt("durationMinutes") ?: 5

                                AssessmentScreen(
                                    viewModel = assessmentViewModel,
                                    initialTrack = initialTrack,
                                    initialMode = initialMode,
                                    initialDurationMinutes = durationMinutesArg,
                                    onNavigateBackHome = { navController.popBackStack() },
                                    onSessionCompleted = { completedSessionId ->
                                        DailyReminderScheduler.scheduleNext24HourReminder(context.applicationContext)
                                        navController.navigate(NavRoutes.sessionDetail(completedSessionId)) {
                                            popUpTo(NavRoutes.HOME) { inclusive = false }
                                        }
                                    }
                                )
                            }

                            composable(
                                route = NavRoutes.NAME_DETAIL,
                                arguments = listOf(
                                    navArgument("track") { type = NavType.StringType },
                                    navArgument("nameId") { type = NavType.IntType }
                                ),
                                enterTransition = {
                                    scaleIn(
                                        initialScale = 0.86f,
                                        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f)
                                    ) + fadeIn(animationSpec = tween(180))
                                },
                                exitTransition = {
                                    scaleOut(
                                        targetScale = 0.86f,
                                        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f)
                                    ) + fadeOut(animationSpec = tween(160))
                                },
                                popEnterTransition = {
                                    scaleIn(
                                        initialScale = 0.86f,
                                        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f)
                                    ) + fadeIn(animationSpec = tween(180))
                                },
                                popExitTransition = {
                                    scaleOut(
                                        targetScale = 0.86f,
                                        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f)
                                    ) + fadeOut(animationSpec = tween(160))
                                }
                            ) { entry ->
                                val trackArg = entry.arguments?.getString("track")
                                val track = runCatching {
                                    MemorizationTrack.valueOf(trackArg ?: MemorizationTrack.ALLAH_NAMES.name)
                                }.getOrDefault(MemorizationTrack.ALLAH_NAMES)
                                val nameId = entry.arguments?.getInt("nameId") ?: 1
                                val name = mainViewModel.getNameById(nameId, track)
                                if (name != null) {
                                    val progressMap by mainViewModel.allProgress.collectAsStateWithLifecycle()
                                    val playingId by mainViewModel.playingNameId.collectAsStateWithLifecycle()

                                    NameDetailScreen(
                                        name = name,
                                        track = track,
                                        progress = progressMap[nameId],
                                        isPlayingAudio = playingId == nameId,
                                        onNavigateBack = {
                                            mainViewModel.stopPronunciation()
                                            navController.popBackStack()
                                        },
                                        onPlayAudio = { targetName ->
                                            mainViewModel.playPronunciation(targetName, track)
                                        }
                                    )
                                }
                            }

                            composable(
                                route = NavRoutes.SESSION_DETAIL,
                                arguments = listOf(navArgument("sessionId") { type = NavType.LongType })
                            ) { entry ->
                                val sessionId = entry.arguments?.getLong("sessionId") ?: 0L
                                val session by mainViewModel.observeSessionById(sessionId)
                                    .collectAsStateWithLifecycle(initialValue = null)
                                val snapshots by mainViewModel.observeSnapshotsForSession(sessionId)
                                    .collectAsStateWithLifecycle(initialValue = emptyList())
                                val sessionTrack = session?.trackType ?: MemorizationTrack.ALLAH_NAMES

                                SessionDetailScreen(
                                    session = session,
                                    snapshots = snapshots,
                                    namesById = mainViewModel.getNamesByIdForTrack(sessionTrack),
                                    onNavigateBack = { navController.popBackStack() },
                                    onOpenNameDetail = { nameId ->
                                        navController.navigate(NavRoutes.nameDetail(sessionTrack, nameId))
                                    }
                                )
                            }
                        }
                    }
                }

                // Persistent Global Bottom Navigation Bar (only hides/expands when user explicitly taps chevron ^ / v)
                if (showHubChrome && !useNavRail) {
                    // Minimal centered `^` pill anchored neatly at bottom edge when collapsed
                    AnimatedVisibility(
                        visible = !isBottomNavExpanded,
                        enter = slideInVertically { it } + fadeIn(),
                        exit = slideOutVertically { it } + fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 10.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { isBottomNavExpanded = true }
                                .testTag("bottom_nav_expand_pill"),
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shadowElevation = 6.dp
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = "Open navigation menu",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    // Persistent bottom navigation bar with `v` collapse handle
                    AnimatedVisibility(
                        visible = isBottomNavExpanded,
                        enter = slideInVertically { it } + fadeIn(),
                        exit = slideOutVertically { it } + fadeOut(),
                        modifier = Modifier.align(Alignment.BottomCenter)
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shadowElevation = 12.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Down-chevron (`v`) collapse handle (only explicit user click collapses)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { isBottomNavExpanded = false }
                                        .padding(top = 8.dp, bottom = 4.dp)
                                        .testTag("bottom_nav_collapse_handle"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Collapse navigation menu",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .padding(horizontal = 18.dp, vertical = 2.dp)
                                                .size(22.dp)
                                        )
                                    }
                                }

                                NavigationBar(
                                    containerColor = Color.Transparent,
                                    tonalElevation = 0.dp,
                                    windowInsets = WindowInsets(0, 0, 0, 0)
                                ) {
                                    HubDestinations.forEach { dest ->
                                        val selected =
                                            currentDestination?.hierarchy?.any { it.route == dest.route } == true
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = {
                                                // Keep bottom navigation bar open and standing still on tab switch
                                                navController.navigate(dest.route) {
                                                    popUpTo(navController.graph.findStartDestination().id) {
                                                        saveState = true
                                                    }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = stringResource(dest.labelRes)
                                                )
                                            },
                                            label = { Text(stringResource(dest.labelRes)) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                            ),
                                            modifier = Modifier.testTag(dest.testTag)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // App-Opening Full-Screen Hadith Intro Overlay with Burn-Text Reveal (Image 1)
                // Tapping anywhere silently dismisses into Home with zero helper/skip text.
                AnimatedVisibility(
                    visible = showOpeningHadithIntro,
                    enter = fadeIn(tween(220)),
                    exit = fadeOut(tween(520)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    AppOpeningHadithBurnOverlay(
                        onFinishedOrSkipped = { showOpeningHadithIntro = false }
                    )
                }
            }
        }
    }
}

private const val OPENING_HADITH_ARABIC =
    "إِنَّ لِلَّهِ تِسْعَةً وَتِسْعِينَ اسْمًا مِائَةً إِلَّا وَاحِدًا مَنْ أَحْصَاهَا دَخَلَ الْجَنَّةَ"

private const val OPENING_HADITH_TRANSLATION =
    "Allah's Messenger (ﷺ) said: “Indeed, Allah has ninety-nine Names—one hundred minus one—and whoever enumerates and acts upon them will enter Paradise.”"

private const val OPENING_HADITH_CITATION =
    "Sahih al-Bukhari · Hadith 2736"

/**
 * Full-Screen App-Opening Hadith Intro matching Image 1:
 * - Subtle geometric Rub el Hizb octagon/circle watermark on a deep sanctuary background.
 * - Top Arabic calligraphy, thin horizontal gold divider line, italic serif English translation,
 *   and bottom citation pill (`Sahih al-Bukhari · Hadith 2736`).
 * - Progressive ~2.8-second ember-gold burn-in text reveal sweep settling into crisp mint-emerald
 *   and warm ivory text, followed by a smooth crossfade into the Home screen.
 * - Silent tap-anywhere-to-skip with strictly zero helper or placeholder text.
 */
@Composable
private fun AppOpeningHadithBurnOverlay(
    onFinishedOrSkipped: () -> Unit
) {
    val burnProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        burnProgress.snapTo(0f)
        burnProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2800, easing = LinearEasing)
        )
        delay(550L)
        onFinishedOrSkipped()
    }

    val progress = burnProgress.value
    val deepSanctuaryBg = Color(0xFF0E1B16)
    val watermarkGold = Color(0xFFD9B873)
    val settledMintEmerald = Color(0xFF66C7A1)
    val settledIvory = Color(0xFFF3EFE6)

    val arabicBurnText = remember(progress) {
        buildOpeningBurnAnnotatedString(
            text = OPENING_HADITH_ARABIC,
            progress = (progress * 1.15f).coerceIn(0f, 1f),
            settledColor = settledMintEmerald
        )
    }

    val englishBurnText = remember(progress) {
        buildOpeningBurnAnnotatedString(
            text = OPENING_HADITH_TRANSLATION,
            progress = ((progress - 0.12f) / 0.88f).coerceIn(0f, 1f),
            settledColor = settledIvory
        )
    }

    val citationAlpha = ((progress - 0.35f) / 0.65f).coerceIn(0.25f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(deepSanctuaryBg)
            .islamicGeometricWatermark(
                tint = watermarkGold,
                alpha = 0.065f
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinishedOrSkipped
            )
            .padding(horizontal = 28.dp, vertical = 32.dp)
            .testTag("app_opening_hadith_intro_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = arabicBurnText,
                fontFamily = AmiriFontFamily,
                fontSize = 30.sp,
                lineHeight = 52.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(22.dp))

            HorizontalDivider(
                modifier = Modifier.width(96.dp),
                thickness = 1.dp,
                color = watermarkGold.copy(alpha = 0.65f)
            )

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = englishBurnText,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = CormorantFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontStyle = FontStyle.Italic,
                    fontSize = 23.sp,
                    lineHeight = 34.sp
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(28.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF1A2B24).copy(alpha = citationAlpha),
                border = BorderStroke(1.dp, Color(0xFF355045).copy(alpha = citationAlpha))
            ) {
                Text(
                    text = OPENING_HADITH_CITATION,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = settledMintEmerald.copy(alpha = citationAlpha),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }
    }
}

private fun buildOpeningBurnAnnotatedString(
    text: String,
    progress: Float,
    settledColor: Color
) = buildAnnotatedString {
    if (text.isEmpty()) return@buildAnnotatedString
    val emberGold = Color(0xFFF59E0B)
    val luminousGold = Color(0xFFFDE68A)

    val len = text.length
    val waveWidth = 0.28f
    val head = progress * (1f + waveWidth)

    for (i in 0 until len) {
        val charPos = i.toFloat() / len.coerceAtLeast(1).toFloat()
        val localT = ((head - charPos) / waveWidth).coerceIn(0f, 1f)

        val charColor = when {
            localT <= 0f -> emberGold.copy(alpha = 0.16f)
            localT < 0.45f -> {
                val f = (localT / 0.45f).coerceIn(0f, 1f)
                lerp(emberGold.copy(alpha = 0.35f), emberGold, f)
            }
            localT < 0.80f -> {
                val f = ((localT - 0.45f) / 0.35f).coerceIn(0f, 1f)
                lerp(emberGold, luminousGold, f)
            }
            else -> {
                val f = ((localT - 0.80f) / 0.20f).coerceIn(0f, 1f)
                lerp(luminousGold, settledColor, f)
            }
        }

        withStyle(SpanStyle(color = charColor)) {
            append(text[i])
        }
    }
}
