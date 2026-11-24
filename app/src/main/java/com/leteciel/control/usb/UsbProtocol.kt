package com.leteciel.control.usb

/**
 * Wire protocol of the LETECIEL (MAGIC FLUTE / MAGIVANT) USB DAC family,
 * reconstructed from the stock 1.0 app. Kept byte-for-byte compatible.
 *
 * Frame: [0xC1, 0xA7, cmd, p1, p2, p3, sum] with sum = (c1 + a7 + cmd + p1 + p2 + p3) & 0xFF
 *
 * OUT  bmRequestType 0x43, bRequest 0xA0, wValue 0, wIndex 0x09A0, len 7, timeout 3000
 * IN   bmRequestType 0xC3, bRequest 0xA1, wValue 0, wIndex 0x09A0, len 7, timeout 3000
 */
object UsbProtocol {

    const val VENDOR_ID = 0x2FC6
    val PRODUCT_IDS = intArrayOf(0xF13A, 0xF13B)

    const val PRODUCT_FLUTE = "FLUTE"
    const val PRODUCT_MAGIVANT = "MAGIVANT"

    const val ACTION_USB_PERMISSION = "com.leteciel.control.USB_PERMISSION"

    /** Logcat tag for raw frame dumps (adb logcat -s LetecieL). */
    const val LOG_TAG = "LetecieL"

    const val REQUEST_TYPE_OUT = 0x43
    const val REQUEST_TYPE_IN = 0xC3
    const val REQUEST_CODE = 0xA0
    const val REQUEST_CODE_IN = 0xA1
    const val INDEX = 0x09A0
    const val FRAME_LENGTH = 7
    const val TIMEOUT_MS = 3000
    /** The firmware needs a short gap between the OUT and the following IN transfer. */
    const val INTER_TRANSFER_DELAY_MS = 8L

    // ---- write commands (payload lives in byte[3], except balance) ----
    /**
     * Gain / output level is command 0x02, not 0x00: the stock smali writes
     * `const/4 v0, 0x2; aput-byte v0, frame, v0`, i.e. both the index and the value
     * are 0x02. Sending 0x00 makes the firmware ignore the write entirely.
     */
    const val CMD_GAIN = 0x02
    const val CMD_FILTER = 0x01
    const val CMD_VOLUME = 0x04
    const val CMD_BALANCE = 0x05
    const val CMD_LED = 0x06
    const val CMD_DEPOP = 0x07
    const val CMD_DAC = 0x08
    const val CMD_HVC = 0x09

    // ---- read commands ----
    const val READ_VERSION = 0xA0
    const val READ_VOLUME = 0xA2
    const val READ_INFO = 0xA3
    const val READ_INFO2 = 0xA4

    // ---- response markers (response[2]) ----
    const val RESP_VERSION = 0xA0
    const val RESP_SAMPLING = 0xA1
    const val RESP_VOLUME = 0xA2
    const val RESP_INFO = 0xA3
    const val RESP_INFO2 = 0xA4

    const val MAX_VOLUME = 60
    const val MAX_BALANCE = 200

    /**
     * 61 attenuation codes, one per volume step 0..60.
     * 0 -> 0xFF (fully attenuated / mute), 60 -> 0x00 (0 dB, full output).
     */
    private val VOLUME_CODES = intArrayOf(
        0xFF, 0xC8, 0xB4, 0xAA, 0xA0, 0x96, 0x8C, 0x82, 0x7A, 0x74,
        0x6E, 0x6A, 0x66, 0x62, 0x5E, 0x5A, 0x58, 0x56, 0x54, 0x52,
        0x50, 0x4E, 0x4C, 0x4A, 0x48, 0x46, 0x44, 0x42, 0x40, 0x3E,
        0x3C, 0x3A, 0x38, 0x36, 0x34, 0x32, 0x30, 0x2E, 0x2C, 0x2A,
        0x28, 0x26, 0x24, 0x22, 0x20, 0x1E, 0x1C, 0x1A, 0x18, 0x16,
        0x14, 0x12, 0x10, 0x0E, 0x0C, 0x0A, 0x08, 0x06, 0x04, 0x02,
        0x00,
    )

    fun codeForVolume(level: Int): Int = VOLUME_CODES[level.coerceIn(0, MAX_VOLUME)]

    fun volumeForCode(code: Int): Int {
        val index = VOLUME_CODES.indexOf(code)
        if (index >= 0) return index
        // Unknown code: pick the nearest attenuation step so the UI never jumps to 0.
        var best = 0
        var bestDelta = Int.MAX_VALUE
        VOLUME_CODES.forEachIndexed { i, value ->
            val delta = kotlin.math.abs(value - code)
            if (delta < bestDelta) {
                bestDelta = delta
                best = i
            }
        }
        return best
    }

    fun frame(command: Int, p1: Int = 0, p2: Int = 0, p3: Int = 0): ByteArray {
        val bytes = ByteArray(FRAME_LENGTH)
        bytes[0] = 0xC1.toByte()
        bytes[1] = 0xA7.toByte()
        bytes[2] = command.toByte()
        bytes[3] = p1.toByte()
        bytes[4] = p2.toByte()
        bytes[5] = p3.toByte()
        var sum = 0
        for (i in 0 until FRAME_LENGTH - 1) sum += bytes[i].toInt() and 0xFF
        bytes[FRAME_LENGTH - 1] = (sum and 0xFF).toByte()
        return bytes
    }

    fun readFrame(command: Int): ByteArray = frame(command)

    fun volumeFrame(level: Int): ByteArray = frame(CMD_VOLUME, codeForVolume(level))

    /** Negative balance = shift to the left channel, positive = right channel. */
    fun balanceFrame(balance: Int): ByteArray {
        val value = balance.coerceIn(-MAX_BALANCE, MAX_BALANCE)
        return if (value < 0) {
            frame(CMD_BALANCE, 0, -value)
        } else {
            frame(CMD_BALANCE, value, 0)
        }
    }

    /** Decodes b[3]..b[5] of a version response into "major.minor.patch". */
    fun decodeVersion(response: ByteArray): String {
        val major = response[3].toInt() and 0xFF
        val minor = response[4].toInt() and 0xFF
        val patch = response[5].toInt() and 0xFF
        return "$major.$minor.$patch"
    }

    // ---------------------------------------------------------------- decode

    data class VolumeResponse(val level: Int, val left: Int, val right: Int) {
        /**
         * MAGIVANT answers 0xA2 with "A1 A7 A2 00 00 00 00" — it has no volume readback.
         * Treat an all-zero payload as "no data" so the UI keeps the user's selection.
         */
        fun isBlankEcho(raw: ByteArray): Boolean =
            raw.size >= 7 && (3..6).all { (raw[it].toInt() and 0xFF) == 0 }
    }

    data class InfoResponse(
        val filter: Int,
        val gainHigh: Boolean,
        val led: Int,
        val depop: Boolean,
    )

    data class Info2Response(val dacClassH: Boolean, val hvc: Boolean)

    /**
     * The two firmwares do not agree on the payload offset of the 0xA2 answer:
     *  - FLUTE:    [C1, A7, A2, code, left, right, ...]
     *  - MAGIVANT: [C1, A7, A2, 00,   code, left, right]  (status byte at index 3)
     * We detect the shift from the data itself instead of hard-coding one layout.
     */
    fun parseVolume(response: ByteArray, hintLevel: Int? = null): VolumeResponse? {
        if (response.size < 7) return null
        if ((response[2].toInt() and 0xFF) != RESP_VOLUME) return null
        val b3 = response[3].toInt() and 0xFF
        val b4 = response[4].toInt() and 0xFF
        val b5 = response[5].toInt() and 0xFF
        val b6 = response[6].toInt() and 0xFF

        val flat = b3 in VOLUME_CODES
        val shiftedCand = b4 in VOLUME_CODES
        val shifted = when {
            shiftedCand && !flat -> true
            flat && !shiftedCand -> false
            flat && shiftedCand -> when {
                // Both offsets look like codes: trust the level we last wrote.
                hintLevel != null ->
                    kotlin.math.abs(VOLUME_CODES.indexOf(b4) - hintLevel) <
                        kotlin.math.abs(VOLUME_CODES.indexOf(b3) - hintLevel)
                // Startup, no hint: a zero status byte at index 3 is the shifted layout.
                b3 == 0x00 && b4 != 0x00 -> true
                else -> false
            }
            else -> return null
        }
        val code = if (shifted) b4 else b3
        val left = if (shifted) b5 else b4
        val right = if (shifted) b6 else b5
        if (code !in VOLUME_CODES) return null
        val level = VOLUME_CODES.indexOf(code)
        return VolumeResponse(
            level = level,
            left = left.coerceAtMost(MAX_BALANCE),
            right = right.coerceAtMost(MAX_BALANCE),
        )
    }

    /**
     * 0xA3 answer: filter, output/gain, LED, DEPOP. Values outside their legal range
     * mean the firmware uses a different layout for this model, so we return null and
     * keep the last known state rather than overwriting the UI with garbage.
     */
    fun parseInfo(response: ByteArray): InfoResponse? {
        if (response.size < 7) return null
        if ((response[2].toInt() and 0xFF) != RESP_INFO) return null
        val filter = response[3].toInt() and 0xFF
        val gain = response[4].toInt() and 0xFF
        val led = response[5].toInt() and 0xFF
        val depop = response[6].toInt() and 0xFF
        if (filter > 4 || gain > 1 || led > 2 || depop > 1) return null
        return InfoResponse(filter, gain == 1, led, depop == 1)
    }

    /** 0xA4 answer: DAC class (0 = Class AB, 1 = Class H), HVC flag. */
    fun parseInfo2(response: ByteArray): Info2Response? {
        if (response.size < 5) return null
        if ((response[2].toInt() and 0xFF) != RESP_INFO2) return null
        val dac = response[3].toInt() and 0xFF
        val hvc = response[4].toInt() and 0xFF
        if (dac > 1 || hvc > 1) return null
        return Info2Response(dac == 1, hvc == 1)
    }

    /** "C1 A7 A2 ..." — used by the in-app diagnostics panel and logcat. */
    fun hex(response: ByteArray): String =
        response.joinToString(" ") { String.format("%02X", it.toInt() and 0xFF) }
}
