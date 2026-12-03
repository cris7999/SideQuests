package com.sidequests.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sidequests.app.SideQuestsApp
import com.sidequests.app.data.model.EnergyLevel
import com.sidequests.app.data.model.QuestEntity
import com.sidequests.app.data.model.QuestType
import com.sidequests.app.data.model.QuestWithStats
import com.sidequests.app.timer.ActiveTimerState
import com.sidequests.app.ui.theme.AppThemeId
import com.sidequests.app.widget.SideQuestsWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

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

    fun selectTheme(themeId: AppThemeId) {
        themePreferences.setTheme(themeId)
    }

    private val selectedGapMinutes = MutableStateFlow<Int?>(null)
    private val selectedEnergy = MutableStateFlow<EnergyLevel?>(null)
    private val pickedQuestId = MutableStateFlow<Long?>(null)

    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    private val filterState = combine(
        selectedGapMinutes,
        selectedEnergy,
        pickedQuestId
    ) { gap, energy, picked ->
        Triple(gap, energy, picked)
    }

    val uiState: StateFlow<SideQuestsUiState> = combine(
        repository.observeQuestsWithStats(),
        repository.observeAllLogs(),
        filterState,
        timerManager.state
    ) { quests, logs, (gap, energy, picked), timer ->
        val active = quests.filter { !it.quest.isArchived }
        val archived = quests.filter { it.quest.isArchived }

        val filtered = active.filter { item ->
            val matchesGap = gap == null || item.quest.estimatedMinutes <= gap
            val matchesEnergy = energy == null || item.quest.energyLevel == energy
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

        SideQuestsUiState(
            activeQuests = active,
            filteredHomeQuests = filtered,
            archivedQuests = archived,
            selectedGapMinutes = gap,
            selectedEnergy = energy,
            pickedQuestId = picked,
            weeklyRescuedMinutes = weeklyMinutes,
            todayRescuedMinutes = todayMinutes,
            last7DaysChart = last7Days,
            categoryXp = xpByCat,
            activeTimer = timer
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SideQuestsUiState()
    )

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
            viewModelScope.launch { _events.emit("No hay SideQuests para ese filtro") }
            return
        }
        val chosen = candidates.random()
        pickedQuestId.value = chosen.quest.id
        viewModelScope.launch {
            _events.emit("Sugerida: ${chosen.quest.title}")
        }
    }

    fun quickLog(quest: QuestEntity, minutes: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.logSession(quest.id, minutes)
            SideQuestsWidget.refreshAll(app)
            _events.emit("+$minutes min en ${quest.title}")
        }
    }

    fun startTimer(quest: QuestEntity) {
        timerManager.start(quest.id, quest.title)
    }

    fun toggleTimerPause() {
        timerManager.togglePause()
    }

    fun stopAndSaveTimer() {
        timerManager.stopAndSave()
        viewModelScope.launch { _events.emit("Sesión guardada") }
    }

    fun discardTimer() {
        timerManager.discard()
        viewModelScope.launch { _events.emit("Sesión descartada") }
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
            _events.emit("Ejemplos añadidos")
        }
    }

    fun exportBackup(onResult: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val json = repository.exportBackupJson()
            onResult(json)
        }
    }

    fun importBackup(rawJson: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = repository.importBackupJson(rawJson)
            result.onSuccess { count ->
                SideQuestsWidget.refreshAll(app)
                _events.emit("Importadas $count SideQuests")
            }.onFailure {
                _events.emit("Archivo JSON no válido")
            }
        }
    }
}
