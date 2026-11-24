package com.leteciel.control

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leteciel.control.ui.ControlActions
import com.leteciel.control.ui.HomeScreen
import com.leteciel.control.ui.theme.LetecieLTheme
import com.leteciel.control.usb.UsbProtocol

class MainActivity : ComponentActivity() {

    private val viewModel: ControlViewModel by viewModels()
    private var receiverRegistered = false

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                UsbProtocol.ACTION_USB_PERMISSION -> {
                    val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                    viewModel.onPermissionResult(granted, intent.usbDevice())
                }

                UsbManager.ACTION_USB_DEVICE_ATTACHED -> viewModel.onDeviceAttached()
                UsbManager.ACTION_USB_DEVICE_DETACHED -> viewModel.onDeviceDetached()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val actions = remember(viewModel) {
                ControlActions(
                    onVolume = viewModel::setVolume,
                    onBalance = viewModel::setBalance,
                    onFilter = viewModel::setFilter,
                    onGain = viewModel::setGainHigh,
                    onLed = viewModel::setLed,
                    onDepop = viewModel::setDepop,
                    onDac = viewModel::setDacClassH,
                    onHvc = viewModel::setHvc,
                    onRescan = viewModel::reconnect,
                    onDemo = viewModel::setDemo,
                    onTheme = viewModel::setThemeMode,
                    onDynamic = viewModel::setDynamicColor,
                    onMessageShown = viewModel::consumeMessage,
                )
            }
            LetecieLTheme(
                themeMode = state.themeMode,
                dynamicColor = state.dynamicColor,
            ) {
                HomeScreen(state = state, actions = actions)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        registerUsbReceiver()
        viewModel.onDeviceAttached()
    }

    override fun onStop() {
        if (receiverRegistered) {
            runCatching { unregisterReceiver(usbReceiver) }
            receiverRegistered = false
        }
        super.onStop()
    }

    private fun registerUsbReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(UsbProtocol.ACTION_USB_PERMISSION)
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }
        ContextCompat.registerReceiver(this, usbReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        receiverRegistered = true
    }

    private fun Intent.usbDevice(): UsbDevice? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            getParcelableExtra(UsbManager.EXTRA_DEVICE)
        }
}
