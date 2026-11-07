package com.tminus.clock
import org.junit.Assert.*
import org.junit.Test
class TimerStateTest {
    @Test fun enteredDurationIsCountdownTarget() { assertEquals(180000L, digitsToMs("300")) }
    @Test fun countdownHasOneFractionalDigit() { assertEquals("T-00:03:00.0", formatTime(180000)); assertEquals("T-00:00:00.1", formatTime(1)) }
    @Test fun zeroFlipsToCountUp() { assertEquals("T+00:00:00.0", formatTime(0)); assertEquals("T+00:00:01.2", formatTime(-1200)) }
    @Test fun singleTapStartsAndPauses() { val t=TimerState(3000); t.toggle(1000); assertEquals(2000L,t.remaining(2000)); t.toggle(2000); assertFalse(t.running); assertEquals(2000L,t.remaining(9000)) }
    @Test fun resetRestoresEnteredTimeAndPauses() { val t=TimerState(180000); t.toggle(1000); t.reset(); assertFalse(t.running); assertEquals(180000L,t.remaining(9000)) }
    @Test fun elapsedUsesMonotonicTimeNotTickCount() { val t=TimerState(1000); t.toggle(1000); assertEquals(-9000L,t.remaining(11000)) }
    @Test fun resumePreservesPausedElapsed() { val t=TimerState(5000); t.toggle(1000); t.toggle(2000); t.toggle(9000); assertEquals(3000L,t.remaining(10000)) }
}
