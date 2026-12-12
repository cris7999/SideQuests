package com.sidequests.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sidequests.core.quest.EnergyLevel
import com.sidequests.app.data.model.QuestEntity
import com.sidequests.core.quest.QuestType
import com.sidequests.app.data.model.QuestWithStats
import com.sidequests.app.data.model.SessionLogEntity
import com.sidequests.app.data.model.SubTaskEntity
import com.sidequests.app.timer.ActiveTimerState
import com.sidequests.app.ui.components.GlassSegmentedTabs
import com.sidequests.app.ui.components.QuestDetailSheet
import com.sidequests.app.ui.components.QuickAddQuestSheet
import com.sidequests.app.ui.components.ThemePickerSheet
import com.sidequests.app.ui.screens.HomeScreen
import com.sidequests.app.ui.screens.ProgressScreen
import com.sidequests.app.ui.screens.QuestsScreen
import com.sidequests.app.ui.theme.AppThemeId
import com.sidequests.app.ui.theme.SideQuestsTheme
import com.sidequests.core.stats.CategoryXp
import com.sidequests.core.stats.DailyBarPoint
import com.sidequests.app.ui.viewmodel.SideQuestsUiState
import com.sidequests.app.testing.tapInSheet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScreenComponentsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleProject() = QuestWithStats(
        quest = QuestEntity(
            id = 1L,
            title = "App SideQuests",
            type = QuestType.PROJECT,
            category = "Tech",
            nextStep = "Revisar tests",
            estimatedMinutes = 20
        ),
        totalMinutes = 120,
        weekMinutes = 45,
        weekDaysCount = 2,
        todayMinutes = 15,
        isDoneToday = true
    )

    private fun sampleHabit() = QuestWithStats(
        quest = QuestEntity(
            id = 2L,
            title = "Leer 10 páginas",
            type = QuestType.HABIT,
            category = "Hábitos",
            estimatedMinutes = 10,
            weeklyGoalDays = 4
        ),
        totalMinutes = 50,
        weekMinutes = 20,
        weekDaysCount = 2,
        todayMinutes = 0,
        isDoneToday = false
    )

    @Test
    fun homeScreen_emptyState_triggersSeedSamples() {
        var seeded = false
        composeRule.setContent {
            SideQuestsTheme {
                HomeScreen(
                    state = SideQuestsUiState(),
                    onSelectGap = {},
                    onPickRandom = {},
                    onQuickLog = { _, _ -> },
                    onStartTimer = {},
                    onToggleTimerPause = {},
                    onStopAndSaveTimer = {},
                    onDiscardTimer = {},
                    onQuestClick = {},
                    onSeedSamples = { seeded = true },
                    onOpenAddSheet = {}
                )
            }
        }

        composeRule.onNodeWithText("Empieza a aprovechar tus huecos").assertIsDisplayed()
        composeRule.onNodeWithText("Cargar ejemplos").performClick()
        assertTrue(seeded)
    }

    @Test
    fun homeScreen_quickLogAndGapChips_triggerCallbacks() {
        var loggedMinutes = 0
        var selectedGap: Int? = null
        var timerStartedFor: Long? = null
        val project = sampleProject()

        composeRule.setContent {
            SideQuestsTheme {
                HomeScreen(
                    state = SideQuestsUiState(
                        activeQuests = listOf(project),
                        filteredHomeQuests = listOf(project),
                        weeklyRescuedMinutes = 75,
                        todayRescuedMinutes = 15
                    ),
                    onSelectGap = { selectedGap = it },
                    onPickRandom = {},
                    onQuickLog = { _, mins -> loggedMinutes = mins },
                    onStartTimer = { timerStartedFor = it.id },
                    onToggleTimerPause = {},
                    onStopAndSaveTimer = {},
                    onDiscardTimer = {},
                    onQuestClick = {},
                    onSeedSamples = {},
                    onOpenAddSheet = {}
                )
            }
        }

        composeRule.onNodeWithText("Esta semana rescataste 1h 15m").assertIsDisplayed()
        composeRule.onNodeWithText("10m").performClick()
        assertEquals(10, selectedGap)

        composeRule.onNodeWithText("+15m").performClick()
        assertEquals(15, loggedMinutes)

        composeRule.onNodeWithContentDescription("Iniciar timer").performClick()
        assertEquals(1L, timerStartedFor)
    }

    @Test
    fun homeScreen_activeTimerBanner_displaysTimeAndSaveAction() {
        var saved = false
        var discarded = false

        composeRule.setContent {
            SideQuestsTheme {
                HomeScreen(
                    state = SideQuestsUiState(
                        activeTimer = ActiveTimerState(
                            questId = 1L,
                            questTitle = "Estudio AWS",
                            elapsedSeconds = 65L,
                            isRunning = true
                        )
                    ),
                    onSelectGap = {},
                    onPickRandom = {},
                    onQuickLog = { _, _ -> },
                    onStartTimer = {},
                    onToggleTimerPause = {},
                    onStopAndSaveTimer = { saved = true },
                    onDiscardTimer = { discarded = true },
                    onQuestClick = {},
                    onSeedSamples = {},
                    onOpenAddSheet = {}
                )
            }
        }

        composeRule.onNodeWithText("Estudio AWS").assertIsDisplayed()
        composeRule.onNodeWithText("01:05").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Guardar sesión").performClick()
        assertTrue(saved)
        composeRule.onNodeWithContentDescription("Descartar").performClick()
        assertTrue(discarded)
    }

    @Test
    fun questsScreen_filtersByType() {
        val project = sampleProject()
        val habit = sampleHabit()

        composeRule.setContent {
            SideQuestsTheme {
                QuestsScreen(
                    state = SideQuestsUiState(
                        activeQuests = listOf(project, habit)
                    ),
                    onQuickLog = { _, _ -> },
                    onStartTimer = {},
                    onQuestClick = {}
                )
            }
        }

        composeRule.onNodeWithText("App SideQuests").assertIsDisplayed()
        composeRule.onNodeWithText("Leer 10 páginas").assertIsDisplayed()

        composeRule.onNodeWithText("Proyectos").performClick()
        composeRule.onNodeWithText("App SideQuests").assertIsDisplayed()
        composeRule.onNodeWithText("Leer 10 páginas").assertDoesNotExist()
    }

    @Test
    fun progressScreen_displaysStatsChartXpAndBackupButtons() {
        var exported = false
        var imported = false

        composeRule.setContent {
            SideQuestsTheme {
                ProgressScreen(
                    state = SideQuestsUiState(
                        weeklyRescuedMinutes = 90,
                        todayRescuedMinutes = 45,
                        last7DaysChart = listOf(
                            DailyBarPoint("L", 30),
                            DailyBarPoint("M", 0),
                            DailyBarPoint("X", 60)
                        ),
                        categoryXp = listOf(CategoryXp("Tech", xp = 140, level = 2, progressToNext = 0.2f))
                    ),
                    onExportBackup = { exported = true },
                    onImportBackup = { imported = true }
                )
            }
        }

        composeRule.onNodeWithText("1h 30m").assertIsDisplayed()
        composeRule.onNodeWithText("45m").assertIsDisplayed()
        composeRule.onNodeWithText("Nv.2 · 140 XP").assertIsDisplayed()

        composeRule.onNodeWithText("Exportar").performClick()
        assertTrue(exported)
        composeRule.onNodeWithText("Importar").performClick()
        assertTrue(imported)
    }

    @Test
    fun quickAddQuestSheet_validatesTitleAndCreatesQuest() {
        var createdTitle = ""
        var createdType: QuestType? = null

        composeRule.setContent {
            SideQuestsTheme {
                QuickAddQuestSheet(
                    onDismiss = {},
                    onCreate = { form ->
                        createdTitle = form.title
                        createdType = form.type
                    }
                )
            }
        }

        composeRule.onNodeWithText("Crear SideQuest").assertIsNotEnabled()
        composeRule.onNodeWithText("Nombre").performTextInput("Docker Mastery")
        composeRule.onNodeWithText("Certificación").tapInSheet()
        composeRule.onNodeWithText("Crear SideQuest").assertIsEnabled().tapInSheet()

        assertEquals("Docker Mastery", createdTitle)
        assertEquals(QuestType.CERTIFICATION, createdType)
    }

    @Test
    fun themePickerSheet_displaysDiverseThemesAndSelectsTheme() {
        var chosen: AppThemeId? = null

        composeRule.setContent {
            SideQuestsTheme {
                ThemePickerSheet(
                    selectedTheme = AppThemeId.OBSIDIAN_INDIGO,
                    onSelectTheme = { chosen = it },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithText("Espresso").assertIsDisplayed()
        composeRule.onNodeWithText("Latte Arena").assertIsDisplayed()
        composeRule.onNodeWithText("Pastel Lavanda").assertIsDisplayed()
        composeRule.onNodeWithText("Pastel Matcha").tapInSheet()

        assertEquals(AppThemeId.PASTEL_MATCHA, chosen)
    }

    @Test
    fun homeScreen_energyChipAndStreak_workCorrectly() {
        var chosenEnergy: EnergyLevel? = null
        val project = sampleProject()

        composeRule.setContent {
            SideQuestsTheme {
                HomeScreen(
                    state = SideQuestsUiState(
                        activeQuests = listOf(project),
                        filteredHomeQuests = listOf(project),
                        weeklyRescuedMinutes = 45,
                        currentStreakDays = 4
                    ),
                    onSelectGap = {},
                    onSelectEnergy = { chosenEnergy = it },
                    onPickRandom = {},
                    onQuickLog = { _, _ -> },
                    onStartTimer = {},
                    onToggleTimerPause = {},
                    onStopAndSaveTimer = {},
                    onDiscardTimer = {},
                    onQuestClick = {},
                    onSeedSamples = {},
                    onOpenAddSheet = {}
                )
            }
        }

        composeRule.onNodeWithText("Esta semana rescataste 45m").assertIsDisplayed()
        composeRule.onNodeWithText("4d racha").assertIsDisplayed()
        composeRule.onNodeWithText("Deep Work").performClick()
        assertEquals(EnergyLevel.HIGH, chosenEnergy)
    }

    @Test
    fun progressScreen_displaysMotivationAverageAndRecentScores() {
        composeRule.setContent {
            SideQuestsTheme {
                ProgressScreen(
                    state = SideQuestsUiState(
                        weeklyRescuedMinutes = 60,
                        todayRescuedMinutes = 20,
                        overallAverageMotivation = 8.5f,
                        recentMotivations = listOf(9, 8)
                    ),
                    onExportBackup = {},
                    onImportBackup = {}
                )
            }
        }

        composeRule.onNodeWithText("Motivación").assertIsDisplayed()
        composeRule.onNodeWithText("9/10").assertIsDisplayed()
        composeRule.onNodeWithText("8/10").assertIsDisplayed()
    }

    @Test
    fun questDetailSheet_displaysSubTasksAndRecentLogs() {
        var addedSubTask = ""
        var deletedLogId: Long? = null
        val item = sampleProject().copy(
            subTasks = listOf(SubTaskEntity(id = 10L, questId = 1L, title = "Subir a GitHub", isDone = false)),
            recentLogs = listOf(SessionLogEntity(id = 20L, questId = 1L, minutes = 15))
        )

        composeRule.setContent {
            SideQuestsTheme {
                QuestDetailSheet(
                    item = item,
                    onDismiss = {},
                    onSave = {},
                    onSetArchived = {},
                    onIncrementModule = {},
                    onAddSubTask = { addedSubTask = it },
                    onToggleSubTask = {},
                    onDeleteSubTask = {},
                    onDeleteLog = { deletedLogId = it },
                    onDelete = {}
                )
            }
        }

        composeRule.onNodeWithText("Mini-checklist").assertIsDisplayed()
        composeRule.onNodeWithText("Subir a GitHub").assertIsDisplayed()
        composeRule.onNodeWithText("Últimas sesiones").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Borrar sesión").tapInSheet()
        assertEquals(20L, deletedLogId)
    }

    @Test
    fun glassSegmentedTabs_selectsTabOnClick() {
        var selectedIdx = 0
        val tabs = listOf("Hoy", "Quests", "Progreso")

        composeRule.setContent {
            SideQuestsTheme {
                GlassSegmentedTabs(
                    items = tabs,
                    selectedIndex = selectedIdx,
                    labelProvider = { it },
                    onSelect = { idx, _ -> selectedIdx = idx }
                )
            }
        }

        composeRule.onNodeWithText("Progreso").assertIsDisplayed().performClick()
        assertEquals(2, selectedIdx)
    }
}
