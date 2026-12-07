package ua.kpi.practical_work_1.pr2

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/**
 * Сутність Room Database для збереження параметрів енергоблоків газової ТЕС.
 */
@Entity(tableName = "thermal_records")
data class ThermalRecord(
    @androidx.room.PrimaryKey(autoGenerate = true) val id: Int = 0,
    val unitName: String,
    val powerMw: Double,
    val gasFlowM3h: Double,
    val temperatureC: Double
)

/**
 * DAO-інтерфейс для асинхронних операцій із локальною базою даних Room.
 */
@Dao
interface ThermalRecordDao {
    @Insert
    suspend fun insert(record: ThermalRecord)

    @Delete
    suspend fun delete(record: ThermalRecord)

    @Query("SELECT * FROM thermal_records ORDER BY id DESC")
    fun getAllRecords(): Flow<List<ThermalRecord>>

    @Query("SELECT AVG(powerMw) FROM thermal_records")
    fun getAveragePower(): Flow<Double?>
}

/**
 * Клас локальної бази даних Room для газової теплової електростанції.
 */
@Database(entities = [ThermalRecord::class], version = 1, exportSchema = false)
abstract class ThermalAppDatabase : RoomDatabase() {
    abstract fun thermalRecordDao(): ThermalRecordDao

    companion object {
        @Volatile
        private var INSTANCE: ThermalAppDatabase? = null

        fun getInstance(context: Context): ThermalAppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ThermalAppDatabase::class.java,
                    "thermal_station_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

/**
 * Репозиторій, який інкапсулює доступ до Room DAO.
 */
class ThermalRepository(private val dao: ThermalRecordDao) {
    val allRecords: Flow<List<ThermalRecord>> = dao.getAllRecords()
    val averagePower: Flow<Double?> = dao.getAveragePower()

    suspend fun insertRecord(record: ThermalRecord) = dao.insert(record)
    suspend fun deleteRecord(record: ThermalRecord) = dao.delete(record)
}