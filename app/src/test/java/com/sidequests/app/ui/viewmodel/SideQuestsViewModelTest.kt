package com.sidequests.app.ui.viewmodel

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sidequests.app.data.model.NewQuestForm
import com.sidequests.app.data.model.QuestEditForm
import com.sidequests.app.data.model.QuestEntity
import com.sidequests.app.testing.AppHarness
import com.sidequests.app.testing.eventually
import com.sidequests.core.backup.BackupCodec
import com.sidequests.core.backup.BackupDocument
import com.sidequests.core.backup.BackupLog
import com.sidequests.core.backup.BackupQuest
import com.sidequests.core.backup.BackupSummary
import com.sidequests.core.quest.EnergyLevel
import com.sidequests.core.quest.QuestType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Collections

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class SideQuestsViewModelTest {

    private lateinit var app: AppHarness
    private val vm get() = app.viewModel
    private val events = Collections.synchronizedList(mutableListOf<UiEvent>())
    private val collectors = mutableListOf<Job>()

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        app = AppHarness()
        val scope = CoroutineScope(Dispatchers.Main)
        collectors += scope.launch { vm.events.collect { events += it } }
        collectors += scope.launch { vm.uiState.collect { } }
    }

    @After
    fun tearDown() {
        collectors.forEach { it.cancel() }
        app.timerManager.discard()
        app.close()
        Dispatchers.resetMain()
    }

    private suspend fun awaitEvent(message: String): UiEvent = eventually { events.firstOrNull { it.message == message } }

    private suspend fun awaitEventStartingWith(prefix: String): UiEvent =
        eventually { events.firstOrNull { it.message.startsWith(prefix) } }

    private suspend fun insert(title: String, type: QuestType = QuestType.PROJECT, minutes: Int = 15) =
        app.repository.insertQuest(QuestEntity(title = title, type = type, estimatedMinutes = minutes))

    private suspend fun questNamed(title: String) =
        eventually { vm.uiState.value.activeQuests.firstOrNull { it.quest.title == title } }

    @Test
    fun `quick log adds minutes and offers to undo`() = runBlocking<Unit> {
        insert("AWS")
        val quest = questNamed("AWS").quest

        vm.quickLog(quest, 15)

        val event = awaitEvent("+15 min en AWS")
        assertEquals(15, eventually { vm.uiState.value.todayRescuedMinutes.takeIf { it > 0 } })
        vm.undoLog(event.undoLogId!!)
        awaitEvent("Registro deshecho")
        assertTrue(app.repository.observeAllLogs().first().isEmpty())
        assertTrue(app.widgetRefreshes >= 2)
    }

    @Test
    fun `creating a quest with a blank title does nothing`() = runBlocking<Unit> {
        vm.createQuest(form(title = "   "))
        vm.createQuest(form(title = "Docker"))
        val created = questNamed("Docker")
        assertEquals(1, vm.uiState.value.activeQuests.size)
        assertEquals(created.quest.createdAtMillis, app.clock.millis())
    }

    @Test
    fun `editing a quest goes through the domain rules`() = runBlocking<Unit> {
        insert("Leer", QuestType.HABIT)
        val quest = questNamed("Leer").quest

        vm.editQuest(quest, QuestEditForm("Leer más", "", 20, EnergyLevel.LOW, goalText = "9", isPinned = true))

        val edited = questNamed("Leer más").quest
        assertEquals(7, edited.weeklyGoalDays)
        assertTrue(edited.isPinned)
    }

    @Test
    fun `archiving moves the quest out of the active list`() = runBlocking<Unit> {
        insert("Vieja")
        vm.setArchived(questNamed("Vieja").quest, archived = true)
        eventually { vm.uiState.value.archivedQuests.firstOrNull { it.quest.title == "Vieja" } }
        assertTrue(vm.uiState.value.activeQuests.isEmpty())
    }

    @Test
    fun `module steps stay within the total`() = runBlocking<Unit> {
        app.repository.insertQuest(
            QuestEntity(title = "Cert", type = QuestType.CERTIFICATION, totalModules = 3, completedModules = 2)
        )
        vm.incrementModule(questNamed("Cert").quest, +5)
        eventually { questNamed("Cert").quest.completedModules.takeIf { it == 3 } }
        vm.incrementModule(questNamed("Cert").quest, -9)
        val reachedZero = eventually { questNamed("Cert").quest.completedModules.takeIf { it == 0 } }
        assertEquals(0, reachedZero)
    }

    @Test
    fun `filters toggle and random pick only picks a matching quest`() = runBlocking<Unit> {
        insert("Corta", minutes = 10)
        insert("Larga", minutes = 60)
        questNamed("Larga")

        vm.selectGap(15)
        eventually { vm.uiState.value.filteredHomeQuests.map { it.quest.title }.takeIf { it == listOf("Corta") } }
        vm.pickRandomForGap()
        awaitEvent("Sugerida: Corta")
        assertEquals(questNamed("Corta").quest.id, vm.uiState.value.pickedQuestId)

        vm.selectGap(15)
        eventually { vm.uiState.value.filteredHomeQuests.size.takeIf { it == 2 } }
        assertNull(vm.uiState.value.pickedQuestId)
    }

    @Test
    fun `random pick with nothing matching says so`() = runBlocking<Unit> {
        vm.pickRandomForGap()
        awaitEvent("No hay SideQuests para ese filtro")
        Unit
    }

    @Test
    fun `seeding twice tells the user the samples were already there`() = runBlocking<Unit> {
        vm.seedSamples()
        awaitEvent("Ejemplos añadidos")
        vm.seedSamples()
        awaitEvent("Los ejemplos ya estaban")
        assertEquals(3, app.repository.getActiveQuestsOnce().size)
    }

    @Test
    fun `export writes the backup to the chosen file`() = runBlocking<Unit> {
        insert("AWS")
        vm.exportBackup("content://backup.json")
        awaitEvent("Copia de seguridad exportada")
        assertTrue(app.files.files.getValue("content://backup.json").contains("\"AWS\""))
    }

    @Test
    fun `an invalid backup is refused and nothing changes`() = runBlocking<Unit> {
        insert("Mía")
        app.files.files["content://bad.json"] = "{ not json"

        vm.requestImport("content://bad.json")

        awaitEventStartingWith("No se importó nada. El archivo no es un JSON")
        assertNull(vm.pendingImport.value)
        assertEquals(listOf("Mía"), app.repository.getActiveQuestsOnce().map { it.title })
    }

    @Test
    fun `a backup with broken references lists the problems`() = runBlocking<Unit> {
        val broken = BackupDocument(
            quests = emptyList(),
            logs = listOf(BackupLog(id = 1, questId = 9, minutes = 5, timestampMillis = 1))
        )
        app.files.files["content://broken.json"] = BackupCodec.encode(broken)

        vm.requestImport("content://broken.json")

        awaitEvent("No se importó nada. Sesión 1 apunta a una quest que no está en la copia (9)")
        Unit
    }

    @Test
    fun `a valid backup waits for confirmation before replacing data`() = runBlocking<Unit> {
        insert("Mía")
        app.files.files["content://ok.json"] = BackupCodec.encode(sampleBackup())

        vm.requestImport("content://ok.json")

        val pending = eventually { vm.pendingImport.value }
        assertEquals(BackupSummary(quests = 1, sessions = 1, subTasks = 0), pending.summary)
        assertEquals(listOf("Mía"), app.repository.getActiveQuestsOnce().map { it.title })

        vm.confirmImport()

        awaitEvent("Importadas 1 SideQuests")
        assertNull(vm.pendingImport.value)
        assertEquals(listOf("Restaurada"), app.repository.getActiveQuestsOnce().map { it.title })
    }

    @Test
    fun `cancelling an import keeps the data`() = runBlocking<Unit> {
        insert("Mía")
        app.files.files["content://ok.json"] = BackupCodec.encode(sampleBackup())
        vm.requestImport("content://ok.json")
        eventually { vm.pendingImport.value }

        vm.cancelImport()

        assertNull(vm.pendingImport.value)
        assertEquals(listOf("Mía"), app.repository.getActiveQuestsOnce().map { it.title })
    }

    @Test
    fun `a missing file is reported`() = runBlocking<Unit> {
        vm.requestImport("content://missing.json")
        awaitEvent("No se pudo leer el archivo")
        Unit
    }

    @Test
    fun `stopping the timer asks for motivation and next step`() = runBlocking<Unit> {
        insert("AWS")
        val quest = questNamed("AWS").quest
        vm.startTimer(quest)
        eventually { vm.uiState.value.activeTimer }
        app.clock.advanceSeconds(20 * 60)

        vm.stopAndSaveTimer()

        val prompt = eventually { vm.postTimerPrompt.value }
        assertEquals(20, prompt.savedMinutes)
        vm.savePostTimerFeedback(prompt.quest, prompt.logId, motivation = 12, nextStep = "  VPC  ")
        awaitEvent("Sesión guardada")
        assertNull(vm.postTimerPrompt.value)
        assertEquals(10, app.repository.observeAllLogs().first().single().motivation)
        assertEquals("VPC", app.repository.getQuestById(quest.id)!!.nextStep)
    }

    @Test
    fun `feedback on a habit never sets a next step`() = runBlocking<Unit> {
        insert("Leer", QuestType.HABIT)
        val quest = questNamed("Leer").quest
        vm.savePostTimerFeedback(quest, logId = null, motivation = 5, nextStep = "algo")
        awaitEvent("Sesión guardada")
        assertEquals("", app.repository.getQuestById(quest.id)!!.nextStep)
    }

    @Test
    fun `discarding the timer logs nothing`() = runBlocking<Unit> {
        insert("AWS")
        vm.startTimer(questNamed("AWS").quest)
        eventually { vm.uiState.value.activeTimer }
        vm.discardTimer()
        awaitEvent("Sesión descartada")
        assertNull(vm.uiState.value.activeTimer)
        assertTrue(app.repository.observeAllLogs().first().isEmpty())
    }

    @Test
    fun `daily goal and theme go to the preferences`() = runBlocking<Unit> {
        vm.setDailyGoalMinutes(1_000)
        assertEquals(480, eventually { vm.uiState.value.dailyGoalMinutes.takeIf { it == 480 } })
        vm.selectTheme(com.sidequests.app.ui.theme.AppThemeId.PASTEL_MATCHA)
        assertEquals(com.sidequests.app.ui.theme.AppThemeId.PASTEL_MATCHA, vm.selectedTheme.value)
    }

    @Test
    fun `import problem message shows the first three problems`() {
        assertEquals(
            "No se importó nada. a; b; c (y 2 más)",
            SideQuestsViewModel.importProblemMessage(listOf("a", "b", "c", "d", "e"))
        )
        assertEquals("No se importó nada. a", SideQuestsViewModel.importProblemMessage(listOf("a")))
    }

    private fun form(title: String) = NewQuestForm(
        title = title, type = QuestType.PROJECT, category = "", nextStep = "", estimatedMinutes = 15,
        energyLevel = EnergyLevel.MEDIUM, weeklyGoalMinutes = 60, weeklyGoalDays = 3, totalModules = 0, examDaysFromNow = null
    )

    private fun sampleBackup() = BackupDocument(
        exportedAtMillis = 1,
        quests = listOf(BackupQuest(id = 5, title = "Restaurada", type = QuestType.PROJECT, createdAtMillis = 1)),
        logs = listOf(BackupLog(id = 1, questId = 5, minutes = 30, timestampMillis = 2))
    )
}
