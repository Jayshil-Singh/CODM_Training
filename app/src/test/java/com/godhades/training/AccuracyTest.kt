package com.godhades.training
import org.junit.Assert.assertEquals
import org.junit.Test
class AccuracyTest {
    @Test fun percentageCalculation() {
        val hits = 7
        val shots = 10
        assertEquals(70, hits * 100 / shots)
    }
    @Test fun noShotsMeansZeroAccuracy() {
        val shots = 0
        val accuracy = if (shots == 0) 0 else 100
        assertEquals(0, accuracy)
    }
}
