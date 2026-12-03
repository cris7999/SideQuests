package com.sidequests.app.data.local

import com.sidequests.app.data.model.EnergyLevel
import com.sidequests.app.data.model.QuestType
import org.junit.Assert.assertEquals
import org.junit.Test

class ConvertersTest {

    private val converters = Converters()

    @Test
    fun `questType converts round-trip for all enum values`() {
        QuestType.entries.forEach { type ->
            val raw = converters.fromQuestType(type)
            assertEquals(type, converters.toQuestType(raw))
        }
    }

    @Test
    fun `energyLevel converts round-trip for all enum values`() {
        EnergyLevel.entries.forEach { level ->
            val raw = converters.fromEnergyLevel(level)
            assertEquals(level, converters.toEnergyLevel(raw))
        }
    }
}
