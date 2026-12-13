package com.sidequests.app.data.local

import androidx.room.TypeConverter
import com.sidequests.core.quest.EnergyLevel
import com.sidequests.core.quest.QuestType

class Converters {
    @TypeConverter
    fun fromQuestType(value: QuestType): String = value.name

    @TypeConverter
    fun toQuestType(value: String): QuestType = QuestType.valueOf(value)

    @TypeConverter
    fun fromEnergyLevel(value: EnergyLevel): String = value.name

    @TypeConverter
    fun toEnergyLevel(value: String): EnergyLevel = EnergyLevel.valueOf(value)
}
