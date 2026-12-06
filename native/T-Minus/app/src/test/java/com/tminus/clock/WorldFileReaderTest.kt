package com.tminus.clock

import org.junit.Assert.*
import org.junit.Test

class WorldFileReaderTest {
    @Test fun readsRawWorldTimeInSeconds() {
        val result=parseWorld("{\"worldTime\":1000373.7}")
        assertTrue(result is WorldRead.Value)
        if(result is WorldRead.Value) assertEquals(1000373.7,result.seconds,0.0)
    }
    @Test fun midWriteJsonIsWaitingNotACrash() { assertSame(WorldRead.Waiting,parseWorld("{\"worldTime\":")) }
    @Test fun missingWorldTimeIsWaitingNotAFakeValue() { assertSame(WorldRead.Waiting,parseWorld("{}")) }
}