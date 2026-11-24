package com.leteciel.control

import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbDevice
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.leteciel.control.usb.ProductKind
import com.leteciel.control.usb.UsbController
import com.leteciel.control.usb.UsbProtocol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class ConnectionStatus { Disconnected, RequestingPermission, Connecting, Connected, Error }

data class ControlUiState(
    val status: ConnectionStatus = ConnectionStatus.Disconnected,
    val product: ProductKind = ProductKind.Unknown,
    val firmware: String? = null,
    val volume: Int = 24,
    val balance: Int = 0,
    val filter: Int = 1,
    val gainHigh: Boolean = false,
    val dacClassH: Boolean = false,
    val led: Int = 0,
    val depop: Boolean = false,
    val hvc: Boolean = false,
    val demo: Boolean = false,
    val themeMode: Int = 0,
    val dynamicColor: Boolean = true,
    val messageRes: Int? = null,
    val messageId: Long = 0L,
    /** Raw 0xA2 / 0xA3 / 0xA4 answers, shown in the diagnostics panel. */
    val rawVolume: String = "",
    val rawInfo: String = "",
    val rawInfo2: String = "",
    /** Firmware model does not report these fields; keep the value the user picked. */
    val unconfirmed: Set<String> = emptySet(),
) {
    val isActive: Boolean get() = status == ConnectionStatus.Connected
    val canControl: Boolean get() = demo || status == ConnectionStatus.Connected
}

class ControlViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val controller = UsbController(application)

    private val _state = MutableStateFlow(
        ControlUiState(
            volume = prefs.getInt(KEY_VOLUME, 24),
            balance = prefs.getInt(KEY_BALANCE, 0),
            filter = prefs.getInt(KEY_FILTER, 1),
            gainHigh = prefs.getBoolean(KEY_GAIN, false),
            led = prefs.getInt(KEY_LED, 0),
            depop = prefs.getBoolean(KEY_DEPOP, false),
            dacClassH = prefs.getBoolean(KEY_DAC, false),
            hvc = prefs.getBoolean(KEY_HVC, false),
            demo = prefs.getBoolean(KEY_DEMO, false),
            themeMode = prefs.getInt(KEY_THEME, 0),
            dynamicColor = prefs.getBoolean(
                KEY_DYNAMIC,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
            ),
        ),
    )
    val state: StateFlow<ControlUiState> = _state.asStateFlow()

    /** Every USB transaction runs on this single thread: no concurrent control transfers. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val io = Dispatchers.IO.limitedParallelism(1)
    private val mutex = Mutex()
    private val volumeChannel = Channel<Int>(Channel.CONFLATED)

    private var attachedDevice: UsbDevice? = null
    private var pollJob: Job? = null
    private var consecutiveFailures = 0

    /** Last level we wrote or decoded; used to disambiguate the 0xA2 payload offset. */
    private var lastVolumeLevel: Int? = null
    /** field -> value the user asked for, cleared once the device reports it back. */
    private val intents = mutableMapOf<String, Int>()
    private val intentMisses = mutableMapOf<String, Int>()

    init {
        if (_state.value.demo) simulateDevice() else viewModelScope.launch(io) { tryConnect() }
        viewModelScope.launch(io) {
            for (first in volumeChannel) {
                var level = first
                delay(VOLUME_DEBOUNCE_MS)
                while (true) {
                    val next = volumeChannel.tryReceive().getOrNull() ?: break
                    level = next
                }
                writeFrame(UsbProtocol.volumeFrame(level))
            }
        }
    }

    // ---------------------------------------------------------------- connection

    fun reconnect() {
        viewModelScope.launch(io) {
            if (_state.value.demo) return@launch
            stopPolling()
            attachedDevice = null
            _state.update { it.copy(status = ConnectionStatus.Connecting) }
            tryConnect()
        }
    }

    private suspend fun tryConnect() {
        val device = controller.findDevice()
        if (device == null) {
            _state.update { it.copy(status = ConnectionStatus.Disconnected) }
            return
        }
        attachedDevice = device
        if (controller.hasPermission(device)) {
            connect(device)
        } else {
            _state.update { it.copy(status = ConnectionStatus.RequestingPermission) }
            runCatching { controller.requestPermission(device, permissionIntent()) }
                .onFailure {
                    _state.update {
                        it.copy(status = ConnectionStatus.Disconnected, messageRes = R.string.usb_permission_denied)
                    }
                }
        }
    }

    private fun permissionIntent(): PendingIntent {
        val context = getApplication<Application>()
        val intent = Intent(UsbProtocol.ACTION_USB_PERMISSION).setPackage(context.packageName)
        var flags = PendingIntent.FLAG_UPDATE_CURRENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) flags = flags or PendingIntent.FLAG_MUTABLE
        return PendingIntent.getBroadcast(context, PERMISSION_REQUEST_CODE, intent, flags)
    }

    private suspend fun connect(device: UsbDevice) {
        _state.update { it.copy(status = ConnectionStatus.Connecting) }
        val info = controller.describe(device)
        val frame = UsbProtocol.readFrame(UsbProtocol.READ_VERSION)
        val response = mutex.withLock { controller.transact(device, frame) }
        if (response == null || (response[2].toInt() and 0xFF) != UsbProtocol.RESP_VERSION) {
            _state.update {
                it.copy(status = ConnectionStatus.Error, messageRes = R.string.usb_comm_failed)
            }
            return
        }
        consecutiveFailures = 0
        val firmware = UsbProtocol.decodeVersion(response)
        _state.update {
            it.copy(
                status = ConnectionStatus.Connected,
                product = info.product,
                firmware = firmware,
            )
        }
        readSnapshot(device)
        startPolling()
    }

    fun onPermissionResult(granted: Boolean, device: UsbDevice?) {
        viewModelScope.launch(io) {
            if (granted) {
                val target = device ?: attachedDevice ?: controller.findDevice()
                if (target != null) connect(target) else {
                    _state.update { it.copy(status = ConnectionStatus.Disconnected) }
                }
            } else {
                _state.update {
                    it.copy(
                        status = ConnectionStatus.Disconnected,
                        messageRes = R.string.usb_permission_denied,
                    )
                }
            }
        }
    }

    fun onDeviceAttached() {
        if (_state.value.demo) return
        if (attachedDevice == null || _state.value.status != ConnectionStatus.Connected) {
            viewModelScope.launch(io) { tryConnect() }
        }
    }

    fun onDeviceDetached() {
        if (_state.value.demo) return
        stopPolling()
        attachedDevice = null
        _state.update {
            it.copy(status = ConnectionStatus.Disconnected, product = ProductKind.Unknown, firmware = null)
        }
    }

    // ---------------------------------------------------------------- polling

    private fun startPolling() {
        stopPolling()
        pollJob = viewModelScope.launch(io) {
            while (isActive) {
                val device = attachedDevice ?: break
                readSnapshot(device)
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    private fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
    }

    private suspend fun readSnapshot(device: UsbDevice) {
        val volume = mutex.withLock { controller.transact(device, UsbProtocol.readFrame(UsbProtocol.READ_VOLUME)) }
        val info = mutex.withLock { controller.transact(device, UsbProtocol.readFrame(UsbProtocol.READ_INFO)) }
        val info2 = mutex.withLock { controller.transact(device, UsbProtocol.readFrame(UsbProtocol.READ_INFO2)) }
        if (volume == null && info == null && info2 == null) {
            consecutiveFailures++
            if (consecutiveFailures >= MAX_FAILURES) {
                stopPolling()
                _state.update {
                    it.copy(status = ConnectionStatus.Error, messageRes = R.string.usb_comm_failed)
                }
                return
            }
            return
        }
        consecutiveFailures = 0

        val parsedVolume = volume?.let { UsbProtocol.parseVolume(it, lastVolumeLevel) }
        if (parsedVolume != null) lastVolumeLevel = parsedVolume.level
        val parsedInfo = info?.let { UsbProtocol.parseInfo(it) }
        val parsedInfo2 = info2?.let { UsbProtocol.parseInfo2(it) }

        _state.update { current ->
            var next = current
            if (volume != null) next = next.copy(rawVolume = UsbProtocol.hex(volume))
            if (info != null) next = next.copy(rawInfo = UsbProtocol.hex(info))
            if (info2 != null) next = next.copy(rawInfo2 = UsbProtocol.hex(info2))

            if (parsedVolume != null && parsedVolume.isBlankEcho(requireNotNull(volume))) {
                // MAGIVANT answers 0xA2 with an all-zero payload: it simply does not
                // expose a volume readback. Keep what the user set instead of
                // pretending the device is at 60 / centred.
                next = next.copy(unconfirmed = next.unconfirmed + FIELD_VOLUME)
            } else if (parsedVolume != null) {
                // Firmware never reports both channels at once; if it does the byte
                // we read as "right" is really a status/checksum, so ignore the pair.
                val bothSet = parsedVolume.left > 0 && parsedVolume.right > 0
                val reported = when {
                    bothSet -> null
                    parsedVolume.right > 0 -> parsedVolume.right
                    parsedVolume.left > 0 -> -parsedVolume.left
                    else -> 0
                }
                next = next.copy(
                    volume = parsedVolume.level,
                    balance = reported?.let { settleBalance(it) } ?: next.balance,
                    unconfirmed = next.unconfirmed - FIELD_VOLUME,
                )
            }

            var unconfirmed = next.unconfirmed
            if (parsedInfo != null) {
                val filter = settle(FIELD_FILTER, parsedInfo.filter)
                val gain = settle(FIELD_GAIN, if (parsedInfo.gainHigh) 1 else 0)
                val led = settle(FIELD_LED, parsedInfo.led)
                val depop = settle(FIELD_DEPOP, if (parsedInfo.depop) 1 else 0)
                next = next.copy(
                    filter = filter,
                    gainHigh = gain == 1,
                    led = led,
                    depop = depop == 1,
                )
                unconfirmed = unconfirmed - FIELD_INFO
            } else if (info != null && (info[2].toInt() and 0xFF) == UsbProtocol.RESP_INFO) {
                // Field positions of this firmware do not fit the known layout: keep
                // whatever the user selected rather than overwriting it with garbage.
                unconfirmed = unconfirmed + FIELD_INFO
            }
            if (parsedInfo2 != null) {
                val dac = settle(FIELD_DAC, if (parsedInfo2.dacClassH) 1 else 0)
                val hvc = settle(FIELD_HVC, if (parsedInfo2.hvc) 1 else 0)
                next = next.copy(dacClassH = dac == 1, hvc = hvc == 1)
                unconfirmed = unconfirmed - FIELD_INFO2
            } else if (info2 != null && (info2[2].toInt() and 0xFF) == UsbProtocol.RESP_INFO2) {
                unconfirmed = unconfirmed + FIELD_INFO2
            }
            next.copy(unconfirmed = unconfirmed)
        }
    }

    /**
     * The Magivant firmware ignores some of the advanced writes (or reports them in an
     * unknown layout). Keep the value the user picked, but stop claiming the device
     * confirmed it after three contradicting polls.
     */
    private fun settleBalance(reported: Int): Int {
        val wanted = intents[FIELD_BALANCE] ?: return reported
        if (kotlin.math.abs(reported - wanted) <= BALANCE_TOLERANCE) {
            intents.remove(FIELD_BALANCE)
            intentMisses.remove(FIELD_BALANCE)
            return reported
        }
        intentMisses[FIELD_BALANCE] = (intentMisses[FIELD_BALANCE] ?: 0) + 1
        return wanted
    }

    private fun settle(field: String, reported: Int): Int {
        val wanted = intents[field] ?: return reported
        if (wanted == reported) {
            intents.remove(field)
            intentMisses.remove(field)
            return reported
        }
        val misses = (intentMisses[field] ?: 0) + 1
        intentMisses[field] = misses
        if (misses >= INTENT_GIVE_UP_POLLS) {
            // Device keeps reporting the old value: latch the user's choice.
            _state.update { it.copy(unconfirmed = it.unconfirmed + field) }
        }
        return wanted
    }

    // ---------------------------------------------------------------- commands

    private fun writeFrame(frame: ByteArray) {
        val current = _state.value
        if (current.demo) return
        val device = attachedDevice ?: return
        viewModelScope.launch(io) {
            mutex.withLock {
                val ok = controller.transact(device, frame) != null
                if (!ok) {
                    // A single failed write is not fatal: the poll loop re-reads the device
                    // state and repairs the UI. Only surface the error to the user.
                    _state.update { it.copy(messageRes = R.string.usb_comm_failed) }
                }
            }
        }
    }

    fun setVolume(level: Int) {
        val clamped = level.coerceIn(0, UsbProtocol.MAX_VOLUME)
        lastVolumeLevel = clamped
        prefs.edit().putInt(KEY_VOLUME, clamped).apply()
        _state.update { it.copy(volume = clamped) }
        if (!_state.value.demo) volumeChannel.trySend(clamped)
    }

    fun nudgeVolume(delta: Int) = setVolume(_state.value.volume + delta)

    fun setBalance(balance: Int) {
        val clamped = balance.coerceIn(-UsbProtocol.MAX_BALANCE, UsbProtocol.MAX_BALANCE)
        intents[FIELD_BALANCE] = clamped
        prefs.edit().putInt(KEY_BALANCE, clamped).apply()
        _state.update { it.copy(balance = clamped) }
        writeFrame(UsbProtocol.balanceFrame(clamped))
    }

    fun setFilter(index: Int) {
        val clamped = index.coerceIn(0, 4)
        intents[FIELD_FILTER] = clamped
        prefs.edit().putInt(KEY_FILTER, clamped).apply()
        _state.update { it.copy(filter = clamped) }
        writeFrame(UsbProtocol.frame(UsbProtocol.CMD_FILTER, clamped))
    }

    fun setGainHigh(high: Boolean) {
        intents[FIELD_GAIN] = if (high) 1 else 0
        prefs.edit().putBoolean(KEY_GAIN, high).apply()
        _state.update { it.copy(gainHigh = high) }
        writeFrame(UsbProtocol.frame(UsbProtocol.CMD_GAIN, if (high) 1 else 0))
    }

    fun setLed(mode: Int) {
        val clamped = mode.coerceIn(0, 2)
        intents[FIELD_LED] = clamped
        prefs.edit().putInt(KEY_LED, clamped).apply()
        _state.update { it.copy(led = clamped) }
        writeFrame(UsbProtocol.frame(UsbProtocol.CMD_LED, clamped))
    }

    fun setDepop(enabled: Boolean) {
        intents[FIELD_DEPOP] = if (enabled) 1 else 0
        prefs.edit().putBoolean(KEY_DEPOP, enabled).apply()
        _state.update { it.copy(depop = enabled) }
        writeFrame(UsbProtocol.frame(UsbProtocol.CMD_DEPOP, if (enabled) 1 else 0))
    }

    fun setDacClassH(classH: Boolean) {
        intents[FIELD_DAC] = if (classH) 1 else 0
        prefs.edit().putBoolean(KEY_DAC, classH).apply()
        _state.update { it.copy(dacClassH = classH) }
        writeFrame(UsbProtocol.frame(UsbProtocol.CMD_DAC, if (classH) 1 else 0))
    }

    fun setHvc(enabled: Boolean) {
        intents[FIELD_HVC] = if (enabled) 1 else 0
        prefs.edit().putBoolean(KEY_HVC, enabled).apply()
        _state.update { it.copy(hvc = enabled) }
        writeFrame(UsbProtocol.frame(UsbProtocol.CMD_HVC, if (enabled) 1 else 0))
    }

    // ---------------------------------------------------------------- demo / prefs

    fun setThemeMode(mode: Int) {
        prefs.edit().putInt(KEY_THEME, mode).apply()
        _state.update { it.copy(themeMode = mode) }
    }

    /** Wallpaper-based dynamic colour (Monet), only meaningful on Android 12+. */
    fun setDynamicColor(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DYNAMIC, enabled).apply()
        _state.update { it.copy(dynamicColor = enabled) }
    }

    fun setDemo(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DEMO, enabled).apply()
        stopPolling()
        attachedDevice = null
        intents.clear()
        intentMisses.clear()
        lastVolumeLevel = null
        _state.update {
            it.copy(
                demo = enabled,
                status = if (enabled) ConnectionStatus.Connected else ConnectionStatus.Disconnected,
                product = if (enabled) ProductKind.Flute else ProductKind.Unknown,
                firmware = if (enabled) DEMO_FIRMWARE else null,
                volume = if (enabled) 36 else it.volume,
                filter = if (enabled) 1 else it.filter,
                balance = if (enabled) 0 else it.balance,
                gainHigh = false,
                dacClassH = false,
                led = 0,
                depop = false,
                hvc = false,
                messageRes = if (enabled) null else R.string.usb_no_device,
            )
        }
        if (!enabled) viewModelScope.launch(io) { tryConnect() }
    }

    private fun simulateDevice() {
        _state.update {
            it.copy(
                status = ConnectionStatus.Connected,
                product = ProductKind.Flute,
                firmware = DEMO_FIRMWARE,
                volume = 36,
                filter = 1,
            )
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(messageRes = null) }
    }

    override fun onCleared() {
        stopPolling()
        volumeChannel.close()
        super.onCleared()
    }

    private companion object {
        const val FIELD_INFO = "info"
        const val FIELD_INFO2 = "info2"
        const val FIELD_FILTER = "filter"
        const val FIELD_GAIN = "gain"
        const val FIELD_LED = "led"
        const val FIELD_DEPOP = "depop"
        const val FIELD_DAC = "dac"
        const val FIELD_HVC = "hvc"
        const val FIELD_BALANCE = "balance"
        const val FIELD_VOLUME = "volume"
        /** Polls a write may disagree before we stop trusting the readback. */
        const val INTENT_GIVE_UP_POLLS = 3
        /** Balance readings inside this window count as confirmation of the write. */
        const val BALANCE_TOLERANCE = 8

        const val PREFS = "leteciel_prefs"
        const val KEY_THEME = "theme_mode"
        const val KEY_DYNAMIC = "dynamic_color"
        const val KEY_DEMO = "demo_mode"
        const val KEY_VOLUME = "control_volume"
        const val KEY_BALANCE = "control_balance"
        const val KEY_FILTER = "control_filter"
        const val KEY_GAIN = "control_gain"
        const val KEY_LED = "control_led"
        const val KEY_DEPOP = "control_depop"
        const val KEY_DAC = "control_dac"
        const val KEY_HVC = "control_hvc"
        const val PERMISSION_REQUEST_CODE = 4271
        const val POLL_INTERVAL_MS = 1200L
        const val VOLUME_DEBOUNCE_MS = 45L
        const val MAX_FAILURES = 3
        const val DEMO_FIRMWARE = "1.0.3"
    }
}
