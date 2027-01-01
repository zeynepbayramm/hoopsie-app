package com.hoopsie.app.domain.rule

import com.hoopsie.app.domain.model.Catalog
import com.hoopsie.app.domain.model.StitchMode
import com.hoopsie.app.domain.model.StitchTask
import java.time.LocalDate
import kotlin.random.Random

/** Everyone gets the same pattern on the same day, without a server. */
object DailyPattern {
    private val modes = listOf(StitchMode.Classic, StitchMode.Secret, StitchMode.OopsHunt, StitchMode.Secret)

    fun of(date: LocalDate, catalog: Catalog): StitchTask {
        val random = Random(date.toEpochDay())
        val pattern = catalog.patterns.random(random)
        val mode = modes.random(random)
        // A pattern that is a secret level must not show its picture on the home screen.
        val isSecretLevel = catalog.levelOf(pattern.id)?.task?.mode == StitchMode.Secret
        return StitchTask(pattern.id, if (isSecretLevel) StitchMode.Secret else mode)
    }
}
