package com.sidequests.app.data.backup

import com.sidequests.app.data.model.QuestEntity
import com.sidequests.app.data.model.SessionLogEntity
import com.sidequests.app.data.model.SubTaskEntity
import kotlinx.serialization.Serializable

@Serializable
data class BackupPayload(
    val version: Int = 2,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val quests: List<QuestEntity>,
    val logs: List<SessionLogEntity>,
    val subTasks: List<SubTaskEntity> = emptyList()
)
