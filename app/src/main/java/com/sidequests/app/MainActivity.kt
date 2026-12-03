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
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ListAlt
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
    QUESTS("quests", "Quests", Icons.Rounded.ListAlt),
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
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val snackbarHostState = remember { SnackbarHostState() }
    var showAddSheet by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }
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
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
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
                    onPickRandom = viewModel::pickRandomForGap,
                    onQuickLog = viewModel::quickLog,
                    onStartTimer = viewModel::startTimer,
                    onToggleTimerPause = viewModel::toggleTimerPause,
                    onStopAndSaveTimer = viewModel::stopAndSaveTimer,
                    onDiscardTimer = viewModel::discardTimer,
                    onQuestClick = { selectedQuestForDetail = it },
                    onSeedSamples = viewModel::seedSamples,
                    onOpenAddSheet = { showAddSheet = true },
                    onOpenThemePicker = { showThemePicker = true }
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

    selectedQuestForDetail?.let { detailItem ->
        val freshItem = (state.activeQuests + state.archivedQuests)
            .find { it.quest.id == detailItem.quest.id } ?: detailItem
        QuestDetailSheet(
            item = freshItem,
            onDismiss = { selectedQuestForDetail = null },
            onUpdate = viewModel::updateQuest,
            onIncrementModule = { delta -> viewModel.incrementModule(freshItem.quest, delta) },
            onDelete = { viewModel.deleteQuest(freshItem.quest) }
        )
    }
}
