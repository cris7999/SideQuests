package com.sidequests.core.backup

import com.sidequests.core.quest.EnergyLevel
import com.sidequests.core.quest.QuestType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class BackupCodecTest {

    private val quest = BackupQuest(
        id = 1,
        title = "Proyecto Alpha",
        type = QuestType.PROJECT,
        category = "Tech",
        nextStep = "Escribir tests",
        estimatedMinutes = 20,
        energyLevel = EnergyLevel.HIGH,
        createdAtMillis = 1_700_000_000_000
    )
    private val log = BackupLog(id = 1, questId = 1, minutes = 25, timestampMillis = 1_700_000_100_000, note = "Sesión", motivation = 8)
    private val subTask = BackupSubTask(id = 1, questId = 1, title = "Paso 1", isDone = true, orderIndex = 0)
    private val document = BackupDocument(exportedAtMillis = 1_700_000_200_000, quests = listOf(quest), logs = listOf(log), subTasks = listOf(subTask))

    private fun valid(raw: String): BackupDocument = when (val result = BackupCodec.decode(raw)) {
        is BackupDecodeResult.Valid -> result.document
        is BackupDecodeResult.Invalid -> fail("expected valid backup but got ${result.problems}") as Nothing
    }

    private fun problems(raw: String): List<String> = when (val result = BackupCodec.decode(raw)) {
        is BackupDecodeResult.Valid -> fail("expected invalid backup") as Nothing
        is BackupDecodeResult.Invalid -> result.problems
    }

    @Test
    fun `encode then decode gives the same document`() {
        assertEquals(document, valid(BackupCodec.encode(document)))
    }

    @Test
    fun `encoded backups always state their version`() {
        assertTrue(BackupCodec.encode(document).contains("\"version\": 2"))
    }

    @Test
    fun `reads a version 2 backup written by the previous app release`() {
        val legacy = """
            {
                "exportedAtMillis": 1700000200000,
                "quests": [
                    { "id": 1, "title": "AWS", "type": "CERTIFICATION", "totalModules": 12, "completedModules": 4, "createdAtMillis": 1700000000000 }
                ],
                "logs": [ { "id": 3, "questId": 1, "minutes": 15, "timestampMillis": 1700000100000 } ],
                "subTasks": []
            }
        """.trimIndent()
        val doc = valid(legacy)
        assertEquals(2, doc.version)
        assertEquals("General", doc.quests.single().category)
        assertEquals(EnergyLevel.MEDIUM, doc.quests.single().energyLevel)
        assertEquals(15, doc.logs.single().minutes)
    }

    @Test
    fun `reads a version 1 backup without sub tasks`() {
        val v1 = """{ "version": 1, "exportedAtMillis": 1, "quests": [], "logs": [] }"""
        assertTrue(valid(v1).subTasks.isEmpty())
    }

    @Test
    fun `ignores unknown fields from newer exports`() {
        val raw = """{ "exportedAtMillis": 1, "quests": [], "logs": [], "futureField": true }"""
        assertTrue(valid(raw).quests.isEmpty())
    }

    @Test
    fun `malformed json is invalid`() {
        assertEquals(listOf("El archivo no es un JSON de copia de seguridad válido"), problems("{ invalid json"))
    }

    @Test
    fun `unknown quest type is invalid`() {
        val raw = """{ "exportedAtMillis": 1, "quests": [ { "id": 1, "title": "x", "type": "DRAGON" } ], "logs": [] }"""
        assertEquals(listOf("El archivo no es un JSON de copia de seguridad válido"), problems(raw))
    }

    @Test
    fun `a newer backup version is rejected`() {
        val raw = BackupCodec.encode(document.copy(version = 3))
        assertEquals(listOf("La copia es de la versión 3 y esta app solo entiende hasta la 2"), problems(raw))
    }

    @Test
    fun `every broken rule is reported`() {
        val broken = document.copy(
            quests = listOf(quest, quest.copy(title = " "), quest.copy(id = 0, estimatedMinutes = 0)),
            logs = listOf(log.copy(questId = 99), log.copy(minutes = 0), log.copy(motivation = 11)),
            subTasks = listOf(subTask.copy(questId = 42), subTask.copy(title = ""))
        )
        assertEquals(
            listOf(
                "Quest con id 1 repetida",
                "Quest 1 sin título",
                "Quest con id 0 no válido",
                "Quest 0 con duración estimada no válida (0)",
                "Sesión 1 apunta a una quest que no está en la copia (99)",
                "Sesión 1 con minutos no válidos (0)",
                "Sesión 1 con motivación fuera de 0..10 (11)",
                "Subtarea 1 apunta a una quest que no está en la copia (42)",
                "Subtarea 1 sin título"
            ),
            problems(BackupCodec.encode(broken))
        )
    }

    @Test
    fun `goals outside their range are normalized instead of rejected`() {
        val odd = document.copy(
            quests = listOf(quest.copy(type = QuestType.HABIT, weeklyGoalDays = 12, weeklyGoalMinutes = 0, totalModules = 3, completedModules = 9))
        )
        val normalized = valid(BackupCodec.encode(odd)).quests.single()
        assertEquals(7, normalized.weeklyGoalDays)
        assertEquals(10, normalized.weeklyGoalMinutes)
        assertEquals(3, normalized.completedModules)
    }

    @Test
    fun `summary counts what will be replaced`() {
        assertEquals(BackupSummary(quests = 1, sessions = 1, subTasks = 1), document.summary)
    }

    @Test
    fun `every field survives a round trip through text`() {
        val full = document.copy(
            quests = listOf(
                quest.copy(nextStep = "Paso", examDateEpochDay = 20_000, isPinned = true, isArchived = true, createdAtMillis = 5)
            ),
            logs = listOf(log.copy(note = "Nota", timestampMillis = 77)),
            subTasks = listOf(subTask.copy(isDone = false, orderIndex = 4))
        )
        val text = BackupCodec.encode(full)
        listOf("\"nextStep\": \"Paso\"", "\"examDateEpochDay\": 20000", "\"isPinned\": true", "\"isArchived\": true",
            "\"createdAtMillis\": 5", "\"note\": \"Nota\"", "\"timestampMillis\": 77", "\"orderIndex\": 4",
            "\"exportedAtMillis\": 1700000200000").forEach { assertTrue(it, text.contains(it)) }
        val back = valid(text)
        assertEquals(full, back)
        assertEquals("Paso", back.quests.single().nextStep)
        assertEquals(20_000L, back.quests.single().examDateEpochDay)
        assertTrue(back.quests.single().isPinned && back.quests.single().isArchived)
        assertEquals(5L, back.quests.single().createdAtMillis)
        assertEquals("Nota", back.logs.single().note)
        assertEquals(77L, back.logs.single().timestampMillis)
        assertEquals(4, back.subTasks.single().orderIndex)
        assertEquals(false, back.subTasks.single().isDone)
        assertEquals(1_700_000_200_000L, back.exportedAtMillis)
    }

    @Test
    fun `encoded backups are pretty printed`() {
        assertTrue(BackupCodec.encode(document).contains("\n    \"quests\": ["))
    }

    @Test
    fun `summary exposes each count`() {
        val summary = document.copy(logs = listOf(log, log.copy(id = 2))).summary
        assertEquals(1, summary.quests)
        assertEquals(2, summary.sessions)
        assertEquals(1, summary.subTasks)
    }
}
