package com.rune.companion.ambient

data class AmbientSettings(
    val enabled: Boolean = true,
    val reducedActivity: Boolean = false,
)

data class AmbientUiState(
    val loaded: Boolean = false,
    val settings: AmbientSettings = AmbientSettings(),
    val saveFailed: Boolean = false,
)
