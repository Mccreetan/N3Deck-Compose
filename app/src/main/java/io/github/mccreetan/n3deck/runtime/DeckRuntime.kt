package io.github.mccreetan.n3deck.runtime

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.os.BatteryManager
import android.util.Log
import io.github.mccreetan.n3deck.accessibility.N3AccessibilityService
import io.github.mccreetan.n3deck.action.ActionExecutor
import io.github.mccreetan.n3deck.action.ActionResult
import io.github.mccreetan.n3deck.action.DockActionCallbacks
import io.github.mccreetan.n3deck.data.DeckRepository
import io.github.mccreetan.n3deck.model.ActionConfig
import io.github.mccreetan.n3deck.model.ActionType
import io.github.mccreetan.n3deck.model.ControlId
import io.github.mccreetan.n3deck.model.DeckProfile
import io.github.mccreetan.n3deck.protocol.N3Event
import io.github.mccreetan.n3deck.protocol.toControl
import io.github.mccreetan.n3deck.render.RenderInputs
import io.github.mccreetan.n3deck.render.TileRenderer
import io.github.mccreetan.n3deck.render.WeatherInfo
import io.github.mccreetan.n3deck.usb.N3ConnectionState
import io.github.mccreetan.n3deck.usb.N3Session
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.roundToInt

data class ActivityLogEntry(
    val id: Long,
    val timestamp: Long,
    val controlTitle: String,
    val actionTitle: String,
    val glyph: String,
    val success: Boolean,
    val message: String
)

/**
 * Application-scoped host runtime. It survives Activity recreation and keeps
 * processing N3 events while the USB foreground service holds the link.
 */
class DeckRuntime(
    private val appContext: Context,
    val repository: DeckRepository
) : DockActionCallbacks {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val executor = ActionExecutor(appContext)
    private val batteryManager = appContext.getSystemService(BatteryManager::class.java)
    private val handshakeMutex = Mutex()
    private val weatherMutex = Mutex()
    private val geoCache = ConcurrentHashMap<String, Geo>()
    private val logIds = AtomicLong(0)
    private var handshakeDoneAt = 0L
    @Volatile private var lastJpegs: Map<Int, ByteArray> = emptyMap()
    /** Set by the resumed Activity; lets the executor ask for camera access interactively. */
    @Volatile var cameraPermissionRequester: (() -> Unit)? = null
        set(value) {
            field = value
            executor.cameraPermissionRequester = value
        }

    private val _previews = MutableStateFlow<Map<Int, Bitmap>>(emptyMap())
    val previews: StateFlow<Map<Int, Bitmap>> = _previews.asStateFlow()
    private val _activityLog = MutableStateFlow<List<ActivityLogEntry>>(emptyList())
    val activityLog: StateFlow<List<ActivityLogEntry>> = _activityLog.asStateFlow()
    private val _weather = MutableStateFlow<Map<String, WeatherInfo>>(emptyMap())
    val weather: StateFlow<Map<String, WeatherInfo>> = _weather.asStateFlow()
    private val _weatherErrors = MutableStateFlow<Map<String, String>>(emptyMap())
    val weatherErrors: StateFlow<Map<String, String>> = _weatherErrors.asStateFlow()
    private val _accessibilityReady = MutableStateFlow(checkAccessibility())
    val accessibilityReady: StateFlow<Boolean> = _accessibilityReady.asStateFlow()

    private val clock = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1_000)
        }
    }

    init {
        executor.callbacks = this
        executor.onLog = { control, action, result -> logResult(control, action, result) }
        N3Session.eventListener = { event -> handleEvent(event) }
        scope.launch { renderLoop() }
        scope.launch { weatherLoop() }
        scope.launch {
            while (true) {
                val ready = checkAccessibility()
                if (_accessibilityReady.value != ready) _accessibilityReady.value = ready
                delay(800)
            }
        }
    }

    private fun checkAccessibility(): Boolean =
        N3AccessibilityService.isEnabled(appContext) && N3AccessibilityService.instance != null

    fun refreshAccessibilityStatus() {
        _accessibilityReady.value = checkAccessibility()
    }

    private fun handleEvent(event: N3Event) {
        val control = event.toControl() ?: return
        val profile = repository.store.value.active()
        executor.perform(profile.action(control), control)
    }

    /** Actions bound to "test" in the editor or diagnostics can reuse the executor. */
    fun testAction(action: ActionConfig) {
        executor.perform(action, null)
    }

    fun onCameraPermissionResult(granted: Boolean) {
        executor.onCameraPermissionResult(granted)
    }

    private fun logResult(control: ControlId?, action: ActionConfig, result: ActionResult) {
        val entry = ActivityLogEntry(
            id = logIds.incrementAndGet(),
            timestamp = System.currentTimeMillis(),
            controlTitle = control?.title ?: "动作测试",
            actionTitle = action.label.ifBlank { action.type.displayName },
            glyph = action.glyph.ifBlank { action.type.glyph },
            success = result.success,
            message = result.message.ifBlank {
                if (result.success) "已执行" else "执行失败"
            }
        )
        _activityLog.update { old -> (listOf(entry) + old).take(MAX_LOG) }
    }

    fun clearLog() {
        _activityLog.value = emptyList()
    }

    private data class RenderTrigger(
        val profile: DeckProfile,
        val minute: Long,
        val day: Long,
        val battery: Int,
        val charging: Boolean,
        val brightness: Int,
        val weather: Map<String, WeatherInfo>,
        val connected: Boolean
    )

    private suspend fun renderLoop() {
        combine(clock, repository.store, N3Session.state, _weather) { now, store, state, weather ->
            val (battery, charging) = readBattery()
            RenderTrigger(
                profile = store.active(),
                minute = now / 60_000L,
                day = now / 86_400_000L,
                battery = battery,
                charging = charging,
                brightness = store.brightness,
                weather = weather,
                connected = state is N3ConnectionState.Connected
            )
        }.distinctUntilChanged().collectLatest { trigger ->
            try {
                renderAndUpload(trigger)
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                Log.e(TAG, "Render/upload failed", t)
                N3Session.reportError("N3 画面同步失败：${t.javaClass.simpleName}: ${t.message ?: "未知错误"}")
            }
        }
    }

    private suspend fun renderAndUpload(trigger: RenderTrigger) {
        val profile = trigger.profile
        val bindings = ControlId.entries.associateWith { profile.action(it) }
        val inputs = RenderInputs(
            now = System.currentTimeMillis(),
            batteryPercent = trigger.battery,
            charging = trigger.charging,
            weather = null
        )
        val (bitmaps, jpegs) = withContext(Dispatchers.Default) {
            val tiles = LinkedHashMap<Int, Bitmap>()
            for (key in 1..6) {
                val control = ControlId.forLcdKey(key) ?: continue
                val action = bindings[control] ?: ActionConfig()
                val weather = if (action.type == ActionType.WEATHER) {
                    trigger.weather[cityKey(action.text)]
                } else null
                tiles[key] = TileRenderer.renderKey(action, inputs.copy(weather = weather))
            }
            val encoded = tiles.mapValues { (_, bitmap) -> TileRenderer.encodeKeyJpeg(bitmap) }
            tiles to encoded
        }
        _previews.value = bitmaps
        lastJpegs = jpegs
        if (!trigger.connected) return
        val connected = N3Session.state.value as? N3ConnectionState.Connected ?: return
        ensureHandshake(connected, trigger.brightness)
        if (N3Session.state.value !is N3ConnectionState.Connected) return
        if (N3Session.sleeping.value) return
        withContext(Dispatchers.IO) {
            N3Session.uploadTiles(jpegs, refresh = true, brightness = trigger.brightness)
        }
    }

    private suspend fun ensureHandshake(connected: N3ConnectionState.Connected, brightness: Int) {
        if (handshakeDoneAt == connected.connectedAt) return
        handshakeMutex.withLock {
            if (handshakeDoneAt == connected.connectedAt) return
            val ok = withContext(Dispatchers.IO) {
                val result = N3Session.handshake(brightness)
                if (result) delay(70)
                result
            }
            if (ok) handshakeDoneAt = connected.connectedAt
        }
    }

    private fun readBattery(): Pair<Int, Boolean> {
        val sticky = runCatching {
            appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = sticky?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = sticky?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val percent = if (level >= 0 && scale > 0) level * 100 / scale
        else runCatching { batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) }.getOrDefault(0)
        val status = sticky?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL ||
            runCatching { batteryManager.isCharging }.getOrDefault(false)
        return percent.coerceIn(0, 100) to charging
    }

    // ---------------------------------------------------------------------
    // DockActionCallbacks
    // ---------------------------------------------------------------------

    override fun adjustDockBrightness(delta: Int): String {
        val next = (repository.store.value.brightness + delta).coerceIn(0, 100)
        repository.setBrightness(next)
        val sent = N3Session.state.value is N3ConnectionState.Connected && N3Session.setBrightness(next)
        return if (sent) "N3 亮度已调至 $next%" else "亮度已设为 $next%（N3 未连接）"
    }

    override fun toggleDockSleep(): String {
        if (N3Session.state.value !is N3ConnectionState.Connected) return "N3 未连接"
        val target = !N3Session.sleeping.value
        val nowSleeping = N3Session.setSleeping(target)
        if (nowSleeping) return "N3 已息屏，再触发一次即可唤醒"
        scope.launch {
            withContext(Dispatchers.IO) {
                delay(60)
                val jpegs = lastJpegs
                if (jpegs.isNotEmpty() && N3Session.state.value is N3ConnectionState.Connected) {
                    N3Session.uploadTiles(jpegs, refresh = true, brightness = repository.store.value.brightness)
                }
            }
        }
        return "N3 已唤醒，画面正在恢复"
    }

    override fun cycleScene(offset: Int): String {
        val store = repository.store.value
        if (store.profiles.size <= 1) return "只有一个场景，可在「场景」页新建或套用模板"
        repository.switchSceneBy(offset)
        return "已切换到「${repository.store.value.active().name}」"
    }

    override fun openScene(profileId: String): String {
        val store = repository.store.value
        val target = store.profiles.firstOrNull { it.id == profileId }
            ?: return "目标场景不存在或已被删除，请在编辑页重新指定"
        if (store.activeProfileId == target.id) return "当前已经是「${target.name}」"
        repository.setActiveProfile(target.id)
        return "已切换到「${target.name}」"
    }

    override fun weatherSummary(city: String): String? {
        val key = cityKey(city)
        scope.launch { refreshWeather(key, force = true) }
        return _weather.value[key]?.let { "${it.city} ${it.temperatureC}°C · ${it.description}" }
    }

    /** Manual refresh from the action editor while a weather tile is being configured. */
    fun refreshWeatherNow(city: String) {
        val key = cityKey(city)
        scope.launch { refreshWeather(key, force = true) }
    }

    // ---------------------------------------------------------------------
    // Weather (Open-Meteo, free without API key)
    // ---------------------------------------------------------------------

    private data class Geo(val latitude: Double, val longitude: Double)

    private suspend fun weatherLoop() {
        repository.store
            .map { store ->
                store.profiles.flatMap { profile ->
                    profile.bindings.values.filter { it.type == ActionType.WEATHER }
                        .map { cityKey(it.text) }
                }.distinct()
            }
            .distinctUntilChanged()
            .collectLatest { cities ->
                if (cities.isEmpty()) return@collectLatest
                while (true) {
                    cities.forEach { refreshWeather(it, force = true) }
                    delay(15 * 60_000L)
                }
            }
    }

    private suspend fun refreshWeather(key: String, force: Boolean = false) {
        if (!force && _weather.value.containsKey(key)) return
        weatherMutex.withLock {
            if (!force && _weather.value.containsKey(key)) return
            val geo = geoCache[key] ?: withContext(Dispatchers.IO) {
                runCatching { geocode(key) }.getOrNull()
            }?.also { geoCache[key] = it }
            if (geo == null) {
                _weatherErrors.update { it + (key to "未能找到该城市，请填写城市名，如「北京」或「Shanghai」") }
                return
            }
            val info = withContext(Dispatchers.IO) {
                runCatching { fetchWeather(key, geo) }.getOrNull()
            }
            if (info != null) {
                _weather.update { it + (key to info) }
                _weatherErrors.update { it - key }
            } else {
                _weatherErrors.update { it + (key to "天气服务暂不可用，请检查网络后重试") }
            }
        }
    }

    private fun geocode(city: String): Geo? {
        val encoded = URLEncoder.encode(city, "UTF-8")
        val body = httpGet("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=zh&format=json")
        val results = JSONObject(body).optJSONArray("results") ?: return null
        if (results.length() == 0) return null
        val first = results.getJSONObject(0)
        return Geo(first.getDouble("latitude"), first.getDouble("longitude"))
    }

    private fun fetchWeather(city: String, geo: Geo): WeatherInfo {
        val url = "https://api.open-meteo.com/v1/forecast?latitude=${geo.latitude}" +
            "&longitude=${geo.longitude}&current=temperature_2m,weather_code,is_day&timezone=auto&forecast_days=1"
        val current = JSONObject(httpGet(url)).getJSONObject("current")
        return WeatherInfo(
            city = city,
            temperatureC = current.getDouble("temperature_2m").roundToInt(),
            weatherCode = current.optInt("weather_code", 2),
            isDay = current.optInt("is_day", 1) == 1
        )
    }

    private fun httpGet(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = 6_000
        connection.readTimeout = 8_000
        connection.instanceFollowRedirects = true
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("User-Agent", "N3Deck/1.0 (Android)")
        return try {
            val code = connection.responseCode
            if (code !in 200..299) error("HTTP $code")
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun cityKey(raw: String): String =
        raw.trim().ifBlank { "北京" }.lowercase(Locale.ROOT)

    companion object {
        private const val TAG = "DeckRuntime"
        private const val MAX_LOG = 36
    }
}
