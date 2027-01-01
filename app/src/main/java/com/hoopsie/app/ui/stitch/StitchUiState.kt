package com.hoopsie.app.ui.stitch

import com.hoopsie.app.domain.model.Pattern
import com.hoopsie.app.domain.model.Reward
import com.hoopsie.app.domain.model.StitchMode
import com.hoopsie.app.domain.model.ThreadColor
import com.hoopsie.app.domain.rule.StitchBoard

sealed interface StitchUiState {
    data object Loading : StitchUiState

    data class Ready(
        val board: StitchBoard,
        val thread: ThreadColor,
        val threads: List<ThreadChoice>,
        val cloth: Int,
        val cloths: List<Int>,
        val needle: Needle = Needle.Fine,
        val mirror: Boolean = false,
        val unpicking: Boolean = false,
        val canUndo: Boolean = false,
        val isFinished: Boolean = false,
        val reward: Reward? = null,
    ) : StitchUiState {
        val pattern: Pattern get() = board.pattern

        /** The name of a secret pattern would give the surprise away. */
        val hideName: Boolean get() = board.mode == StitchMode.Secret && !isFinished
    }
}

data class ThreadChoice(val thread: ThreadColor, val left: Int?)

/** How many squares one touch covers: 1, 3 x 3 or 5 x 5. */
enum class Needle(val radius: Int) {
    Fine(0),
    Medium(1),
    Thick(2);

    fun next(): Needle = entries[(ordinal + 1) % entries.size]
}

data class GridPoint(val x: Int, val y: Int)
