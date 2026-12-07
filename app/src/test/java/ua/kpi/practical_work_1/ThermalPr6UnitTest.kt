package ua.kpi.practical_work_1

import org.junit.Assert.assertEquals
import org.junit.Test
import ua.kpi.practical_work_1.pr6.ThermalForecastCalculator

class ThermalPr6UnitTest {
    @Test
    fun nominalGasPlantPower_isCalculatedCorrectly() {
        val result = ThermalForecastCalculator.calculateMw(45000.0, 42.0, 2)
        assertEquals(359.10, result, 0.01)
    }

    @Test
    fun zeroOrNegativeInputs_returnZero() {
        assertEquals(0.0, ThermalForecastCalculator.calculateMw(-100.0, 42.0, 2), 0.001)
        assertEquals(0.0, ThermalForecastCalculator.calculateMw(45000.0, 120.0, 2), 0.001)
        assertEquals(0.0, ThermalForecastCalculator.calculateMw(45000.0, 42.0, 0), 0.001)
    }
}