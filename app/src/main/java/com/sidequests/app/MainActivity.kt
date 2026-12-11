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
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlin.math.roundToInt
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.sidequests.app.data.model.QuestType
import com.sidequests.app.data.model.QuestWithStats
import com.sidequests.app.ui.components.GlassButton
import com.sidequests.app.ui.components.LiquidGlassBackground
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
                LiquidGlassBackground(isDark = selectedTheme.isDark) {
                    SideQuestsRoot(viewModel = viewModel)
                }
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
                    onNavigate = { route ->
                        navController.navigate(route) {
                            popUpTo(TopDestination.HOME.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    modifier = Modifier.weight(1f)
                )

                if (currentRoute != TopDestination.PROGRESS.route) {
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
            startDestination = TopDestination.HOME.route,
            modifier = Modifier
                .statusBarsPadding()
                .padding(top = innerPadding.calculateTopPadding())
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
        var motivationValue by remember(prompt.quest.id, prompt.logId) { mutableFloatStateOf(7f) }
        val motivationScore = motivationValue.roundToInt().coerceIn(0, 10)

        AlertDialog(
            onDismissRequest = viewModel::dismissPostTimerPrompt,
            title = { Text("Sesión guardada (+${prompt.savedMinutes}m)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Motivación (0–10)",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "$motivationScore / 10",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = motivationValue,
                        onValueChange = { motivationValue = it },
                        valueRange = 0f..10f,
                        steps = 9
                    )
                    if (prompt.quest.type != QuestType.HABIT) {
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
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.savePostTimerFeedback(
                            quest = prompt.quest,
                            logId = prompt.logId,
                            motivation = motivationScore,
                            nextStep = nextStepText
                        )
                    }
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

@Composable
private fun GlassBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val destinations = TopDestination.entries
    val selectedIndex = destinations.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    val surface = MaterialTheme.colorScheme.surface
    val primary = MaterialTheme.colorScheme.primary
    val isDark = surface.red + surface.green + surface.blue < 1.5f

    BoxWithConstraints(
        modifier = modifier
            .height(60.dp)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        surface.copy(alpha = if (isDark) 0.78f else 0.88f),
                        surface.copy(alpha = if (isDark) 0.64f else 0.76f)
                    )
                ),
                CircleShape
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.28f else 0.75f),
                        Color.White.copy(alpha = if (isDark) 0.08f else 0.25f)
                    )
                ),
                shape = CircleShape
            )
            .padding(5.dp)
    ) {
        val itemWidth = maxWidth / destinations.size
        val lensOffset by animateDpAsState(
            targetValue = itemWidth * selectedIndex,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "bottom_glass_lens"
        )

        // Traveling glass lens
        Box(
            modifier = Modifier
                .offset(x = lensOffset)
                .width(itemWidth)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            primary.copy(alpha = if (isDark) 0.30f else 0.22f),
                            primary.copy(alpha = if (isDark) 0.16f else 0.12f)
                        )
                    ),
                    CircleShape
                )
                .border(1.dp, primary.copy(alpha = 0.45f), CircleShape)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            destinations.forEachIndexed { index, dest ->
                val isSelected = index == selectedIndex
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable { onNavigate(dest.route) }
                ) {
                    Icon(
                        imageVector = dest.icon,
                        contentDescription = dest.label,
                        tint = if (isSelected) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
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
                        label = {
                            Text(
                                if (mins >= 60) {
                                    "${mins / 60}h ${if (mins % 60 > 0) "${mins % 60}m" else ""}".trim()
                                } else {
                                    "${mins}m"
                                }
                            )
                        }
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
