package com.sidequests.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.sidequests.app.data.model.QuestEntity
import com.sidequests.app.data.model.SessionLogEntity

@Database(
    entities = [QuestEntity::class, SessionLogEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class SideQuestsDatabase : RoomDatabase() {
    abstract fun questDao(): QuestDao

    companion object {
        @Volatile
        private var INSTANCE: SideQuestsDatabase? = null

        fun getInstance(context: Context): SideQuestsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SideQuestsDatabase::class.java,
                    "sidequests.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
