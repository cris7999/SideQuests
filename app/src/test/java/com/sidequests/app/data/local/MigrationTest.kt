package com.sidequests.app.data.local

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sidequests.core.quest.QuestType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Builds a database file exactly as an older release left it, then lets Room open it.
 * Room checks the migrated schema against the entities, so a wrong migration fails here.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val fileName = "migration-test.db"

    @Before
    fun cleanUp() {
        context.deleteDatabase(fileName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(fileName)
    }

    @Test
    fun version1_opensAsCurrentVersion_keepingQuestsAndSessions() = runTest {
        createOldDatabase(version = 1) { db ->
            V1_SCHEMA.forEach(db::execSQL)
            insertSampleRows(db)
        }

        val database = SideQuestsDatabase.build(context, fileName)
        try {
            val dao = database.questDao()
            val quest = dao.getAllQuestsOnce().single()
            assertEquals("AWS", quest.title)
            assertEquals(QuestType.CERTIFICATION, quest.type)
            val log = dao.getAllLogsOnce().single()
            assertEquals(25, log.minutes)
            assertNull(log.motivation)
            assertEquals(emptyList<Any>(), dao.observeAllSubTasks().first())
        } finally {
            database.close()
        }
    }

    @Test
    fun version2_opensAsCurrentVersion_keepingSubTasks() = runTest {
        createOldDatabase(version = 2) { db ->
            (V1_SCHEMA + V2_ADDITIONS).forEach(db::execSQL)
            insertSampleRows(db)
            db.execSQL("INSERT INTO sub_tasks (id, questId, title, isDone, orderIndex) VALUES (1, 1, 'Paso 1', 1, 0)")
        }

        val database = SideQuestsDatabase.build(context, fileName)
        try {
            val dao = database.questDao()
            val subTask = dao.getAllSubTasksOnce().single()
            assertEquals("Paso 1", subTask.title)
            assertEquals(true, subTask.isDone)
            val logId = dao.getAllLogsOnce().single().id
            dao.updateLogMotivation(logId, 8)
            assertEquals(8, dao.getAllLogsOnce().single().motivation)
        } finally {
            database.close()
        }
    }

    private fun createOldDatabase(version: Int, create: (SupportSQLiteDatabase) -> Unit) {
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(fileName)
            .callback(object : SupportSQLiteOpenHelper.Callback(version) {
                override fun onCreate(db: SupportSQLiteDatabase) = create(db)
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        FrameworkSQLiteOpenHelperFactory().create(config).also { helper ->
            helper.writableDatabase.close()
            helper.close()
        }
    }

    private fun insertSampleRows(db: SupportSQLiteDatabase) {
        db.execSQL(
            "INSERT INTO quests (id, title, type, category, nextStep, estimatedMinutes, energyLevel, " +
                "weeklyGoalMinutes, weeklyGoalDays, totalModules, completedModules, examDateEpochDay, " +
                "isPinned, isArchived, createdAtMillis) VALUES " +
                "(1, 'AWS', 'CERTIFICATION', 'Cert', 'VPC', 15, 'MEDIUM', 180, 3, 12, 4, NULL, 1, 0, 1000)"
        )
        db.execSQL(
            "INSERT INTO session_logs (id, questId, minutes, timestampMillis, note) VALUES (1, 1, 25, 2000, '')"
        )
    }

    private companion object {
        /** Tables as Room created them in version 1 (first release). */
        val V1_SCHEMA = listOf(
            "CREATE TABLE IF NOT EXISTS `quests` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`title` TEXT NOT NULL, `type` TEXT NOT NULL, `category` TEXT NOT NULL, `nextStep` TEXT NOT NULL, " +
                "`estimatedMinutes` INTEGER NOT NULL, `energyLevel` TEXT NOT NULL, `weeklyGoalMinutes` INTEGER NOT NULL, " +
                "`weeklyGoalDays` INTEGER NOT NULL, `totalModules` INTEGER NOT NULL, `completedModules` INTEGER NOT NULL, " +
                "`examDateEpochDay` INTEGER, `isPinned` INTEGER NOT NULL, `isArchived` INTEGER NOT NULL, " +
                "`createdAtMillis` INTEGER NOT NULL)",
            "CREATE TABLE IF NOT EXISTS `session_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`questId` INTEGER NOT NULL, `minutes` INTEGER NOT NULL, `timestampMillis` INTEGER NOT NULL, " +
                "`note` TEXT NOT NULL, FOREIGN KEY(`questId`) REFERENCES `quests`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )",
            "CREATE INDEX IF NOT EXISTS `index_session_logs_questId` ON `session_logs` (`questId`)",
            "CREATE INDEX IF NOT EXISTS `index_session_logs_timestampMillis` ON `session_logs` (`timestampMillis`)"
        )

        /** What version 2 added: sub tasks. */
        val V2_ADDITIONS = listOf(
            "CREATE TABLE IF NOT EXISTS `sub_tasks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`questId` INTEGER NOT NULL, `title` TEXT NOT NULL, `isDone` INTEGER NOT NULL, " +
                "`orderIndex` INTEGER NOT NULL, FOREIGN KEY(`questId`) REFERENCES `quests`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )",
            "CREATE INDEX IF NOT EXISTS `index_sub_tasks_questId` ON `sub_tasks` (`questId`)"
        )
    }
}
