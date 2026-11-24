package com.leteciel.control.usb

import android.app.PendingIntent
import android.content.Context
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.util.Log

enum class ProductKind { Flute, Magivant, Unknown }

data class UsbDeviceInfo(
    val product: ProductKind,
    val rawName: String?,
    val vendorId: Int,
    val productId: Int,
)

/**
 * Thin, blocking wrapper around [UsbManager]. All calls are expected to run on a
 * background dispatcher; the ViewModel serialises them.
 */
class UsbController(context: Context) {

    private val appContext = context.applicationContext
    private val usbManager: UsbManager
        get() = appContext.getSystemService(Context.USB_SERVICE) as UsbManager

    fun findDevice(): UsbDevice? =
        usbManager.deviceList.values.firstOrNull { isSupported(it) }

    fun isSupported(device: UsbDevice): Boolean =
        device.vendorId == UsbProtocol.VENDOR_ID && UsbProtocol.PRODUCT_IDS.contains(device.productId)

    fun hasPermission(device: UsbDevice): Boolean = usbManager.hasPermission(device)

    fun requestPermission(device: UsbDevice, intent: PendingIntent) {
        usbManager.requestPermission(device, intent)
    }

    fun describe(device: UsbDevice): UsbDeviceInfo {
        val name = runCatching { device.productName }.getOrNull()?.trim()
        val product = when {
            name == null -> ProductKind.Unknown
            name.contains(UsbProtocol.PRODUCT_FLUTE, ignoreCase = true) -> ProductKind.Flute
            name.contains(UsbProtocol.PRODUCT_MAGIVANT, ignoreCase = true) -> ProductKind.Magivant
            else -> ProductKind.Unknown
        }
        return UsbDeviceInfo(
            product = product,
            rawName = name,
            vendorId = device.vendorId,
            productId = device.productId,
        )
    }

    /**
     * Sends one 7-byte frame and reads the 7-byte answer.
     * Returns null when the device is gone, the transfer fails or the answer is short.
     */
    fun transact(device: UsbDevice, frame: ByteArray): ByteArray? {
        val connection = usbManager.openDevice(device) ?: return null
        return try {
            val written = connection.controlTransfer(
                UsbProtocol.REQUEST_TYPE_OUT,
                UsbProtocol.REQUEST_CODE,
                0,
                UsbProtocol.INDEX,
                frame,
                UsbProtocol.FRAME_LENGTH,
                UsbProtocol.TIMEOUT_MS,
            )
            if (written < 0) return null
            Thread.sleep(UsbProtocol.INTER_TRANSFER_DELAY_MS)
            val response = ByteArray(UsbProtocol.FRAME_LENGTH)
            val read = connection.controlTransfer(
                UsbProtocol.REQUEST_TYPE_IN,
                UsbProtocol.REQUEST_CODE_IN,
                0,
                UsbProtocol.INDEX,
                response,
                UsbProtocol.FRAME_LENGTH,
                UsbProtocol.TIMEOUT_MS,
            )
            if (read == UsbProtocol.FRAME_LENGTH) {
                Log.d(UsbProtocol.LOG_TAG, "tx " + UsbProtocol.hex(frame) + "  rx " + UsbProtocol.hex(response))
                response
            } else {
                Log.w(UsbProtocol.LOG_TAG, "short read $read for " + UsbProtocol.hex(frame))
                null
            }
        } catch (t: Throwable) {
            null
        } finally {
            runCatching { connection.close() }
        }
    }

    fun interfaceDescriptorExists(device: UsbDevice): Boolean {
        for (i in 0 until device.interfaceCount) {
            if (device.getInterface(i).interfaceClass == UsbConstants.USB_CLASS_AUDIO) return true
        }
        return false
    }
}
