package com.tminus.clock

import org.junit.Assert.*
import org.junit.Test

class GameClockTest {
    @Test fun chipDefaultOpacityIs85Percent() { assertEquals(0.85f,chipOpacity(),0f) }
    @Test fun chipMinimumOpacityIs30Percent() { assertEquals(0.3f,chipOpacity(0),0f) }
    @Test fun chipMaximumOpacityIs100Percent() { assertEquals(1f,chipOpacity(200),0f) }
    @Test fun staleGameChipIs50PercentOpaque() { assertEquals(0.5f,chipOpacity(85,true),0f) }
    @Test fun colonFormatHasExactlyOneTenth() {
        assertEquals("T+00:06:13:7",chipTime(-373700))
        assertEquals("T-00:03:00:0",chipTime(180000))
        assertEquals("T+00:00:00:0",chipTime(0))
    }
    @Test fun characterCellsUseRequestedNaturalWidthFactors() {
        assertEquals(0.7f,cellScale('1'),0f); assertEquals(0.8f,cellScale(':'),0f); assertEquals(1f,cellScale('2'),0f)
    }
    @Test fun exactWorldPathAndNoTraversal() {
        assertEquals("/storage/emulated/0/Android/data/com.StefMorojna.SpaceflightSimulator/files/Saving/Worlds/My World/Persistent/WorldState.txt",worldPath("My World"))
        for(name in listOf("../x","..","a/b","a\\b","")) {
            try { worldPath(name); fail("Unsafe folder accepted") } catch(_: IllegalArgumentException) {}
        }
    }
    @Test fun countdownUsesWorldDifferenceWithoutMillionSecondOffset() {
        val g=GameClock(); g.accept(1000000.0,0); g.reset(180000,0); g.toggle(0)
        g.accept(1000050.0,1000)
        assertEquals(130000L,g.remainingMs(1000)); assertEquals(50.0,g.rate,0.0)
        assertEquals(105000L,g.remainingMs(1500))
    }
    @Test fun warpIsClampedBetweenZeroAnd100000() {
        val g=GameClock(); g.accept(0.0,0); g.accept(200000.0,1000); assertEquals(100000.0,g.rate,0.0)
        g.accept(100000.0,2000); assertEquals(0.0,g.rate,0.0)
    }
    @Test fun samplesNeverMoveTheDisplayedTimeBackwards() {
        val g=GameClock(); g.accept(100.0,0); g.setT0Now(0); g.accept(150.0,1000)
        val before=g.displayed(1500)
        g.accept(151.0,1600)
        assertEquals(before,g.displayed(1600),0.0)
    }
    @Test fun unchangedForTenSecondsHoldsTimeAndStopsWarp() {
        val g=GameClock(); g.accept(100.0,0); g.setT0Now(0); g.accept(150.0,1000)
        g.accept(150.0,10999); val before=g.displayed(10999)
        assertFalse(g.stale(10999)); assertTrue(g.stale(11000))
        assertEquals(before,g.displayed(11000),0.0); assertEquals(0.0,g.rate,0.0)
        assertEquals(before,g.displayed(30000),0.0)
    }
    @Test fun resetPausesAtOriginalCountdownAndSetT0StartsAtZero() {
        val g=GameClock(); g.accept(100.0,0); g.reset(5000,0); g.toggle(0); g.accept(110.0,1000)
        assertEquals(-5000L,g.remainingMs(1000)); g.reset(5000,1000)
        assertFalse(g.running); assertEquals(5000L,g.remainingMs(3000))
        g.setT0Now(3000); assertTrue(g.running); assertEquals(0L,g.remainingMs(3000))
    }
    @Test fun pauseAndResumePreserveWorldElapsed() {
        val g=GameClock(); g.accept(100.0,0); g.reset(5000,0); g.toggle(0); g.accept(101.0,1000); g.toggle(1000)
        g.accept(110.0,2000); assertEquals(4000L,g.remainingMs(2000))
        g.toggle(2000); assertEquals(4000L,g.remainingMs(2000)); assertEquals(3100L,g.remainingMs(2100))
    }
    @Test fun noSampleDoesNotStartAFakeClock() {
        val g=GameClock(); g.reset(5000,0); g.toggle(0); g.setT0Now(0)
        assertFalse(g.ready); assertFalse(g.running); assertEquals(5000L,g.remainingMs(10000))
    }
}