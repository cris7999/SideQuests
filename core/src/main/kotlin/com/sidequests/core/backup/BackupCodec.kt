package com.sidequests.core.backup

import com.sidequests.core.quest.Motivation
import com.sidequests.core.quest.WeeklyGoalDays
import com.sidequests.core.quest.WeeklyGoalMinutes
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

sealed interface BackupDecodeResult {
    /** Safe to write: every reference resolves and every value is in range. */
    data class Valid(val document: BackupDocument) : BackupDecodeResult

    data class Invalid(val problems: List<String>) : BackupDecodeResult
}

/**
 * The single entry point for backup files. Outside data is parsed and checked here,
 * once, before anything touches the database.
 */
object BackupCodec {
    private const val NOT_A_BACKUP = "El archivo no es un JSON de copia de seguridad válido"

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun encode(document: BackupDocument): String = json.encodeToString(BackupDocument.serializer(), document)

    fun decode(raw: String): BackupDecodeResult {
        val document = parse(raw) ?: return BackupDecodeResult.Invalid(listOf(NOT_A_BACKUP))
        val problems = problemsIn(document)
        return if (problems.isEmpty()) {
            BackupDecodeResult.Valid(normalized(document))
        } else {
            BackupDecodeResult.Invalid(problems)
        }
    }

    private fun parse(raw: String): BackupDocument? = try {
        json.decodeFromString(BackupDocument.serializer(), raw)
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun problemsIn(document: BackupDocument): List<String> {
        if (document.version > BackupDocument.CURRENT_VERSION) {
            return listOf(
                "La copia es de la versión ${document.version} " +
                    "y esta app solo entiende hasta la ${BackupDocument.CURRENT_VERSION}"
            )
        }
        val questIds = mutableSetOf<Long>()
        return document.quests.flatMap { questProblems(it, questIds) } +
            document.logs.flatMap { logProblems(it, questIds) } +
            document.subTasks.flatMap { subTaskProblems(it, questIds) }
    }

    /** Adds the quest's id to [seenIds] as a side effect, so later quests can spot repeats. */
    private fun questProblems(quest: BackupQuest, seenIds: MutableSet<Long>): List<String> = listOfNotNull(
        when {
            quest.id <= 0 -> "Quest con id ${quest.id} no válido"
            !seenIds.add(quest.id) -> "Quest con id ${quest.id} repetida"
            else -> null
        },
        "Quest ${quest.id} sin título".takeIf { quest.title.isBlank() },
        "Quest ${quest.id} con duración estimada no válida (${quest.estimatedMinutes})"
            .takeIf { quest.estimatedMinutes <= 0 }
    )

    private fun logProblems(log: BackupLog, questIds: Set<Long>): List<String> = listOfNotNull(
        "Sesión ${log.id} apunta a una quest que no está en la copia (${log.questId})"
            .takeIf { log.questId !in questIds },
        "Sesión ${log.id} con minutos no válidos (${log.minutes})".takeIf { log.minutes <= 0 },
        "Sesión ${log.id} con motivación fuera de 0..10 (${log.motivation})"
            .takeIf { log.motivation != null && Motivation.parse(log.motivation) == null }
    )

    private fun subTaskProblems(subTask: BackupSubTask, questIds: Set<Long>): List<String> = listOfNotNull(
        "Subtarea ${subTask.id} apunta a una quest que no está en la copia (${subTask.questId})"
            .takeIf { subTask.questId !in questIds },
        "Subtarea ${subTask.id} sin título".takeIf { subTask.title.isBlank() }
    )

    /** Goals out of range are pulled back in, as the app itself would have stored them. */
    private fun normalized(document: BackupDocument) = document.copy(
        quests = document.quests.map { quest ->
            val totalModules = quest.totalModules.coerceAtLeast(0)
            quest.copy(
                weeklyGoalMinutes = WeeklyGoalMinutes.of(quest.weeklyGoalMinutes).value,
                weeklyGoalDays = WeeklyGoalDays.of(quest.weeklyGoalDays).value,
                totalModules = totalModules,
                completedModules = quest.completedModules.coerceIn(0, totalModules)
            )
        }
    )
}
