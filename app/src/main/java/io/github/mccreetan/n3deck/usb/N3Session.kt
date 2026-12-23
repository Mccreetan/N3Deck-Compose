package io.github.mccreetan.n3deck.usb

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import io.github.mccreetan.n3deck.protocol.N3Event
import io.github.mccreetan.n3deck.protocol.N3Protocol
import io.github.mccreetan.n3deck.service.N3ConnectionService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Owns the USB HID transport for the one N3 we support.
 *
 * Writes are serialized by [ioLock] and run on the caller's background thread.
 * The vendor HID interface exposes interrupt endpoints; Android's usbfs layer
 * accepts bulkTransfer on them (the same approach used by desktop HID stacks
 * for this report layout). No report-ID byte is written on the raw USB path.
 */
object N3Session {
    private const val TAG = "N3Session"
    private const val ACTION_PERMISSION = "io.github.mccreetan.n3deck.USB_PERMISSION"
    private const val WRITE_TIMEOUT_MS = 1200
    private const val READ_TIMEOUT_MS = 80
    private const val IDLE_REFRESH_MS = 1_150L
    private const val HEARTBEAT_MS = 10_000L

    private lateinit var appContext: Context
    private val mainHandler = Handler(Looper.getMainLooper())
    private val _state = MutableStateFlow<N3ConnectionState>(N3ConnectionState.Disconnected)
    val state: StateFlow<N3ConnectionState> = _state.asStateFlow()
    private val _sleeping = MutableStateFlow(false)
    val sleeping: StateFlow<Boolean> = _sleeping.asStateFlow()

    @Volatile
    var eventListener: ((N3Event) -> Unit)? = null
    @Volatile
    var autoConnectProvider: () -> Boolean = { true }

    private val usbManager: UsbManager by lazy { appContext.getSystemService(Context.USB_SERVICE) as UsbManager }
    private val ioLock = Any()
    private val stateLock = Any()

    private var connection: UsbDeviceConnection? = null
    private var outEndpoint: UsbEndpoint? = null
    private var inEndpoint: UsbEndpoint? = null
    private var activeInterface: UsbInterface? = null
    private var activeDevice: UsbDevice? = null
    private var readerThread: Thread? = null
    @Volatile private var reading = false
    private var ioScopeJob = SupervisorJob()
    private val ioScope = CoroutineScope(Dispatchers.IO + ioScopeJob)
    private var heartbeatJob: Job? = null
    private var idleJob: Job? = null
    private val lastTiles = LinkedHashMap<Int, ByteArray>()
    private var idleCursor = 0
    @Volatile private var lastWriteAt = 0L
    @Volatile private var receiverRegistered = false

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_PERMISSION -> {
                    val device = extractDevice(intent)
                    val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                    if (granted && device != null) {
                        connect(device)
                    } else {
                        val name = device?.let { safeName(it) } ?: "N3"
                        _state.value = N3ConnectionState.PermissionDenied(name)
                    }
                }
                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    val device = extractDevice(intent) ?: return
                    if (isTarget(device) && autoConnectProvider()) connect(device)
                }
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    val device = extractDevice(intent) ?: return
                    if (device.deviceId == activeDevice?.deviceId) {
                        closeResources(notifyDevice = false)
                        _state.value = N3ConnectionState.Disconnected
                    }
                }
            }
        }
    }

    fun initialize(context: Context) {
        appContext = context.applicationContext
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(ACTION_PERMISSION)
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }
        ContextCompat.registerReceiver(appContext, usbReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        receiverRegistered = true
    }

    fun isTarget(device: UsbDevice?): Boolean =
        device != null && device.vendorId == N3Protocol.VENDOR_ID && device.productId == N3Protocol.PRODUCT_ID

    fun findDevice(): UsbDevice? =
        runCatching { usbManager.deviceList.values.firstOrNull { isTarget(it) } }.getOrNull()

    /** Called whenever the app comes to the foreground. */
    fun refreshConnection() {
        val device = findDevice()
        if (device == null) {
            if (_state.value is N3ConnectionState.Error || _state.value is N3ConnectionState.PermissionDenied) {
                _state.value = N3ConnectionState.Disconnected
            }
            return
        }
        when (_state.value) {
            is N3ConnectionState.Connected -> if (activeDevice?.deviceId != device.deviceId) connect(device)
            is N3ConnectionState.AwaitingPermission, is N3ConnectionState.Connecting -> Unit
            else -> if (usbManager.hasPermission(device)) connect(device) else if (autoConnectProvider()) requestPermission(device)
        }
    }

    /** Explicit "connect" button: always asks for permission when needed. */
    fun userConnect() {
        val device = findDevice()
        if (device == null) {
            _state.value = N3ConnectionState.Error("未检测到 N3，请通过 OTG 连接后重试")
            return
        }
        if (usbManager.hasPermission(device)) connect(device) else requestPermission(device)
    }

    fun userDisconnect() {
        closeResources(notifyDevice = true)
        _state.value = N3ConnectionState.Disconnected
    }

    fun requestPermission(device: UsbDevice? = findDevice()) {
        val target = device ?: return
        if (_state.value is N3ConnectionState.Connected || _state.value is N3ConnectionState.Connecting) return
        val name = safeName(target)
        _state.value = N3ConnectionState.AwaitingPermission(name)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        val intent = Intent(ACTION_PERMISSION).setPackage(appContext.packageName)
        val pi = PendingIntent.getBroadcast(appContext, 0, intent, flags)
        try {
            usbManager.requestPermission(target, pi)
        } catch (t: Throwable) {
            Log.e(TAG, "requestPermission failed", t)
            _state.value = N3ConnectionState.Error("无法发起 USB 授权请求：${t.message ?: "未知错误"}")
        }
    }

    fun connect(device: UsbDevice) {
        if (!isTarget(device)) return
        val current = _state.value
        if (current is N3ConnectionState.Connecting && activeDevice?.deviceId == device.deviceId) return
        if (current is N3ConnectionState.Connected && activeDevice?.deviceId == device.deviceId) return
        synchronized(stateLock) {
            closeResources(notifyDevice = false)
            activeDevice = device
            _state.value = N3ConnectionState.Connecting(safeName(device))
        }
        Thread({ doConnect(device) }, "n3-usb-connect").start()
    }

    private fun doConnect(device: UsbDevice) {
        val conn = try {
            usbManager.openDevice(device)
        } catch (t: Throwable) {
            Log.e(TAG, "openDevice", t)
            null
        }
        if (conn == null) {
            fail("无法打开 N3 USB 设备，请重新插拔后再试", device)
            return
        }
        val endpoints = findVendorEndpoints(device)
        if (endpoints == null) {
            runCatching { conn.close() }
            fail("N3 描述符异常：未找到可用的 HID 通信端点", device)
            return
        }
        val (iface, outEp, inEp) = endpoints
        val claimed = try {
            conn.claimInterface(iface, true)
        } catch (t: Throwable) {
            Log.e(TAG, "claimInterface", t)
            false
        }
        if (!claimed) {
            runCatching { conn.close() }
            fail("系统拒绝了 N3 的 HID 接口占用，请断开电脑端 StreamDock 软件后重试", device)
            return
        }
        synchronized(ioLock) {
            connection = conn
            activeInterface = iface
            activeDevice = device
            outEndpoint = outEp
            inEndpoint = inEp
            lastTiles.clear()
            idleCursor = 0
            lastWriteAt = 0L
        }
        _sleeping.value = false
        val serial = runCatching { device.serialNumber }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: "N3-${device.deviceId}"
        _state.value = N3ConnectionState.Connected(
            serial = serial,
            deviceName = safeName(device),
            connectedAt = System.currentTimeMillis()
        )
        reading = true
        readerThread = Thread({ readLoop(conn, inEp) }, "n3-usb-reader").also { it.start() }
        startKeepAliveJobs(conn)
        mainHandler.post { startConnectionService() }
    }

    private fun fail(message: String, device: UsbDevice? = activeDevice) {
        if (device != null && activeDevice?.deviceId != device.deviceId) return
        closeResources(notifyDevice = false)
        _state.value = N3ConnectionState.Error(message)
    }

    private fun startConnectionService() {
        if (_state.value !is N3ConnectionState.Connected) return
        try {
            val intent = Intent(appContext, N3ConnectionService::class.java)
            ContextCompat.startForegroundService(appContext, intent)
        } catch (t: Throwable) {
            // The link stays usable while N3Deck is in the foreground; FGS is best-effort.
            Log.w(TAG, "Unable to start connection service", t)
        }
    }

    private fun stopConnectionService() {
        runCatching { appContext.stopService(Intent(appContext, N3ConnectionService::class.java)) }
    }

    /** The service was destroyed by the system; release the device to avoid a half-live link. */
    fun onConnectionServiceDestroyed() {
        if (_state.value is N3ConnectionState.Connected) {
            closeResources(notifyDevice = false)
            _state.value = N3ConnectionState.Disconnected
        }
    }

    private fun findVendorEndpoints(device: UsbDevice): Triple<UsbInterface, UsbEndpoint, UsbEndpoint>? {
        for (index in 0 until device.interfaceCount) {
            val intf = device.getInterface(index)
            if (intf.interfaceClass != UsbConstants.USB_CLASS_HID || intf.endpointCount < 2) continue
            var input: UsbEndpoint? = null
            var output: UsbEndpoint? = null
            for (e in 0 until intf.endpointCount) {
                val endpoint = intf.getEndpoint(e)
                val transferOk = endpoint.type == UsbConstants.USB_ENDPOINT_XFER_INT ||
                    endpoint.type == UsbConstants.USB_ENDPOINT_XFER_BULK
                if (!transferOk) continue
                if (endpoint.direction == UsbConstants.USB_DIR_IN) {
                    if (input == null || endpoint.maxPacketSize > input.maxPacketSize) input = endpoint
                } else {
                    if (output == null || endpoint.maxPacketSize > output.maxPacketSize) output = endpoint
                }
            }
            if (input != null && output != null) return Triple(intf, output, input)
        }
        return null
    }

    private fun readLoop(conn: UsbDeviceConnection, endpoint: UsbEndpoint) {
        try {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_URGENT_AUDIO)
        } catch (_: Throwable) {
        }
        val buffer = ByteArray(N3Protocol.REPORT_IN)
        while (reading && connection === conn) {
            val count = try {
                conn.bulkTransfer(endpoint, buffer, buffer.size, READ_TIMEOUT_MS)
            } catch (t: Throwable) {
                if (reading && connection === conn) Log.w(TAG, "read failed", t)
                -1
            }
            if (count > 0) {
                val packet = buffer.copyOf(count)
                val event = N3Protocol.decodeInput(packet)
                if (event != null && event !is N3Event.Unknown) {
                    mainHandler.post { eventListener?.invoke(event) }
                } else if (event is N3Event.Unknown) {
                    Log.d(TAG, "Unknown N3 event: ${event.code} / ${event.state}")
                }
            }
        }
    }

    private fun startKeepAliveJobs(conn: UsbDeviceConnection) {
        heartbeatJob?.cancel()
        idleJob?.cancel()
        heartbeatJob = ioScope.launch {
            while (isActive && connection === conn) {
                delay(HEARTBEAT_MS)
                if (connection !== conn) break
                sendCommand(N3Protocol.heartbeat())
            }
        }
        idleJob = ioScope.launch {
            while (isActive && connection === conn) {
                delay(220)
                if (connection !== conn) break
                if (_sleeping.value) continue
                val elapsed = SystemClock.elapsedRealtime() - lastWriteAt
                if (lastWriteAt == 0L || elapsed < IDLE_REFRESH_MS) continue
                var stop = false
                synchronized(ioLock) {
                    if (connection !== conn) {
                        stop = true
                    } else {
                        val keys = lastTiles.keys.toList()
                        if (keys.isNotEmpty()) {
                            val key = keys[Math.floorMod(idleCursor++, keys.size)]
                            val jpeg = lastTiles[key]
                            if (jpeg != null) {
                                val ok = sendKeyImageLocked(key, jpeg) && sendLocked(N3Protocol.refresh())
                                if (!ok) stop = true
                            }
                        }
                    }
                }
                if (stop) break
            }
        }
    }

    private fun extractDevice(intent: Intent): UsbDevice? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
        }
    } catch (_: Throwable) {
        null
    }

    private fun safeName(device: UsbDevice): String = runCatching {
        device.productName?.takeIf { it.isNotBlank() } ?: device.deviceName.substringAfterLast('/').let { "N3 · $it" }
    }.getOrDefault("Stream Dock N3")

    private fun closeResources(notifyDevice: Boolean) {
        val oldConn: UsbDeviceConnection?
        val oldOut: UsbEndpoint?
        val oldInterface: UsbInterface?
        synchronized(ioLock) {
            reading = false
            oldConn = connection
            oldOut = outEndpoint
            oldInterface = activeInterface
            if (notifyDevice && oldConn != null && oldOut != null) {
                runCatching {
                    oldConn.bulkTransfer(oldOut, N3Protocol.disconnectNotice(), N3Protocol.REPORT_OUT, 250)
                }
            }
            connection = null
            outEndpoint = null
            inEndpoint = null
            activeInterface = null
            lastTiles.clear()
        }
        activeDevice = null
        heartbeatJob?.cancel()
        idleJob?.cancel()
        heartbeatJob = null
        idleJob = null
        if (oldConn != null) {
            runCatching { oldInterface?.let { oldConn.releaseInterface(it) } }
            runCatching { oldConn.close() }
        }
        _sleeping.value = false
        stopConnectionService()
    }

    /** Must be called with [ioLock] held. */
    private fun sendLocked(report: ByteArray): Boolean {
        val conn = connection ?: return false
        val endpoint = outEndpoint ?: return false
        val packet = if (report.size == N3Protocol.REPORT_OUT) report else report.copyOf(N3Protocol.REPORT_OUT)
        return try {
            val written = conn.bulkTransfer(endpoint, packet, packet.size, WRITE_TIMEOUT_MS)
            if (written == packet.size) {
                lastWriteAt = SystemClock.elapsedRealtime()
                true
            } else {
                fail("N3 写入失败（$written），请重新插拔设备")
                false
            }
        } catch (t: Throwable) {
            Log.e(TAG, "bulkTransfer OUT failed", t)
            fail("N3 USB 通信中断，请重新插拔设备")
            false
        }
    }

    /** Must be called with [ioLock] held. */
    private fun sendKeyImageLocked(key: Int, jpeg: ByteArray): Boolean {
        if (jpeg.isEmpty()) return false
        if (!sendLocked(N3Protocol.keyImageHeader(key, jpeg.size))) return false
        var offset = 0
        while (offset < jpeg.size) {
            if (!sendLocked(N3Protocol.imageChunk(jpeg, offset))) return false
            offset += N3Protocol.REPORT_OUT
        }
        return true
    }

    fun sendCommand(report: ByteArray): Boolean = synchronized(ioLock) { sendLocked(report) }

    /** Replay the vendor app's connect handshake: wake, light, QUCMD, light again, heartbeat. */
    fun handshake(brightness: Int): Boolean = synchronized(ioLock) {
        if (connection == null) return false
        try {
            val ok = sendLocked(N3Protocol.wake()) &&
                sendLocked(N3Protocol.brightness(brightness)) &&
                sendLocked(N3Protocol.deviceConfig()) &&
                sendLocked(N3Protocol.brightness(brightness)) &&
                sendLocked(N3Protocol.heartbeat())
            _sleeping.value = false
            ok
        } catch (t: Throwable) {
            // A malformed protocol frame must show a recoverable USB error, never crash the UI.
            Log.e(TAG, "Handshake failed", t)
            fail("N3 握手失败：${t.javaClass.simpleName}: ${t.message ?: "未知错误"}")
            false
        }
    }

    /** Surface an unrecoverable transport/render error in the UI without killing the process. */
    fun reportError(message: String) {
        fail(message)
    }

    /**
     * Send all six key JPEGs as one atomic protocol sequence, then STP.
     * JPEGs must already be 64×64, pre-rotated 90° clockwise for the N3 LCDs.
     */
    fun uploadTiles(jpegs: Map<Int, ByteArray>, refresh: Boolean = true, brightness: Int? = null): Boolean =
        synchronized(ioLock) {
            val conn = connection ?: return false
            if (_sleeping.value) return true
            if (brightness != null) {
                if (!sendLocked(N3Protocol.brightness(brightness))) return false
            }
            for (key in N3Protocol.IMAGE_KEYS) {
                val jpeg = jpegs[key] ?: continue
                if (!sendKeyImageLocked(key, jpeg)) return false
                lastTiles[key] = jpeg
            }
            lastWriteAt = SystemClock.elapsedRealtime()
            if (refresh) {
                if (!sendLocked(N3Protocol.refresh())) return false
            } else {
                conn.hashCode()
            }
            true
        }

    fun setBrightness(percent: Int): Boolean = sendCommand(N3Protocol.brightness(percent))

    /** Returns true if the device is now asleep. */
    fun setSleeping(sleep: Boolean): Boolean {
        synchronized(ioLock) {
            if (connection == null) return _sleeping.value
            val ok = if (sleep) sendLocked(N3Protocol.sleep()) else {
                sendLocked(N3Protocol.wake()) && sendLocked(N3Protocol.heartbeat())
            }
            if (ok) _sleeping.value = sleep
            return _sleeping.value
        }
    }

    fun refresh(): Boolean = sendCommand(N3Protocol.refresh())

    fun clearAll(): Boolean = sendCommand(N3Protocol.clearAll())

    fun clearKey(key: Int): Boolean = sendCommand(N3Protocol.clearKey(key))
}
