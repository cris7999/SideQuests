package com.sidequests.app.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sidequests.app.data.model.QuestEntity
import com.sidequests.app.testing.AppHarness
import com.sidequests.app.testing.tapInSheet
import com.sidequests.app.ui.theme.SideQuestsTheme
import com.sidequests.core.backup.BackupCodec
import com.sidequests.core.backup.BackupDocument
import com.sidequests.core.backup.BackupLog
import com.sidequests.core.backup.BackupQuest
import com.sidequests.core.backup.BackupSubTask
import com.sidequests.core.quest.QuestType
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Functional tests: the real screens, view model, repository and Room database, driven the way
 * a person uses the app. Only Android services (files, notification, widget) are replaced.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class SideQuestsAppFlowTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: AppHarness

    @Before
    fun setup() {
        app = AppHarness()
    }

    @After
    fun tearDown() {
        app.timerManager.discard()
        app.close()
    }

    private fun launch() {
        composeRule.setContent {
            SideQuestsTheme {
                SideQuestsRoot(viewModel = app.viewModel)
            }
        }
    }

    private fun waitForText(text: String, substring: Boolean = false) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForNoText(text: String) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty()
        }
    }

    private fun text(text: String): SemanticsNodeInteraction = composeRule.onAllNodesWithText(text).onFirst()

    private fun insertQuest(title: String, type: QuestType = QuestType.PROJECT) = runBlocking {
        app.repository.insertQuest(QuestEntity(title = title, type = type, createdAtMillis = app.clock.millis()))
    }

    @Test
    fun emptyHome_loadsTheSampleQuests() {
        launch()

        composeRule.onNodeWithText("Cargar ejemplos").performClick()

        waitForText("AWS Solutions Architect")
        waitForText("App SideQuests")
        waitForText("Leer 10 páginas técnicas")
    }

    @Test
    fun creatingAQuest_showsItOnHome() {
        launch()

        composeRule.onNodeWithContentDescription("Nueva SideQuest").performClick()
        composeRule.onNode(hasSetTextAction() and hasText("Nombre")).performTextInput("Docker Mastery")
        composeRule.onNodeWithText("Crear SideQuest").tapInSheet()

        composeRule.waitUntil(5_000) {
            runBlocking { app.repository.getActiveQuestsOnce().map { it.title } } == listOf("Docker Mastery")
        }
        waitForNoText("Crear SideQuest")
        waitForText("Docker Mastery")
    }

    @Test
    fun quickLog_canBeUndoneFromTheSnackbar() {
        insertQuest("Kotlin")
        launch()
        waitForText("Kotlin")

        text("+15m").performClick()

        waitForText("+15 min en Kotlin")
        composeRule.onNodeWithText("Deshacer").performClick()
        waitForText("Registro deshecho")
        assertTrue(runBlocking { app.db.questDao().getAllLogsOnce().isEmpty() })
    }

    // A habit, so the dialog has no text field: under Robolectric a text field inside a dialog keeps
    // Compose from going idle. Saving the next step is covered in SideQuestsViewModelTest.
    @Test
    fun timer_stopAsksForMotivation() {
        insertQuest("Leer", QuestType.HABIT)
        launch()
        waitForText("Leer")

        composeRule.onAllNodesWithContentDescription("Iniciar timer").onFirst().performClick()
        composeRule.waitUntil(5_000) { app.timerManager.state.value != null }
        app.clock.advanceSeconds(25 * 60)
        composeRule.onNodeWithContentDescription("Guardar sesión").performClick()

        waitForText("Sesión guardada (+25m)")
        waitForText("Motivación (0–10)")
        composeRule.onNodeWithText("Guardar").performClick()

        waitForNoText("Sesión guardada (+25m)")
        val log = runBlocking { app.db.questDao().getAllLogsOnce().single() }
        assertEquals(25, log.minutes)
        assertEquals(7, log.motivation)
    }

    @Test
    fun editingAQuest_fromItsDetailSheet() {
        insertQuest("Borrador")
        launch()
        waitForText("Borrador")

        text("Borrador").performClick()
        waitForText("Guardar cambios")
        composeRule.onNode(hasSetTextAction() and hasText("Borrador")).performTextClearance()
        composeRule.onNode(hasSetTextAction() and hasText("Título")).performTextInput("Definitivo")
        composeRule.onNodeWithText("Guardar cambios").tapInSheet()

        composeRule.waitUntil(5_000) {
            runBlocking { app.repository.getActiveQuestsOnce().map { it.title } } == listOf("Definitivo")
        }
        waitForNoText("Guardar cambios")
        waitForText("Definitivo")
    }

    @Test
    fun importingABackup_asksBeforeReplacingAndCanBeCancelled() {
        insertQuest("Mía")
        app.files.files["content://backup"] = BackupCodec.encode(backup())
        launch()
        waitForText("Mía")

        app.viewModel.requestImport("content://backup")

        waitForText("¿Reemplazar todos tus datos?")
        composeRule.onNodeWithText("1 SideQuests, 2 sesiones y 1 subtareas", substring = true).assertExists()
        composeRule.onNodeWithText("Cancelar").performClick()
        waitForNoText("¿Reemplazar todos tus datos?")
        assertEquals(listOf("Mía"), runBlocking { app.repository.getActiveQuestsOnce().map { it.title } })

        app.viewModel.requestImport("content://backup")
        waitForText("¿Reemplazar todos tus datos?")
        composeRule.onNodeWithText("Reemplazar").performClick()

        waitForText("Restaurada")
        waitForNoText("Mía")
    }

    @Test
    fun importingABrokenBackup_explainsWhyAndKeepsTheData() {
        insertQuest("Mía")
        app.files.files["content://broken"] = "{ roto"
        launch()
        waitForText("Mía")

        app.viewModel.requestImport("content://broken")

        waitForText("No se importó nada", substring = true)
        composeRule.onNodeWithText("Mía").assertIsDisplayed()
    }

    @Test
    fun dailyGoal_canBeChangedFromHome() {
        insertQuest("Kotlin")
        launch()
        waitForText("Hoy: 0m / 45m")

        composeRule.onNodeWithText("Hoy: 0m / 45m").performClick()
        composeRule.onNodeWithText("1h 30m").performClick()

        waitForText("Hoy: 0m / 90m")
        assertEquals(90, app.preferences.dailyGoalMinutes.value)
    }

    private fun backup() = BackupDocument(
        exportedAtMillis = 1,
        quests = listOf(BackupQuest(id = 5, title = "Restaurada", type = QuestType.PROJECT, createdAtMillis = 1)),
        logs = listOf(
            BackupLog(id = 1, questId = 5, minutes = 30, timestampMillis = 2),
            BackupLog(id = 2, questId = 5, minutes = 10, timestampMillis = 3)
        ),
        subTasks = listOf(BackupSubTask(id = 1, questId = 5, title = "Paso"))
    )
}
