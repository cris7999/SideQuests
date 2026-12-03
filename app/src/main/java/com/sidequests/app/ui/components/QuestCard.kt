package com.sidequests.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sidequests.app.data.model.QuestType
import com.sidequests.app.data.model.QuestWithStats
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun QuestCard(
    item: QuestWithStats,
    isHighlighted: Boolean,
    isTimerActiveForThis: Boolean,
    onQuickLog: (Int) -> Unit,
    onStartTimer: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val quest = item.quest
    val borderColor = if (isHighlighted || isTimerActiveForThis) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (isHighlighted || isTimerActiveForThis) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    val typeIcon = when (quest.type) {
                        QuestType.PROJECT -> Icons.Rounded.Code
                        QuestType.CERTIFICATION -> Icons.Rounded.School
                        QuestType.HABIT -> Icons.Rounded.Repeat
                    }
                    Icon(
                        imageVector = typeIcon,
                        contentDescription = quest.type.label,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${quest.category} · ${quest.estimatedMinutes}m",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (quest.isPinned) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Fijada",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                if (isHighlighted) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Sugerida",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = quest.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            val subtitle = buildSubtitle(item)
            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            val progress = computeProgress(item)
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = if (quest.type == QuestType.HABIT && item.isDoneToday) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.primary
                },
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (quest.type == QuestType.HABIT) {
                    FilledTonalButton(
                        onClick = { onQuickLog(quest.estimatedMinutes.coerceAtLeast(10)) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (item.isDoneToday) "Hecho (+${quest.estimatedMinutes}m)" else "Hecho",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                } else {
                    FilledTonalButton(
                        onClick = { onQuickLog(15) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text("+15m", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { onQuickLog(30) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text("+30m", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                IconButton(
                    onClick = onStartTimer,
                    enabled = !isTimerActiveForThis,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Iniciar timer",
                        tint = if (isTimerActiveForThis) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                }
            }
        }
    }
}

private fun buildSubtitle(item: QuestWithStats): String {
    val q = item.quest
    return when (q.type) {
        QuestType.PROJECT -> {
            val step = if (q.nextStep.isNotBlank()) "Siguiente: ${q.nextStep} · " else ""
            "${step}${item.weekMinutes}m/${q.weeklyGoalMinutes}m sem"
        }
        QuestType.CERTIFICATION -> {
            val parts = mutableListOf<String>()
            if (q.totalModules > 0) {
                parts += "${q.completedModules}/${q.totalModules} módulos"
            }
            q.examDateEpochDay?.let { epochDay ->
                val daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.ofEpochDay(epochDay))
                if (daysLeft >= 0) parts += "Examen en ${daysLeft}d"
            }
            parts += "${item.weekMinutes}m/${q.weeklyGoalMinutes}m sem"
            parts.joinToString(" · ")
        }
        QuestType.HABIT -> {
            val goal = q.weeklyGoalDays.coerceAtLeast(1)
            "Esta semana: ${item.weekDaysCount}/$goal días · ${item.totalMinutes}m total"
        }
    }
}

private fun computeProgress(item: QuestWithStats): Float {
    val q = item.quest
    return when (q.type) {
        QuestType.HABIT -> {
            val goal = q.weeklyGoalDays.coerceAtLeast(1)
            (item.weekDaysCount.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
        }
        QuestType.CERTIFICATION -> {
            if (q.totalModules > 0) {
                (q.completedModules.toFloat() / q.totalModules.toFloat()).coerceIn(0f, 1f)
            } else {
                (item.weekMinutes.toFloat() / q.weeklyGoalMinutes.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            }
        }
        QuestType.PROJECT -> {
            (item.weekMinutes.toFloat() / q.weeklyGoalMinutes.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
        }
    }
}
