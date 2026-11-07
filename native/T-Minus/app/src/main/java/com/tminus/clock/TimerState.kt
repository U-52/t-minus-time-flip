package com.tminus.clock

/** Monotonic time supplied by the service. No Activity or render tick owns timer state. */
class TimerState(var durationMs: Long) {
    var running = false
        private set
    private var accumulated = 0L
    private var anchor = 0L
    fun elapsed(now: Long): Long = accumulated + if (running) now - anchor else 0L
    fun remaining(now: Long): Long = durationMs - elapsed(now)
    fun toggle(now: Long) {
        if (running) accumulated = elapsed(now) else anchor = now
        running = !running
    }
    fun reset() { running = false; accumulated = 0L; anchor = 0L }
}
fun digitsToMs(digits: String): Long {
    val p = digits.filter(Char::isDigit).takeLast(6).padStart(6, '0')
    return (p.substring(0, 2).toLong() * 3600 + p.substring(2, 4).toLong() * 60 + p.substring(4, 6).toLong()) * 1000
}
fun formatTime(remainingMs: Long): String {
    val positive = remainingMs > 0
    val absolute = kotlin.math.abs(remainingMs)
    val tenths = if (positive) (absolute + 99) / 100 else absolute / 100
    fun pad(value: Long) = value.toString().padStart(2, '0')
    return "T${if (positive) "-" else "+"}${pad(tenths / 36000)}:${pad(tenths % 36000 / 600)}:${pad(tenths % 600 / 10)}.${tenths % 10}"
}
