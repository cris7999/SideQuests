package com.sidequests.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.sidequests.app.SideQuestsApp
import com.sidequests.app.data.backup.BackupFiles
import com.sidequests.app.data.backup.ContentResolverBackupFiles
import com.sidequests.app.data.model.NewQuestForm
import com.sidequests.app.data.model.QuestEditForm
import com.sidequests.app.data.model.QuestEntity
import com.sidequests.app.data.model.SubTaskEntity
import com.sidequests.app.data.model.edited
import com.sidequests.app.data.model.plan
import com.sidequests.app.data.model.toQuest
import com.sidequests.app.data.model.withPlan
import com.sidequests.app.data.repository.QuestRepository
import com.sidequests.app.timer.TimerManager
import com.sidequests.app.ui.theme.AppThemeId
import com.sidequests.app.ui.theme.UserPreferences
import com.sidequests.core.backup.BackupCodec
import com.sidequests.core.backup.BackupDecodeResult
import com.sidequests.core.backup.BackupDocument
import com.sidequests.core.backup.BackupSummary
import com.sidequests.core.quest.EnergyLevel
import com.sidequests.core.quest.HomeFilter
import com.sidequests.core.quest.QuestPlan
import com.sidequests.core.quest.tracksNextStep
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.LocalDate

data class UiEvent(
    val message: String,
    val undoLogId: Long? = null
)

data class PostTimerPrompt(
    val quest: QuestEntity,
    val savedMinutes: Int,
    val logId: Long?
)

/** A checked backup waiting for the user to confirm that it replaces everything. */
data class PendingImport(val summary: BackupSummary, val document: BackupDocument)

class SideQuestsViewModel(
    private val repository: QuestRepository,
    private val timerManager: TimerManager,
    private val preferences: UserPreferences,
    private val backupFiles: BackupFiles,
    private val refreshWidgets: suspend () -> Unit,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    val selectedTheme: StateFlow<AppThemeId> = preferences.selectedTheme

    private val homeFilter = MutableStateFlow(HomeFilter())
    private val pickedQuestId = MutableStateFlow<Long?>(null)

    private val _postTimerPrompt = MutableStateFlow<PostTimerPrompt?>(null)
    val postTimerPrompt: StateFlow<PostTimerPrompt?> = _postTimerPrompt.asStateFlow()

    private val _pendingImport = MutableStateFlow<PendingImport?>(null)
    val pendingImport: StateFlow<PendingImport?> = _pendingImport.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = EVENT_BUFFER)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private val selection = combine(homeFilter, pickedQuestId, preferences.dailyGoalMinutes) { filter, picked, goal ->
        HomeSelection(filter, picked, goal)
    }

    val uiState: StateFlow<SideQuestsUiState> = combine(
        repository.observeQuestsWithStats(),
        repository.observeAllLogs(),
        selection,
        timerManager.state
    ) { quests, logs, selection, timer ->
        buildUiState(quests, logs, selection, timer, clock)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = SideQuestsUiState()
    )

    fun selectTheme(themeId: AppThemeId) = preferences.setTheme(themeId)

    fun setDailyGoalMinutes(minutes: Int) = preferences.setDailyGoalMinutes(minutes)

    fun selectGap(minutes: Int?) {
        homeFilter.value = homeFilter.value.toggleGap(minutes)
        pickedQuestId.value = null
    }

    fun selectEnergy(energy: EnergyLevel?) {
        homeFilter.value = homeFilter.value.toggleEnergy(energy)
        pickedQuestId.value = null
    }

    fun pickRandomForGap() {
        val candidates = uiState.value.filteredHomeQuests
        if (candidates.isEmpty()) {
            emit(UiEvent("No hay SideQuests para ese filtro"))
            return
        }
        val chosen = candidates.random()
        pickedQuestId.value = chosen.quest.id
        emit(UiEvent("Sugerida: ${chosen.quest.title}"))
    }

    fun quickLog(quest: QuestEntity, minutes: Int) = io {
        val logId = repository.logSession(quest.id, minutes)
        refreshWidgets()
        emit(UiEvent("+$minutes min en ${quest.title}", undoLogId = logId))
    }

    fun undoLog(logId: Long) = io {
        repository.deleteLog(logId)
        refreshWidgets()
        emit(UiEvent("Registro deshecho"))
    }

    fun deleteLog(logId: Long) = io {
        repository.deleteLog(logId)
        refreshWidgets()
    }

    fun startTimer(quest: QuestEntity) = timerManager.start(quest.id, quest.title)

    fun toggleTimerPause() = timerManager.togglePause()

    fun stopAndSaveTimer() {
        timerManager.stopAndSave { saved ->
            val quest = withContext(ioDispatcher) { repository.getQuestById(saved.questId) }
            if (quest != null) {
                _postTimerPrompt.value = PostTimerPrompt(quest, saved.minutes, saved.logId)
            } else {
                emit(UiEvent("Sesión guardada (+${saved.minutes}m)", undoLogId = saved.logId))
            }
        }
    }

    fun savePostTimerFeedback(quest: QuestEntity, logId: Long?, motivation: Int?, nextStep: String) {
        _postTimerPrompt.value = null
        io {
            if (logId != null && motivation != null) {
                repository.updateLogMotivation(logId, motivation)
            }
            if (quest.type.tracksNextStep) {
                repository.updateQuest(quest.copy(nextStep = nextStep.trim()))
                refreshWidgets()
            }
            emit(UiEvent("Sesión guardada"))
        }
    }

    fun dismissPostTimerPrompt() {
        _postTimerPrompt.value = null
    }

    fun discardTimer() {
        timerManager.discard()
        emit(UiEvent("Sesión descartada"))
    }

    fun createQuest(form: NewQuestForm) {
        val quest = form.toQuest(LocalDate.now(clock), clock.millis()) ?: return
        io {
            repository.insertQuest(quest)
            refreshWidgets()
        }
    }

    fun editQuest(quest: QuestEntity, form: QuestEditForm) = updateQuest(quest.edited(form))

    fun setArchived(quest: QuestEntity, archived: Boolean) = updateQuest(quest.copy(isArchived = archived))

    fun incrementModule(quest: QuestEntity, delta: Int) {
        val plan = quest.plan as? QuestPlan.Certification ?: return
        val modules = plan.modules ?: return
        updateQuest(quest.withPlan(plan.copy(modules = modules.step(delta))))
    }

    private fun updateQuest(quest: QuestEntity) = io {
        repository.updateQuest(quest)
        refreshWidgets()
    }

    fun addSubTask(questId: Long, title: String, orderIndex: Int) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        io { repository.addSubTask(questId, clean, orderIndex) }
    }

    fun toggleSubTask(subTask: SubTaskEntity) = io {
        repository.toggleSubTask(subTask.id)
        refreshWidgets()
    }

    fun deleteSubTask(subTask: SubTaskEntity) = io { repository.deleteSubTask(subTask) }

    fun deleteQuest(quest: QuestEntity) = io {
        repository.deleteQuest(quest)
        refreshWidgets()
    }

    fun seedSamples() = io {
        val added = repository.seedSampleQuests()
        refreshWidgets()
        emit(UiEvent(if (added > 0) "Ejemplos añadidos" else "Los ejemplos ya estaban"))
    }

    fun exportBackup(location: String) = io {
        val written = backupFiles.write(location, repository.exportBackupJson())
        emit(UiEvent(if (written) "Copia de seguridad exportada" else "No se pudo escribir el archivo"))
    }

    /** Reads and checks the file; nothing is replaced until [confirmImport]. */
    fun requestImport(location: String) = io {
        val raw = backupFiles.read(location)
        if (raw == null) {
            emit(UiEvent("No se pudo leer el archivo"))
            return@io
        }
        when (val result = BackupCodec.decode(raw)) {
            is BackupDecodeResult.Valid -> _pendingImport.value = PendingImport(result.document.summary, result.document)
            is BackupDecodeResult.Invalid -> emit(UiEvent(importProblemMessage(result.problems)))
        }
    }

    fun confirmImport() {
        val pending = _pendingImport.value ?: return
        _pendingImport.value = null
        io {
            repository.restoreBackup(pending.document)
            refreshWidgets()
            emit(UiEvent("Importadas ${pending.summary.quests} SideQuests"))
        }
    }

    fun cancelImport() {
        _pendingImport.value = null
    }

    private fun io(block: suspend () -> Unit) {
        viewModelScope.launch(ioDispatcher) { block() }
    }

    private fun emit(event: UiEvent) {
        _events.tryEmit(event)
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L
        private const val EVENT_BUFFER = 8
        private const val SHOWN_PROBLEMS = 3

        fun importProblemMessage(problems: List<String>): String {
            val shown = problems.take(SHOWN_PROBLEMS).joinToString("; ")
            val more = problems.size - SHOWN_PROBLEMS
            return "No se importó nada. $shown" + if (more > 0) " (y $more más)" else ""
        }

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as SideQuestsApp
                SideQuestsViewModel(
                    repository = app.repository,
                    timerManager = app.timerManager,
                    preferences = app.userPreferences,
                    backupFiles = ContentResolverBackupFiles(app.contentResolver),
                    refreshWidgets = app::refreshWidgets
                )
            }
        }
    }
}
