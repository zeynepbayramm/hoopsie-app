package com.hoopsie.app.ui.navigation

import com.hoopsie.app.domain.model.BLANK_PATTERN_ID
import com.hoopsie.app.domain.model.StitchMode
import com.hoopsie.app.domain.model.StitchTask
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object JourneyRoute

@Serializable
data object PatternsRoute

@Serializable
data object JournalRoute

/** The chart of a finished project, for real fabric. */
@Serializable
data class ChartRoute(val projectId: Long)

/** Opens a saved project when [projectId] is set, otherwise starts a new one. [daily] is an ISO date or empty. */
@Serializable
data class StitchRoute(
    val projectId: Long = 0,
    val patternId: String = BLANK_PATTERN_ID,
    val mode: String = StitchMode.Classic.name,
    val daily: String = "",
) {
    companion object {
        fun of(task: StitchTask, projectId: Long = 0) = StitchRoute(projectId, task.patternId, task.mode.name)
    }
}
