package com.hoopsie.app.ui

import kotlinx.coroutines.flow.SharingStarted

/** Keeps the state warm through a rotation, and stops the work soon after the app is left. */
val WhileSubscribed: SharingStarted = SharingStarted.WhileSubscribed(5_000)
