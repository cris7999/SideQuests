package com.sidequests.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.sidequests.app.data.model.QuestWithStats
import com.sidequests.app.ui.components.QuestDetailSheet
import com.sidequests.app.ui.components.QuickAddQuestSheet
import com.sidequests.app.ui.components.ThemePickerSheet
import com.sidequests.app.ui.screens.HomeScreen
import com.sidequests.app.ui.screens.ProgressScreen
import com.sidequests.app.ui.screens.QuestsScreen
import com.sidequests.app.ui.theme.SideQuestsTheme
import com.sidequests.app.ui.viewmodel.SideQuestsViewModel

private enum class TopDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME("home", "Hoy", Icons.Rounded.Bolt),
    QUESTS("quests", "Quests", Icons.AutoMirrored.Rounded.ListAlt),
    PROGRESS("progress", "Progreso", Icons.Rounded.BarChart)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: SideQuestsViewModel = viewModel()
            val selectedTheme by viewModel.selectedTheme.collectAsState()
            SideQuestsTheme(appTheme = selectedTheme) {
                SideQuestsRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun SideQuestsRoot(
    viewModel: SideQuestsViewModel = viewModel()
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val selectedTheme by viewModel.selectedTheme.collectAsState()
    val postTimerPrompt by viewModel.postTimerPrompt.collectAsState()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val snackbarHostState = remember { SnackbarHostState() }
    var showAddSheet by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }
    var showDailyGoalDialog by remember { mutableStateOf(false) }
    var selectedQuestForDetail by remember { mutableStateOf<QuestWithStats?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(Unit) {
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

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup { json ->
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val json = context.contentResolver.openInputStream(uri)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
            if (json != null) {
                viewModel.importBackup(json)
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (currentRoute != TopDestination.PROGRESS.route) {
                FloatingActionButton(
                    onClick = { showAddSheet = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Nueva SideQuest")
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                TopDestination.entries.forEach { dest ->
                    NavigationBarItem(
                        selected = currentRoute == dest.route,
                        onClick = {
                            navController.navigate(dest.route) {
                                popUpTo(TopDestination.HOME.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                        label = { Text(dest.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopDestination.HOME.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(TopDestination.HOME.route) {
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
                    onQuestClick = { selectedQuestForDetail = it },
                    onSeedSamples = viewModel::seedSamples,
                    onOpenAddSheet = { showAddSheet = true },
                    onOpenThemePicker = { showThemePicker = true },
                    onEditDailyGoal = { showDailyGoalDialog = true }
                )
            }
            composable(TopDestination.QUESTS.route) {
                QuestsScreen(
                    state = state,
                    onQuickLog = viewModel::quickLog,
                    onStartTimer = viewModel::startTimer,
                    onQuestClick = { selectedQuestForDetail = it }
                )
            }
            composable(TopDestination.PROGRESS.route) {
                ProgressScreen(
                    state = state,
                    selectedTheme = selectedTheme,
                    onOpenThemePicker = { showThemePicker = true },
                    onExportBackup = { exportLauncher.launch("sidequests-backup.json") },
                    onImportBackup = { importLauncher.launch(arrayOf("application/json")) }
                )
            }
        }
    }

    if (showAddSheet) {
        QuickAddQuestSheet(
            onDismiss = { showAddSheet = false },
            onCreate = viewModel::createQuest
        )
    }

    if (showThemePicker) {
        ThemePickerSheet(
            selectedTheme = selectedTheme,
            onSelectTheme = { viewModel.selectTheme(it) },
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
        var nextStepText by remember(prompt.quest.id) { mutableStateOf(prompt.quest.nextStep) }
        AlertDialog(
            onDismissRequest = viewModel::dismissPostTimerPrompt,
            title = { Text("Sesión guardada (+${prompt.savedMinutes}m)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "¿Cuál es el próximo paso para ${prompt.quest.title}?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = nextStepText,
                        onValueChange = { nextStepText = it },
                        placeholder = { Text("Ej: Revisar módulo 5...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.updateNextStepFromPostTimer(prompt.quest, nextStepText) }
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissPostTimerPrompt) {
                    Text("Omitir")
                }
            }
        )
    }

    selectedQuestForDetail?.let { detailItem ->
        val freshItem = (state.activeQuests + state.archivedQuests)
            .find { it.quest.id == detailItem.quest.id } ?: detailItem
        QuestDetailSheet(
            item = freshItem,
            onDismiss = { selectedQuestForDetail = null },
            onUpdate = viewModel::updateQuest,
            onIncrementModule = { delta -> viewModel.incrementModule(freshItem.quest, delta) },
            onAddSubTask = { title ->
                viewModel.addSubTask(freshItem.quest.id, title, freshItem.subTasks.size)
            },
            onToggleSubTask = { subTask ->
                viewModel.toggleSubTask(freshItem.quest, subTask, freshItem.subTasks)
            },
            onDeleteSubTask = viewModel::deleteSubTask,
            onDeleteLog = viewModel::deleteLog,
            onDelete = { viewModel.deleteQuest(freshItem.quest) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyGoalDialog(
    currentGoalMinutes: Int,
    onSelectGoal: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Objetivo diario") },
        text = {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 45, 60, 90).forEach { mins ->
                    FilterChip(
                        selected = currentGoalMinutes == mins,
                        onClick = { onSelectGoal(mins) },
                        label = { Text(if (mins >= 60) "${mins / 60}h ${if (mins % 60 > 0) "${mins % 60}m" else ""}".trim() else "${mins}m") }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}
