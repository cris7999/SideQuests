package com.sidequests.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sidequests.app.data.model.QuestEntity
import com.sidequests.app.data.model.QuestType
import com.sidequests.app.data.model.QuestWithStats
import com.sidequests.app.ui.components.QuestCard
import com.sidequests.app.ui.viewmodel.SideQuestsUiState

private enum class QuestFilter(val label: String) {
    ALL("Todas"),
    PROJECTS("Proyectos"),
    CERTIFICATIONS("Certificaciones"),
    HABITS("Hábitos"),
    ARCHIVED("Archivadas")
}

@Composable
fun QuestsScreen(
    state: SideQuestsUiState,
    onQuickLog: (QuestEntity, Int) -> Unit,
    onStartTimer: (QuestEntity) -> Unit,
    onQuestClick: (QuestWithStats) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(QuestFilter.ALL) }

    val displayed = remember(state.activeQuests, state.archivedQuests, selectedFilter) {
        when (selectedFilter) {
            QuestFilter.ALL -> state.activeQuests
            QuestFilter.PROJECTS -> state.activeQuests.filter { it.quest.type == QuestType.PROJECT }
            QuestFilter.CERTIFICATIONS -> state.activeQuests.filter { it.quest.type == QuestType.CERTIFICATION }
            QuestFilter.HABITS -> state.activeQuests.filter { it.quest.type == QuestType.HABIT }
            QuestFilter.ARCHIVED -> state.archivedQuests
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Quests",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(QuestFilter.entries) { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter.label) }
                        )
                    }
                }
            }
        }

        if (displayed.isEmpty()) {
            item {
                Text(
                    text = "No hay SideQuests en esta categoría.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
        } else {
            items(displayed, key = { it.quest.id }) { item ->
                QuestCard(
                    item = item,
                    isHighlighted = false,
                    isTimerActiveForThis = state.activeTimer?.questId == item.quest.id,
                    onQuickLog = { mins -> onQuickLog(item.quest, mins) },
                    onStartTimer = { onStartTimer(item.quest) },
                    onClick = { onQuestClick(item) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}
