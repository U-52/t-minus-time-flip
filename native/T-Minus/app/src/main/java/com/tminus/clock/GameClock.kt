package com.tminus.clock

import kotlin.math.max

internal fun worldPath(world: String): String {
    require(world.isNotBlank() && world != "." && world != ".." && !world.contains('/') && !world.contains('\\'))
    return "/storage/emulated/0/Android/data/com.StefMorojna.SpaceflightSimulator/files/Saving/Worlds/$world/Persistent/WorldState.txt"
}

internal fun cellScale(c: Char) = when (c) { '1' -> 0.7f; ':' -> 0.8f; else -> 1f }
internal fun chipTime(remainingMs: Long) = formatTime(remainingMs).replace('.', ':')
internal fun chipOpacity(percent: Int = 85, stale: Boolean = false) = if(stale) 0.5f else percent.coerceIn(30,100)/100f

/** All real timestamps are monotonic milliseconds; world times are seconds. */
internal class GameClock {
    var rate = 0.0; private set
    var ready = false; private set
    var running = false; private set
    private var sample = 0.0
    private var readAt = 0L
    private var changedAt = 0L
    private var lastEstimate = Double.NEGATIVE_INFINITY
    private var t0: Double? = null
    private var frozen = 0.0
    private var lastDisplayed = Double.NEGATIVE_INFINITY

    fun accept(value: Double, now: Long) {
        require(value.isFinite())
        if (!ready) {
            sample = value; readAt = now; changedAt = now; ready = true
        } else if (value != sample) {
            rate = if (now > readAt) ((value - sample) / ((now - readAt) / 1000.0)).coerceIn(0.0, 100000.0) else 0.0
            sample = value; readAt = now; changedAt = now
        }
    }
    fun stale(now: Long) = ready && now - changedAt >= 10000L
    fun estimate(now: Long): Double {
        if (stale(now)) rate = 0.0
        val value = sample + rate * ((now - readAt).coerceAtLeast(0L) / 1000.0)
        lastEstimate = max(lastEstimate, value)
        return lastEstimate
    }
    fun reset(durationMs: Long, now: Long) {
        frozen = -durationMs / 1000.0; running = false
        t0 = if (ready) estimate(now) + durationMs / 1000.0 else null
        lastDisplayed = frozen
    }
    fun toggle(now: Long) {
        if (!ready) return
        if (running) frozen = displayed(now) else t0 = estimate(now) - frozen
        running = !running
    }
    fun setT0Now(now: Long) {
        if (!ready) return
        t0 = estimate(now); frozen = 0.0; lastDisplayed = 0.0; running = true
    }
    fun displayed(now: Long): Double {
        if (!running || !ready) return frozen
        val anchor = t0 ?: return frozen
        lastDisplayed = max(lastDisplayed, estimate(now) - anchor)
        return lastDisplayed
    }
    fun remainingMs(now: Long) = (-displayed(now) * 1000).toLong()
}