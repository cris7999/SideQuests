package com.sidequests.core.quest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SubTaskStepsTest {

    private val steps = listOf(
        Step(id = 1, title = "Paso 1", isDone = false),
        Step(id = 2, title = "Paso 2", isDone = true),
        Step(id = 3, title = "Paso 3", isDone = false)
    )

    @Test
    fun `completing a step points to the first undone step after it in order`() {
        assertEquals("Paso 3", SubTaskSteps.nextStepAfterCompleting(steps, completedId = 1))
    }

    @Test
    fun `completing a later step can point back to an earlier undone step`() {
        assertEquals("Paso 1", SubTaskSteps.nextStepAfterCompleting(steps, completedId = 3))
    }

    @Test
    fun `no next step when every other step is done`() {
        val almostDone = listOf(Step(1, "A", false), Step(2, "B", true))
        assertNull(SubTaskSteps.nextStepAfterCompleting(almostDone, completedId = 1))
    }
}
