package com.sidequests.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sidequests.app.SideQuestsApp
import com.sidequests.app.data.model.EnergyLevel
import com.sidequests.app.data.model.QuestEntity
import com.sidequests.app.data.model.QuestType
import com.sidequests.app.data.model.QuestWithStats
import com.sidequests.app.data.model.SessionLogEntity
import com.sidequests.app.data.model.SubTaskEntity
import com.sidequests.app.timer.ActiveTimerState
import com.sidequests.app.ui.theme.AppThemeId
import com.sidequests.app.widget.SideQuestsWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

data class DailyBarPoint(
    val label: String,
    val minutes: Int
)

data class CategoryXp(
    val category: String,
    val xp: Int,
    val level: Int,
    val progressToNext: Float
)

data class UiEvent(
    val message: String,
    val undoLogId: Long? = null
)

data class PostTimerPrompt(
    val quest: QuestEntity,
    val savedMinutes: Int,
    val logId: Long?
)

data class SideQuestsUiState(
    val activeQuests: List<QuestWithStats> = emptyList(),
    val filteredHomeQuests: List<QuestWithStats> = emptyList(),
    val archivedQuests: List<QuestWithStats> = emptyList(),
    val selectedGapMinutes: Int? = null,
    val selectedEnergy: EnergyLevel? = null,
    val pickedQuestId: Long? = null,
    val weeklyRescuedMinutes: Int = 0,
    val todayRescuedMinutes: Int = 0,
    val dailyGoalMinutes: Int = 45,
    val currentStreakDays: Int = 0,
    val overallAverageMotivation: Float? = null,
    val recentMotivations: List<Int> = emptyList(),
    val last7DaysChart: List<DailyBarPoint> = emptyList(),
    val categoryXp: List<CategoryXp> = emptyList(),
    val activeTimer: ActiveTimerState? = null
)

class SideQuestsViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SideQuestsApp
    private val repository = app.repository
    private val timerManager = app.timerManager
    private val themePreferences = app.themePreferences

    val selectedTheme: StateFlow<AppThemeId> = themePreferences.selectedTheme

    private val selectedGapMinutes = MutableStateFlow<Int?>(null)
    private val selectedEnergy = MutableStateFlow<EnergyLevel?>(null)
    private val pickedQuestId = MutableStateFlow<Long?>(null)

    private val _postTimerPrompt = MutableStateFlow<PostTimerPrompt?>(null)
    val postTimerPrompt: StateFlow<PostTimerPrompt?> = _postTimerPrompt.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>()
    val events = _events.asSharedFlow()

    private val filterState = combine(
        selectedGapMinutes,
        selectedEnergy,
        pickedQuestId,
        themePreferences.dailyGoalMinutes
    ) { gap, energy, picked, goal ->
        FilterAndGoal(gap, energy, picked, goal)
    }

    val uiState: StateFlow<SideQuestsUiState> = combine(
        repository.observeQuestsWithStats(),
        repository.observeAllLogs(),
        filterState,
        timerManager.state
    ) { quests, logs, fg, timer ->
        val active = quests.filter { !it.quest.isArchived }
        val archived = quests.filter { it.quest.isArchived }

        val filtered = active.filter { item ->
            val matchesGap = fg.gap == null || item.quest.estimatedMinutes <= fg.gap
            val matchesEnergy = fg.energy == null || item.quest.energyLevel == fg.energy
            matchesGap && matchesEnergy
        }

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val dayLabels = listOf("L", "M", "X", "J", "V", "S", "D")
        val last7Days = (6L downTo 0L).map { offset ->
            val date = today.minusDays(offset)
            val mins = logs.filter {
                Instant.ofEpochMilli(it.timestampMillis).atZone(zone).toLocalDate() == date
            }.sumOf { it.minutes }
            val label = dayLabels[(date.dayOfWeek.value - 1).coerceIn(0, 6)]
            DailyBarPoint(label = label, minutes = mins)
        }

        val weeklyMinutes = active.sumOf { it.weekMinutes } + archived.sumOf { it.weekMinutes }
        val todayMinutes = active.sumOf { it.todayMinutes } + archived.sumOf { it.todayMinutes }

        val questMap = quests.associateBy { it.quest.id }
        val xpByCat = logs.groupBy { questMap[it.questId]?.quest?.category ?: "General" }
            .map { (cat, catLogs) ->
                val totalXp = catLogs.sumOf { it.minutes + 10 }
                val level = (totalXp / 120) + 1
                val progress = (totalXp % 120) / 120f
                CategoryXp(
                    category = cat,
                    xp = totalXp,
                    level = level,
                    progressToNext = progress
                )
            }
            .sortedByDescending { it.xp }

        val ratedMotivations = logs.mapNotNull { it.motivation }
        val overallAvgMotivation = if (ratedMotivations.isNotEmpty()) {
            ratedMotivations.average().toFloat()
        } else {
            null
        }

        SideQuestsUiState(
            activeQuests = active,
            filteredHomeQuests = filtered,
            archivedQuests = archived,
            selectedGapMinutes = fg.gap,
            selectedEnergy = fg.energy,
            pickedQuestId = fg.picked,
            weeklyRescuedMinutes = weeklyMinutes,
            todayRescuedMinutes = todayMinutes,
            dailyGoalMinutes = fg.dailyGoalMinutes,
            currentStreakDays = computeStreakDays(logs, today, zone),
            overallAverageMotivation = overallAvgMotivation,
            recentMotivations = ratedMotivations.take(8),
            last7DaysChart = last7Days,
            categoryXp = xpByCat,
            activeTimer = timer
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SideQuestsUiState()
    )

    fun selectTheme(themeId: AppThemeId) {
        themePreferences.setTheme(themeId)
    }

    fun setDailyGoalMinutes(minutes: Int) {
        themePreferences.setDailyGoalMinutes(minutes)
    }

    fun selectGap(minutes: Int?) {
        selectedGapMinutes.value = if (selectedGapMinutes.value == minutes) null else minutes
        pickedQuestId.value = null
    }

    fun selectEnergy(energy: EnergyLevel?) {
        selectedEnergy.value = if (selectedEnergy.value == energy) null else energy
        pickedQuestId.value = null
    }

    fun pickRandomForGap() {
        val candidates = uiState.value.filteredHomeQuests
        if (candidates.isEmpty()) {
            viewModelScope.launch { _events.emit(UiEvent("No hay SideQuests para ese filtro")) }
            return
        }
        val chosen = candidates.random()
        pickedQuestId.value = chosen.quest.id
        viewModelScope.launch {
            _events.emit(UiEvent("Sugerida: ${chosen.quest.title}"))
        }
    }

    fun quickLog(quest: QuestEntity, minutes: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val logId = repository.logSession(quest.id, minutes)
            SideQuestsWidget.refreshAll(app)
            _events.emit(UiEvent("+$minutes min en ${quest.title}", undoLogId = logId))
        }
    }

    fun undoLog(logId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteLog(logId)
            SideQuestsWidget.refreshAll(app)
            _events.emit(UiEvent("Registro deshecho"))
        }
    }

    fun deleteLog(logId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteLog(logId)
            SideQuestsWidget.refreshAll(app)
        }
    }

    fun startTimer(quest: QuestEntity) {
        timerManager.start(quest.id, quest.title)
    }

    fun toggleTimerPause() {
        timerManager.togglePause()
    }

    fun stopAndSaveTimer() {
        val current = timerManager.state.value ?: return
        val savedMinutes = (current.elapsedSeconds / 60.0).roundToInt().coerceAtLeast(1)
        timerManager.stopAndSave { logId ->
            val quest = repository.getQuestById(current.questId)
            if (quest != null) {
                _postTimerPrompt.value = PostTimerPrompt(
                    quest = quest,
                    savedMinutes = savedMinutes,
                    logId = logId
                )
            } else {
                _events.emit(UiEvent("Sesión guardada (+${savedMinutes}m)", undoLogId = logId))
            }
        }
    }

    fun savePostTimerFeedback(
        quest: QuestEntity,
        logId: Long?,
        motivation: Int?,
        nextStep: String
    ) {
        _postTimerPrompt.value = null
        viewModelScope.launch(Dispatchers.IO) {
            if (logId != null && motivation != null) {
                repository.updateLogMotivation(logId, motivation)
            }
            if (quest.type != QuestType.HABIT) {
                repository.updateQuest(quest.copy(nextStep = nextStep.trim()))
                SideQuestsWidget.refreshAll(app)
            }
            _events.emit(UiEvent("Sesión guardada"))
        }
    }

    fun dismissPostTimerPrompt() {
        _postTimerPrompt.value = null
    }

    fun discardTimer() {
        timerManager.discard()
        viewModelScope.launch { _events.emit(UiEvent("Sesión descartada")) }
    }

    fun createQuest(
        title: String,
        type: QuestType,
        category: String,
        nextStep: String,
        estimatedMinutes: Int,
        energyLevel: EnergyLevel,
        weeklyGoalMinutes: Int,
        weeklyGoalDays: Int,
        totalModules: Int,
        examDaysFromNow: Int?
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return

        viewModelScope.launch(Dispatchers.IO) {
            repository.insertQuest(
                QuestEntity(
                    title = cleanTitle,
                    type = type,
                    category = category.ifBlank { type.label },
                    nextStep = nextStep.trim(),
                    estimatedMinutes = estimatedMinutes,
                    energyLevel = energyLevel,
                    weeklyGoalMinutes = weeklyGoalMinutes,
                    weeklyGoalDays = weeklyGoalDays,
                    totalModules = totalModules,
                    examDateEpochDay = examDaysFromNow?.let {
                        LocalDate.now().plusDays(it.toLong()).toEpochDay()
                    }
                )
            )
            SideQuestsWidget.refreshAll(app)
        }
    }

    fun updateQuest(quest: QuestEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateQuest(quest)
            SideQuestsWidget.refreshAll(app)
        }
    }

    fun incrementModule(quest: QuestEntity, delta: Int) {
        if (quest.totalModules <= 0) return
        val next = (quest.completedModules + delta).coerceIn(0, quest.totalModules)
        updateQuest(quest.copy(completedModules = next))
    }

    fun addSubTask(questId: Long, title: String, orderIndex: Int) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.addSubTask(questId, clean, orderIndex)
        }
    }

    fun toggleSubTask(quest: QuestEntity, subTask: SubTaskEntity, allSubTasks: List<SubTaskEntity>) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.toggleSubTask(subTask)
            val becomingDone = !subTask.isDone
            if (becomingDone && quest.type != QuestType.HABIT) {
                val nextUndone = allSubTasks.firstOrNull { it.id != subTask.id && !it.isDone }
                if (nextUndone != null) {
                    repository.updateQuest(quest.copy(nextStep = nextUndone.title))
                    SideQuestsWidget.refreshAll(app)
                }
            }
        }
    }

    fun deleteSubTask(subTask: SubTaskEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteSubTask(subTask)
        }
    }

    fun deleteQuest(quest: QuestEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteQuest(quest)
            SideQuestsWidget.refreshAll(app)
        }
    }

    fun seedSamples() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.seedSampleQuests()
            SideQuestsWidget.refreshAll(app)
            _events.emit(UiEvent("Ejemplos añadidos"))
        }
    }

    fun exportBackup(onResult: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val json = repository.exportBackupJson()
            onResult(json)
            _events.emit(UiEvent("Copia de seguridad exportada"))
        }
    }

    fun importBackup(rawJson: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = repository.importBackupJson(rawJson)
            result.onSuccess { count ->
                SideQuestsWidget.refreshAll(app)
                _events.emit(UiEvent("Importadas $count SideQuests"))
            }.onFailure {
                _events.emit(UiEvent("Archivo JSON no válido"))
            }
        }
    }

    private data class FilterAndGoal(
        val gap: Int?,
        val energy: EnergyLevel?,
        val picked: Long?,
        val dailyGoalMinutes: Int
    )

    companion object {
        fun computeStreakDays(
            logs: List<SessionLogEntity>,
            today: LocalDate,
            zone: ZoneId
        ): Int {
            if (logs.isEmpty()) return 0
            val activeDates = logs
                .map { Instant.ofEpochMilli(it.timestampMillis).atZone(zone).toLocalDate() }
                .toSet()

            var cursor = when {
                today in activeDates -> today
                today.minusDays(1) in activeDates -> today.minusDays(1)
                else -> return 0
            }

            var streak = 0
            while (cursor in activeDates) {
                streak++
                cursor = cursor.minusDays(1)
            }
            return streak
        }
    }
}
