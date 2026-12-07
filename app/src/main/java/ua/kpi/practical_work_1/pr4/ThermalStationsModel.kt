package ua.kpi.practical_work_1.pr4

/**
 * Модель енергетичного об'єкта (теплова електростанція на природному газі).
 * Значення потужності, витрати газу та координати є демонстраційними для навчальної роботи.
 */
data class ThermalStation(
    val id: Int,
    val name: String,
    val city: String,
    val type: String, // "Парогазова" або "Газотурбінна"
    val powerMw: Int,
    val gasFlowM3h: Int,
    val isActive: Boolean,
    val lastUpdate: String,
    val latitude: Double,
    val longitude: Double
)

object ThermalStationsRepository {
    val demoStations: List<ThermalStation> = listOf(
        ThermalStation(1, "Київська ТЕЦ-5", "Київ", "Парогазова", 700, 158000, true, "2026-12-07", 50.3917, 30.5681),
        ThermalStation(2, "Київська ТЕЦ-6", "Київ", "Парогазова", 500, 114000, true, "2026-12-07", 50.5332, 30.6634),
        ThermalStation(3, "Харківська ТЕЦ-5", "Харків", "Парогазова", 540, 122500, true, "2026-12-06", 49.9722, 36.1045),
        ThermalStation(4, "Одеська ТЕЦ", "Одеса", "Газотурбінна", 180, 42500, false, "2026-12-05", 46.5015, 30.7224),
        ThermalStation(5, "Львівська ТЕЦ-1", "Львів", "Газотурбінна", 210, 49100, true, "2026-12-07", 49.8056, 24.0273),
        ThermalStation(6, "Черкаська ТЕЦ", "Черкаси", "Газотурбінна", 230, 53800, true, "2026-12-06", 49.4178, 32.0496),
        ThermalStation(7, "Кременчуцька ТЕЦ", "Кременчук", "Парогазова", 255, 59400, false, "2026-12-04", 49.1375, 33.4481),
        ThermalStation(8, "Дніпровська газотурбінна ТЕС", "Дніпро", "Газотурбінна", 320, 74200, true, "2026-12-07", 48.4647, 35.0462)
    )
}