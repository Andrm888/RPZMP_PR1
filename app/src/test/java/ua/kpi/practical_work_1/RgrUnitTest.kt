package ua.kpi.practical_work_1

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.practical_work_1.pr6.ThermalForecastCalculator
import ua.kpi.practical_work_1.rgr.RgrDashboardViewModel

class RgrUnitTest {
    @Test
    fun dashboardViewModel_switchesOperatingModesCorrectly() {
        val vm = RgrDashboardViewModel()
        vm.setMode("Піковий")
        assertEquals(335, vm.uiState.value.powerMw)
        assertEquals("Піковий", vm.uiState.value.mode)

        vm.setMode("Економ")
        assertEquals(145, vm.uiState.value.powerMw)
        assertTrue(vm.uiState.value.gasFlowM3h > 0)
    }

    @Test
    fun calculator_handlesNominalAndInvalidInputs() {
        assertEquals(359.10, ThermalForecastCalculator.calculateMw(45000.0, 42.0, 2), 0.01)
        assertEquals(0.0, ThermalForecastCalculator.calculateMw(0.0, 42.0, 2), 0.001)
    }
}