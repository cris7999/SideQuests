package com.sidequests.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.sidequests.app.ui.components.GlassBottomBar
import com.sidequests.app.ui.components.GlassButton
import com.sidequests.app.ui.components.QuestDetailSheet
import com.sidequests.app.ui.components.QuickAddQuestSheet
import com.sidequests.app.ui.components.ThemePickerSheet
import com.sidequests.app.ui.components.TopDestination
import com.sidequests.app.ui.dialogs.DailyGoalDialog
import com.sidequests.app.ui.dialogs.ImportConfirmDialog
import com.sidequests.app.ui.dialogs.PostTimerDialog
import com.sidequests.app.ui.screens.HomeScreen
import com.sidequests.app.ui.screens.ProgressScreen
import com.sidequests.app.ui.screens.QuestsScreen
import com.sidequests.app.ui.viewmodel.SideQuestsViewModel

private val HOME = TopDestination("home", "Hoy", Icons.Rounded.Bolt)
private val QUESTS = TopDestination("quests", "Quests", Icons.AutoMirrored.Rounded.ListAlt)
private val PROGRESS = TopDestination("progress", "Progreso", Icons.Rounded.BarChart)
private val DESTINATIONS = listOf(HOME, QUESTS, PROGRESS)

private const val BACKUP_FILE_NAME = "sidequests-backup.json"
private const val BACKUP_MIME = "application/json"

/** The whole app below the theme: navigation, sheets, dialogs and messages. */
@Composable
fun SideQuestsRoot(viewModel: SideQuestsViewModel) {
    val state by viewModel.uiState.collectAsState()
    val selectedTheme by viewModel.selectedTheme.collectAsState()
    val postTimerPrompt by viewModel.postTimerPrompt.collectAsState()
    val pendingImport by viewModel.pendingImport.collectAsState()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val snackbarHostState = remember { SnackbarHostState() }
    var showAddSheet by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }
    var showDailyGoalDialog by remember { mutableStateOf(false) }
    var detailQuestId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = if (event.undoLogId != null) "Deshacer" else null,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed && event.undoLogId != null) {
                viewModel.undoLog(event.undoLogId)
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BACKUP_MIME)) { uri ->
        if (uri != null) viewModel.exportBackup(uri.toString())
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.requestImport(uri.toString())
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                GlassBottomBar(
                    currentRoute = currentRoute,
                    destinations = DESTINATIONS,
                    onNavigate = { route ->
                        navController.navigate(route) {
                            popUpTo(HOME.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                if (currentRoute != PROGRESS.route) {
                    GlassButton(
                        onClick = { showAddSheet = true },
                        tinted = true,
                        shape = CircleShape,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Nueva SideQuest",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = HOME.route,
            modifier = Modifier
                .statusBarsPadding()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            composable(HOME.route) {
                HomeScreen(
                    state = state,
                    onSelectGap = viewModel::selectGap,
                    onSelectEnergy = viewModel::selectEnergy,
                    onPickRandom = viewModel::pickRandomForGap,
                    onQuickLog = viewModel::quickLog,
                    onStartTimer = viewModel::startTimer,
                    onToggleTimerPause = viewModel::toggleTimerPause,
                    onStopAndSaveTimer = viewModel::stopAndSaveTimer,
                    onDiscardTimer = viewModel::discardTimer,
                    onQuestClick = { detailQuestId = it.quest.id },
                    onSeedSamples = viewModel::seedSamples,
                    onOpenAddSheet = { showAddSheet = true },
                    onOpenThemePicker = { showThemePicker = true },
                    onEditDailyGoal = { showDailyGoalDialog = true }
                )
            }
            composable(QUESTS.route) {
                QuestsScreen(
                    state = state,
                    onQuickLog = viewModel::quickLog,
                    onStartTimer = viewModel::startTimer,
                    onQuestClick = { detailQuestId = it.quest.id }
                )
            }
            composable(PROGRESS.route) {
                ProgressScreen(
                    state = state,
                    selectedTheme = selectedTheme,
                    onOpenThemePicker = { showThemePicker = true },
                    onExportBackup = { exportLauncher.launch(BACKUP_FILE_NAME) },
                    onImportBackup = { importLauncher.launch(arrayOf(BACKUP_MIME)) }
                )
            }
        }
    }

    if (showAddSheet) {
        QuickAddQuestSheet(onDismiss = { showAddSheet = false }, onCreate = viewModel::createQuest)
    }

    if (showThemePicker) {
        ThemePickerSheet(
            selectedTheme = selectedTheme,
            onSelectTheme = viewModel::selectTheme,
            onDismiss = { showThemePicker = false }
        )
    }

    if (showDailyGoalDialog) {
        DailyGoalDialog(
            currentGoalMinutes = state.dailyGoalMinutes,
            onSelectGoal = {
                viewModel.setDailyGoalMinutes(it)
                showDailyGoalDialog = false
            },
            onDismiss = { showDailyGoalDialog = false }
        )
    }

    postTimerPrompt?.let { prompt ->
        PostTimerDialog(
            prompt = prompt,
            onSave = { motivation, nextStep ->
                viewModel.savePostTimerFeedback(prompt.quest, prompt.logId, motivation, nextStep)
            },
            onDismiss = viewModel::dismissPostTimerPrompt
        )
    }

    pendingImport?.let { pending ->
        ImportConfirmDialog(
            summary = pending.summary,
            onConfirm = viewModel::confirmImport,
            onDismiss = viewModel::cancelImport
        )
    }

    // Looked up by id on every change, so the sheet always shows the stored quest.
    val detailItem = detailQuestId?.let { id -> (state.activeQuests + state.archivedQuests).find { it.quest.id == id } }
    if (detailItem != null) {
        val quest = detailItem.quest
        QuestDetailSheet(
            item = detailItem,
            onDismiss = { detailQuestId = null },
            onSave = { form -> viewModel.editQuest(quest, form) },
            onSetArchived = { archived -> viewModel.setArchived(quest, archived) },
            onIncrementModule = { delta -> viewModel.incrementModule(quest, delta) },
            onAddSubTask = { title -> viewModel.addSubTask(quest.id, title, detailItem.subTasks.size) },
            onToggleSubTask = viewModel::toggleSubTask,
            onDeleteSubTask = viewModel::deleteSubTask,
            onDeleteLog = viewModel::deleteLog,
            onDelete = { viewModel.deleteQuest(quest) }
        )
    }
}
