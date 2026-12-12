package com.sidequests.core.quest

/** A sub task as the "next step" rule sees it. */
data class Step(val id: Long, val title: String, val isDone: Boolean)

object SubTaskSteps {
    /**
     * When a step is completed, the quest's next step becomes the first other step,
     * in list order, that is still undone. Null when there is none.
     */
    fun nextStepAfterCompleting(steps: List<Step>, completedId: Long): String? =
        steps.firstOrNull { it.id != completedId && !it.isDone }?.title
}
