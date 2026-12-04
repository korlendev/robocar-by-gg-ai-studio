package com.robocar.controller

import com.robocar.controller.domain.battery.TwoCellLiIonChargeEstimator
import org.junit.Assert.assertEquals
import org.junit.Test

class TwoCellLiIonChargeEstimatorTest {
    @Test
    fun mapsRepresentativeTwoCellRestingVoltagesToEstimatedPercent() {
        assertEquals(0, TwoCellLiIonChargeEstimator.estimatePercent(6_700))
        assertEquals(10, TwoCellLiIonChargeEstimator.estimatePercent(7_340))
        assertEquals(20, TwoCellLiIonChargeEstimator.estimatePercent(7_440))
        assertEquals(30, TwoCellLiIonChargeEstimator.estimatePercent(7_530))
        assertEquals(40, TwoCellLiIonChargeEstimator.estimatePercent(7_560))
        assertEquals(50, TwoCellLiIonChargeEstimator.estimatePercent(7_600))
        assertEquals(60, TwoCellLiIonChargeEstimator.estimatePercent(7_720))
        assertEquals(70, TwoCellLiIonChargeEstimator.estimatePercent(7_840))
        assertEquals(80, TwoCellLiIonChargeEstimator.estimatePercent(7_960))
        assertEquals(90, TwoCellLiIonChargeEstimator.estimatePercent(8_130))
        assertEquals(100, TwoCellLiIonChargeEstimator.estimatePercent(8_400))
    }

    @Test
    fun interpolatesBetweenLookupPoints() {
        assertEquals(5, TwoCellLiIonChargeEstimator.estimatePercent(7_020))
        assertEquals(15, TwoCellLiIonChargeEstimator.estimatePercent(7_390))
        assertEquals(45, TwoCellLiIonChargeEstimator.estimatePercent(7_580))
        assertEquals(95, TwoCellLiIonChargeEstimator.estimatePercent(8_265))
    }

    @Test
    fun clampsOutOfRangeVoltages() {
        assertEquals(0, TwoCellLiIonChargeEstimator.estimatePercent(0))
        assertEquals(0, TwoCellLiIonChargeEstimator.estimatePercent(6_699))
        assertEquals(100, TwoCellLiIonChargeEstimator.estimatePercent(8_401))
        assertEquals(100, TwoCellLiIonChargeEstimator.estimatePercent(20_000))
    }
}
