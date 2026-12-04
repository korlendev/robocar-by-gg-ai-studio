package com.robocar.controller.domain.battery

/**
 * Rough state-of-charge estimate for a conventional 2S Li-ion pack.
 *
 * This is a voltage-only estimate, not a fuel gauge. The lookup points are
 * representative resting-voltage values; load sag, temperature, cell age,
 * cell matching and ADC-reference error can move the displayed percentage.
 */
object TwoCellLiIonChargeEstimator {
    // Representative resting-voltage curve for a conventional 2S Li-ion pack.
    // Pack/load/temperature/cell balance can shift the true SOC; never treat this
    // voltage-only interpolation as a calibrated fuel gauge.
    private val voltagePoints = listOf(
        6_700 to 0,
        7_340 to 10,
        7_440 to 20,
        7_530 to 30,
        7_560 to 40,
        7_600 to 50,
        7_720 to 60,
        7_840 to 70,
        7_960 to 80,
        8_130 to 90,
        8_400 to 100
    )

    fun estimatePercent(millivolts: Int): Int {
        if (millivolts <= voltagePoints.first().first) return 0
        if (millivolts >= voltagePoints.last().first) return 100

        for (index in 0 until voltagePoints.lastIndex) {
            val (lowerMv, lowerPercent) = voltagePoints[index]
            val (upperMv, upperPercent) = voltagePoints[index + 1]
            if (millivolts <= upperMv) {
                val voltageRange = upperMv - lowerMv
                val percentRange = upperPercent - lowerPercent
                val offset = millivolts - lowerMv
                return (lowerPercent + (offset * percentRange + voltageRange / 2) / voltageRange)
                    .coerceIn(0, 100)
            }
        }
        return 100
    }
}
