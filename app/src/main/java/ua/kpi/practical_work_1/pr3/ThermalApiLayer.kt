package ua.kpi.practical_work_1.pr3

import android.content.Context
import android.util.Base64
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

// ===================== JSON-моделі (Gson) =====================
data class GasForecast(
    @SerializedName("id") val id: Int,
    @SerializedName("day") val day: String,
    @SerializedName("predicted_power_mw") val predictedPowerMw: Double,
    @SerializedName("gas_flow_m3h") val gasFlowM3h: Int
)

data class GasStationDto(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("location") val location: String,
    @SerializedName("capacity_mw") val capacityMw: Double
)

data class StationStatsDto(
    @SerializedName("station_id") val stationId: Int,
    @SerializedName("average_power_mw") val averagePowerMw: Double,
    @SerializedName("average_gas_m3h") val averageGasM3h: Int,
    @SerializedName("efficiency_percent") val efficiencyPercent: Double
)

data class LoginRequest(
    @SerializedName("username") val username: String,
    @SerializedName("password") val password: String
)

data class LoginResponse(
    @SerializedName("token") val token: String,
    @SerializedName("role") val role: String,
    @SerializedName("expires_in_sec") val expiresInSec: Int
)

data class ProtectedMessage(
    @SerializedName("message") val message: String,
    @SerializedName("role") val role: String
)

data class TodayThermalForecast(
    @SerializedName("date") val date: String,
    @SerializedName("power_mw") val powerMw: Int,
    @SerializedName("gas_flow_m3h") val gasFlowM3h: Int,
    @SerializedName("status") val status: String
)

// ===================== Локальне збереження JWT-токена =====================
class TokenStorage(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("thermal_auth_prefs", Context.MODE_PRIVATE)

    fun saveSession(token: String, role: String) {
        prefs.edit()
            .putString("jwt_token", token)
            .putString("user_role", role)
            .apply()
    }

    fun getToken(): String? = prefs.getString("jwt_token", null)
    fun getRole(): String? = prefs.getString("user_role", null)

    fun clear() {
        prefs.edit().clear().apply()
    }
}

// ===================== ПЗ №11: OkHttp AuthInterceptor =====================
class AuthInterceptor(private val tokenStorage: TokenStorage) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val token = tokenStorage.getToken()
        val request = if (!token.isNullOrBlank()) {
            original.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            original
        }
        return chain.proceed(request)
    }
}

// ===================== Mocked REST API Interceptor (JSON для Retrofit/Gson) =====================
class MockThermalApiInterceptor : Interceptor {
    private val gson = Gson()
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    private val remoteForecasts = mutableListOf(
        GasForecast(1, "Понеділок", 225.0, 52400),
        GasForecast(2, "Вівторок", 260.5, 60800),
        GasForecast(3, "Середа", 195.0, 45600),
        GasForecast(4, "Четвер", 310.0, 72500)
    )

    private val stations = listOf(
        GasStationDto(1, "Київська ТЕЦ-5 (газовий блок)", "Київ", 700.0),
        GasStationDto(2, "Харківська ТЕЦ-5", "Харків", 540.0),
        GasStationDto(3, "Київська ТЕЦ-6", "Київ", 500.0)
    )

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val path = request.url.encodedPath
        val method = request.method
        val authHeader = request.header("Authorization")

        fun buildJsonResponse(code: Int, message: String, bodyObj: Any): Response {
            val json = if (bodyObj is String) bodyObj else gson.toJson(bodyObj)
            return Response.Builder()
                .code(code)
                .message(message)
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .body(json.toResponseBody(jsonType))
                .build()
        }

        // 1. ПЗ №9: CRUD прогнозів газової ТЕС
        if (path == "/forecasts" && method == "GET") {
            return buildJsonResponse(200, "OK", remoteForecasts)
        }
        if (path == "/forecasts" && method == "POST") {
            val buffer = okio.Buffer()
            request.body?.writeTo(buffer)
            val bodyStr = buffer.readUtf8()
            val item = gson.fromJson(bodyStr, GasForecast::class.java)
            val newId = (remoteForecasts.maxOfOrNull { it.id } ?: 0) + 1
            val created = item.copy(id = newId)
            remoteForecasts.add(created)
            return buildJsonResponse(201, "Created", created)
        }
        if (path.startsWith("/forecasts/") && method == "DELETE") {
            val id = path.substringAfterLast("/").toIntOrNull()
            remoteForecasts.removeAll { it.id == id }
            return buildJsonResponse(200, "OK", mapOf("deleted" to true))
        }

        // 2. ПЗ №10: REST API станцій та статистики
        if (path == "/stations" && method == "GET") {
            return buildJsonResponse(200, "OK", stations)
        }
        if (path.matches(Regex("/stations/\\d+/stats")) && method == "GET") {
            val id = path.split("/")[2].toIntOrNull() ?: 1
            val stats = when (id) {
                1 -> StationStatsDto(1, 512.4, 118500, 44.8)
                2 -> StationStatsDto(2, 398.2, 93200, 43.1)
                else -> StationStatsDto(3, 365.0, 86100, 42.5)
            }
            return buildJsonResponse(200, "OK", stats)
        }

        // 3. ПЗ №11: Токен-автентифікація (JWT/mocked token)
        if (path == "/login" && method == "POST") {
            val buffer = okio.Buffer()
            request.body?.writeTo(buffer)
            val req = gson.fromJson(buffer.readUtf8(), LoginRequest::class.java)
            val role = when {
                req.username == "admin" && req.password == "admin123" -> "ADMIN"
                req.username == "operator" && req.password == "user123" -> "USER"
                else -> null
            }
            return if (role != null) {
                val payload = Base64.encodeToString(
                    """{"sub":"${req.username}","role":"$role"}""".toByteArray(),
                    Base64.NO_WRAP or Base64.URL_SAFE
                )
                val jwt = "eyJhbGciOiJIUzI1NiJ9.$payload.tes_mock_sig"
                buildJsonResponse(200, "OK", LoginResponse(jwt, role, 3600))
            } else {
                buildJsonResponse(401, "Unauthorized", mapOf("error" to "Невірний логін або пароль"))
            }
        }
        if (path == "/protected" && method == "GET") {
            if (authHeader.isNullOrBlank() || !authHeader.startsWith("Bearer ")) {
                return buildJsonResponse(401, "Unauthorized", mapOf("error" to "Відсутній токен авторизації"))
            }
            val token = authHeader.removePrefix("Bearer ").trim()
            val role = if (token.contains("QURNSU4")) "ADMIN" else "USER"
            return buildJsonResponse(
                200,
                "OK",
                ProtectedMessage(
                    message = "Доступ дозволено! Активний диспетчерський канал ТЕС ($role).",
                    role = role
                )
            )
        }
        if (path == "/admin/stations" && method == "GET") {
            if (authHeader.isNullOrBlank() || !authHeader.contains("QURNSU4")) {
                return buildJsonResponse(403, "Forbidden", mapOf("error" to "Недостатньо прав (потрібна роль ADMIN)"))
            }
            return buildJsonResponse(200, "OK", stations)
        }

        // 4. ПЗ №12: Тестування мережевих помилок та retry
        if (path == "/forecast/today" && method == "GET") {
            return buildJsonResponse(
                200,
                "OK",
                TodayThermalForecast(
                    date = "2026-12-07",
                    powerMw = 278,
                    gasFlowM3h = 64900,
                    status = "Штатний режим газової ТЕС"
                )
            )
        }
        if (path.startsWith("/forecast/error/") && method == "GET") {
            val code = path.substringAfterLast("/").toIntOrNull() ?: 500
            val msg = when (code) {
                400 -> "Bad Request"
                404 -> "Not Found"
                500 -> "Internal Server Error"
                else -> "Error"
            }
            return buildJsonResponse(code, msg, mapOf("error" to "Simulated HTTP $code"))
        }

        return buildJsonResponse(404, "Not Found", mapOf("error" to "Endpoint not found"))
    }
}

// ===================== Retrofit API інтерфейс =====================
interface ThermalApiService {
    @GET("forecasts")
    suspend fun getForecasts(): List<GasForecast>

    @POST("forecasts")
    suspend fun addForecast(@Body forecast: GasForecast): GasForecast

    @DELETE("forecasts/{id}")
    suspend fun deleteForecast(@Path("id") id: Int): retrofit2.Response<Unit>

    @GET("stations")
    suspend fun getStations(): List<GasStationDto>

    @GET("stations/{id}/stats")
    suspend fun getStationStats(@Path("id") id: Int): StationStatsDto

    @POST("login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @GET("protected")
    suspend fun getProtectedData(): ProtectedMessage

    @GET("admin/stations")
    suspend fun getAdminStations(): List<GasStationDto>

    @GET("forecast/today")
    suspend fun getTodayForecast(): TodayThermalForecast

    @GET("forecast/error/{code}")
    suspend fun simulateError(@Path("code") code: Int): TodayThermalForecast
}

// ===================== Єдиний клієнт Retrofit + OkHttp + Gson =====================
object ThermalRetrofitClient {
    private const val BASE_URL = "https://api.thermal-tes.local/"
    private val mockInterceptor = MockThermalApiInterceptor()

    fun createService(context: Context): ThermalApiService {
        val tokenStorage = TokenStorage(context)
        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenStorage))
            .addInterceptor(mockInterceptor)
            .build()

        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ThermalApiService::class.java)
    }
}