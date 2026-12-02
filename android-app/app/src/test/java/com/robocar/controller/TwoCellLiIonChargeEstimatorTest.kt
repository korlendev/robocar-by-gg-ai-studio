package com.robocar.controller

import com.robocar.controller.domain.battery.TwoCellLiIonChargeEstimator
import org.junit.Assert.assertEquals
import org.junit.Test

class TwoCellLiIonChargeEstimatorTest {
    @Test
    fun mapsRepresentativeTwoCellRestingVoltagesToEstimatedPercent() {
        assertEquals(0, TwoCellLiIonChargeEstimator.estimatePercent(6_000))
        assertEquals(10, TwoCellLiIonChargeEstimator.estimatePercent(6_600))
        assertEquals(20, TwoCellLiIonChargeEstimator.estimatePercent(6_900))
        assertEquals(30, TwoCellLiIonChargeEstimator.estimatePercent(7_100))
        assertEquals(40, TwoCellLiIonChargeEstimator.estimatePercent(7_300))
        assertEquals(50, TwoCellLiIonChargeEstimator.estimatePercent(7_400))
        assertEquals(60, TwoCellLiIonChargeEstimator.estimatePercent(7_600))
        assertEquals(70, TwoCellLiIonChargeEstimator.estimatePercent(7_800))
        assertEquals(80, TwoCellLiIonChargeEstimator.estimatePercent(7_900))
        assertEquals(90, TwoCellLiIonChargeEstimator.estimatePercent(8_100))
        assertEquals(100, TwoCellLiIonChargeEstimator.estimatePercent(8_400))
    }

    @Test
    fun interpolatesBetweenLookupPoints() {
        assertEquals(5, TwoCellLiIonChargeEstimator.estimatePercent(6_300))
        assertEquals(15, TwoCellLiIonChargeEstimator.estimatePercent(6_750))
        assertEquals(45, TwoCellLiIonChargeEstimator.estimatePercent(7_350))
        assertEquals(95, TwoCellLiIonChargeEstimator.estimatePercent(8_250))
    }

    @Test
    fun clampsOutOfRangeVoltages() {
        assertEquals(0, TwoCellLiIonChargeEstimator.estimatePercent(0))
        assertEquals(0, TwoCellLiIonChargeEstimator.estimatePercent(5_999))
        assertEquals(100, TwoCellLiIonChargeEstimator.estimatePercent(8_401))
        assertEquals(100, TwoCellLiIonChargeEstimator.estimatePercent(20_000))
    }
}
