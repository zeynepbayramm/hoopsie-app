package com.hoopsie.app.domain.model

import java.time.LocalDate

/** Everything the player has earned or chosen outside the projects themselves. */
data class GameState(
    val buttons: Int = 0,
    val boughtLevels: Set<Int> = emptySet(),
    val everythingOpen: Boolean = false,
    val dailyDone: Set<LocalDate> = emptySet(),
    val favourites: Set<String> = emptySet(),
)

data class Reward(val buttons: Int, val newCloth: Int? = null)
