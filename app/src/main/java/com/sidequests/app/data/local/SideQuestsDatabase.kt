package com.sidequests.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.sidequests.app.data.model.QuestEntity
import com.sidequests.app.data.model.SessionLogEntity
import com.sidequests.app.data.model.SubTaskEntity

@Database(
    entities = [QuestEntity::class, SessionLogEntity::class, SubTaskEntity::class],
    version = 3,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class SideQuestsDatabase : RoomDatabase() {
    abstract fun questDao(): QuestDao

    companion object {
        const val FILE_NAME = "sidequests.db"

        @Volatile
        private var INSTANCE: SideQuestsDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sub_tasks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `questId` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `isDone` INTEGER NOT NULL,
                        `orderIndex` INTEGER NOT NULL,
                        FOREIGN KEY(`questId`) REFERENCES `quests`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sub_tasks_questId` ON `sub_tasks` (`questId`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `session_logs` ADD COLUMN `motivation` INTEGER DEFAULT NULL")
            }
        }

        /** Every migration, in order. Tests open old databases with exactly this list. */
        val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3)

        fun build(context: Context, fileName: String = FILE_NAME): SideQuestsDatabase =
            Room.databaseBuilder(context.applicationContext, SideQuestsDatabase::class.java, fileName)
                .addMigrations(*ALL_MIGRATIONS)
                .build()

        fun getInstance(context: Context): SideQuestsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: build(context).also { INSTANCE = it }
            }
        }
    }
}
