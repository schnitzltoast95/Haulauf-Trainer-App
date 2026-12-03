package com.example.myapplication.ui

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import com.example.myapplication.data.ExerciseSection
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.myapplication.data.TrainingPreset
import com.example.myapplication.data.SavedPreset
import com.example.myapplication.data.AudioLevels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.myapplication.data.SeasonalCalendar
import com.example.myapplication.data.SeasonalChallenge
import com.example.myapplication.seasonal.rememberSeasonalClock

@Composable
fun HaulaufApp(
    viewModel: HaulaufViewModel
) {
    val navController = rememberNavController()
    val preset by viewModel.preset.collectAsState()
    val moveOverrides by viewModel.moveOverrides.collectAsState()
    val allMoves by viewModel.allMoves.collectAsState()
    val savedPresets by viewModel.savedPresets.collectAsState()
    val uiLanguage by viewModel.uiLanguage.collectAsState()
    val statisticsSnapshot by viewModel.statisticsSnapshot.collectAsState()
    val ttsSpeechRate by viewModel.ttsSpeechRate.collectAsState()
    val ttsVoiceName by viewModel.ttsVoiceName.collectAsState()
    val seasonalNow = rememberSeasonalClock()
    val seasonalEvent = SeasonalCalendar.eventAt(seasonalNow)
    val seasonalChallenge = seasonalEvent?.let { event ->
        statisticsSnapshot.seasonalChallenge?.takeIf { it.event.key == event.key }
            ?: SeasonalChallenge(event, 0)
    }
    LaunchedEffect(seasonalNow) { viewModel.refreshStatistics(seasonalNow) }

    val globalAudio by viewModel.globalAudio.collectAsState()
    var editing by rememberSaveable { mutableStateOf<SavedPreset?>(null) }
    var editorInitial by rememberSaveable { mutableStateOf(TrainingPreset()) }
    fun openEditor(value: TrainingPreset, saved: SavedPreset? = null) {
        editing = saved
        editorInitial = value
        navController.navigate("setup")
    }

    val strings = remember(uiLanguage) {
        if (uiLanguage == "en") StringsEn else StringsDe
    }
    val bugReportTrail = remember { BugReportTrail() }
    DisposableEffect(navController) {
        val listener = NavController.OnDestinationChangedListener { _, destination, arguments ->
            bugReportTrail.record(
                destination.route ?: "home",
                arguments?.getString("section"),
                arguments?.getString("moveId")
            )
        }
        navController.addOnDestinationChangedListener(listener)
        onDispose { navController.removeOnDestinationChangedListener(listener) }
    }
    LaunchedEffect(viewModel) {
        viewModel.trainingState.collect { bugReportTrail.recordTrainingState(it) }
    }

    CompositionLocalProvider(LocalStrings provides strings) {
    Box(Modifier.fillMaxSize()) {
    NavHost(
        navController = navController,
        startDestination = "home"
    ) {
        composable("home") {
            LaunchedEffect(Unit) { viewModel.refreshStatistics(seasonalNow) }
            HomeScreen(
                preset = preset,
                allMoves = allMoves,
                german = uiLanguage == "de",
                onQuickstart = {
                    if (allMoves.none { it.id in preset.selectedMoveIds }) openEditor(preset)
                    else viewModel.startQuickstart { navController.navigate("training") }
                },
                onConfigureTraining = { openEditor(preset) },
                onEditCurrentSession = { openEditor(preset) },
                onOpenMoveDetails = { navController.navigate("move_audio_list") },
                onOpenSettings = { navController.navigate("settings") },
                onOpenPresets = { navController.navigate("presets") },
                onOpenStatistics = { navController.navigate("statistics") },
                seasonalEvent = seasonalEvent,
                seasonalChallenge = seasonalChallenge
            )
        }
        composable("statistics") {
            LaunchedEffect(Unit) { viewModel.refreshStatistics() }
            StatisticsScreen(
                snapshot = statisticsSnapshot.copy(seasonalChallenge = seasonalChallenge),
                german = uiLanguage == "de",
                onBack = { navController.popBackStack() },
            )
        }
        composable("setup") {
            TrainingEditor(
                initial = editorInitial,
                saved = editing,
                allMoves = allMoves,
                onStart = { draft ->
                    viewModel.updatePreset(draft)
                    viewModel.savePresetAndStart { navController.navigate("training") }
                },
                onSave = { name, id, draft, done, failed ->
                    viewModel.savePreset(name, id, draft, done, failed)
                },
                onSaved = {
                    navController.navigate("presets?saved=true") {
                        popUpTo("home")
                        launchSingleTop = true
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = "presets?saved={saved}",
            arguments = listOf(navArgument("saved") {
                type = NavType.BoolType
                defaultValue = false
            })
        ) { backStackEntry ->
            val showSavedFeedback = backStackEntry.arguments?.getBoolean("saved") ?: false
            PresetLibraryScreen(
                savedPresets = savedPresets,
                allMoves = allMoves,
                showSavedFeedback = showSavedFeedback,
                onCreateNew = { openEditor(TrainingPreset()) },
                onCopyPreset = { source -> openEditor(source.preset) },
                onRenamePreset = viewModel::renamePreset,
                onStartPreset = { savedPreset ->
                    viewModel.loadPreset(savedPreset)
                    viewModel.savePresetAndStart { navController.navigate("training") }
                },
                onEditPreset = { savedPreset ->
                    openEditor(savedPreset.preset, savedPreset)
                },
                onDeletePreset = { savedPreset ->
                    viewModel.deletePreset(savedPreset.id)
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = "move_audio/{moveId}?section={section}&add={add}",
            arguments = listOf(navArgument("moveId") { type = NavType.StringType },
                navArgument("section") { type = NavType.StringType; defaultValue = "DATA" },
                navArgument("add") { type = NavType.BoolType; defaultValue = false })
        ) { backStackEntry ->
            val moveId = backStackEntry.arguments?.getString("moveId") ?: return@composable
            val section = ExerciseSection.valueOf(backStackEntry.arguments?.getString("section") ?: "DATA")
            DisposableEffect(Unit) { onDispose { viewModel.stopExercisePreview() } }
            ExerciseEditor(
                moveId = moveId,
                section = section,
                addMediaOnOpen = backStackEntry.arguments?.getBoolean("add") == true,
                standardVoiceLabel = ttsVoiceName?.let { voiceLabel(it, uiLanguage == "de") },
                allMoves = allMoves,
                overrideUri = moveOverrides[moveId],
                savedPresets = savedPresets,
                onSave = { move, audio, done, failed -> viewModel.saveExerciseSection(section, move, audio, done, failed) },
                onPreview = viewModel::previewExercise,
                onDelete = viewModel::removeCustomMove,
                onDeleted = { navController.popBackStack("move_audio_list", inclusive = false) },
                onBack = { navController.popBackStack() }
            )
        }

        composable("move_details/{moveId}", arguments = listOf(navArgument("moveId") { type = NavType.StringType })) { entry ->
            val move = allMoves.find { it.id == entry.arguments?.getString("moveId") }
            DisposableEffect(Unit) { onDispose { viewModel.stopExercisePreview() } }
            if (move != null) ExerciseDetailScreen(move,
                onPreview = { viewModel.testMoveAudio(move.id) },
                onEdit = { section -> navController.navigate("move_audio/${move.id}?section=${section.name}") },
                onAddMedia = { navController.navigate("move_audio/${move.id}?section=MEDIA&add=true") },
                relatedVariants = allMoves.filter { it.identity.baseMoveId == (move.identity.baseMoveId ?: move.id) && it.id != move.id },
                baseName = move.identity.baseMoveId?.let { id -> allMoves.find { it.id == id }?.trainingName },
                onOpenVariant = { id -> navController.navigate("move_details/$id") },
                onManageNames = { navController.navigate("move_names/${move.id}") },
                onBack = { navController.popBackStack() })
        }

        composable("move_names/{moveId}", arguments = listOf(navArgument("moveId") { type = NavType.StringType })) { entry ->
            val move = allMoves.find { it.id == entry.arguments?.getString("moveId") }
            if (move != null) NamesVariantsScreen(
                move = move,
                variants = allMoves.filter { it.identity.baseMoveId == (move.identity.baseMoveId ?: move.id) && it.id != move.id },
                onSave = { identity, done, failed -> viewModel.saveMoveIdentity(move.id, identity, done, failed) },
                onCreateVariant = { name, master, source, done, failed ->
                    viewModel.addVariant(move, name, master, source, done, failed)
                },
                onOpenVariant = { id -> navController.navigate("move_details/$id") },
                onBack = { navController.popBackStack() }
            )
        }

        composable("training") {
            TrainingScreen(
                preset = preset,
                state = viewModel.trainingState,
                onPause = viewModel::pauseTraining,
                onResume = viewModel::resumeTraining,
                onRestart = viewModel::restartTraining,
                onStop = {
                    viewModel.stopTraining()
                    navController.popBackStack("home", inclusive = false)
                }
            )
        }

        composable("settings") {
            SettingsScreen(
                preset = (globalAudio ?: AudioLevels.from(preset)).applyTo(preset),
                legacyAudio = globalAudio == null,
                onUseLegacyAudio = { viewModel.saveGlobalAudio(null) },
                ttsSpeechRate = ttsSpeechRate,
                onTtsSpeechRateChange = viewModel::saveTtsSpeechRate,
                ttsVoiceName = ttsVoiceName,
                onTtsVoiceChange = viewModel::saveTtsVoiceName,
                uiLanguage = uiLanguage,
                onUiLanguageChange = viewModel::saveUiLanguage,
                onPresetChange = { viewModel.saveGlobalAudio(AudioLevels.from(it)) },
                onClose = { navController.popBackStack() },
                onOpenLicenses = { navController.navigate("licenses") },
                goldenNoodleKey = SeasonalCalendar.goldenNoodleKeyAt(seasonalNow)
            )
        }

        composable("licenses") {
            OpenSourceLicensesScreen(german = uiLanguage == "de", onBack = { navController.popBackStack() })
        }

        composable("move_audio_list") {
            MoveAudioListScreen(
                allMoves = allMoves,
                moveOverrides = moveOverrides,
                onAddMove = { name, category ->
                    viewModel.addCustomMove(name, category) { id ->
                        navController.navigate("move_details/$id")
                        navController.navigate("move_audio/$id?section=DATA")
                    }
                },
                onTestMove = viewModel::testMoveAudio,
                onOpenMoveDetails = { id -> navController.navigate("move_details/$id") },
                onBack = { navController.popBackStack() }
            )
        }
    }
    BugReportOverlay(
        context = {
            val entry = navController.currentBackStackEntry
            val route = entry?.destination?.route ?: "home"
            val section = entry?.arguments?.getString("section")
            val moveId = entry?.arguments?.getString("moveId")
            bugReportTrail.record(route, section, moveId)
            bugReportContext(
                route, section, moveId, viewModel.trainingState.value,
                bugReportTrail.beforeCurrent(), bugReportTrail.recentTrainingPhases()
            )
        },
        language = uiLanguage
    )
    }
    }
}
