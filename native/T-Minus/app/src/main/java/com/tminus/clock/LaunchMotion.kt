package com.tminus.clock

internal const val LAUNCH_DURATION_MS = 850L

// A cubic ease-in starts quietly and accelerates into the timer.
internal fun launchProgress(fraction: Float): Float {
    val t = fraction.coerceIn(0f, 1f)
    return t * t * t
}