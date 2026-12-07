package ua.kpi.practical_work_1.data

/**
 * Клас бізнес-логіки для розрахунку електричної потужності
 * теплової електростанції на природному газі (Варіант 5).
 */
class GasStationCalculator {

    companion object {
        // Середня теплота згоряння природного газу (кВт·год/м³)
        private const val GAS_CALORIFIC_VALUE = 9.5
    }

    /**
     * Обчислює потужність ТЕС (МВт).
     * Повертає null, якщо введені некоректні параметри.
     */
    fun calculatePowerMw(
        gasFlowM3PerHour: String,
        efficiencyPercent: String,
        activeUnits: String
    ): Double? {
        val gasFlow = gasFlowM3PerHour.toDoubleOrNull() ?: return null
        val efficiency = efficiencyPercent.toDoubleOrNull() ?: return null
        val units = activeUnits.toIntOrNull() ?: return null

        if (gasFlow < 0.0 || efficiency <= 0.0 || efficiency > 100.0 || units <= 0) {
            return null
        }

        // P (МВт) = (Q_газу * H_газу * (ККД / 100) * N_блоків) / 1000
        return (gasFlow * GAS_CALORIFIC_VALUE * (efficiency / 100.0) * units) / 1000.0
    }
}