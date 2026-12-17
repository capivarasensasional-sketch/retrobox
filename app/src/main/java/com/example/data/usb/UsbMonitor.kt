package com.example.data.usb

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UsbHardwareInfo(
    val massStorageConnected: Boolean = false,
    val deviceSummary: String = "Nenhum pendrive USB detectado via UsbManager"
)

class UsbMonitor(private val context: Context) {

    private val usbManager: UsbManager? =
        context.getSystemService(Context.USB_SERVICE) as? UsbManager

    private val _hardwareInfo = MutableStateFlow(readCurrentUsbHardware())
    val hardwareInfo: StateFlow<UsbHardwareInfo> = _hardwareInfo.asStateFlow()

    private var onUsbEventCallback: ((Boolean) -> Unit)? = null
    private var receiverRegistered = false

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            if (action == UsbManager.ACTION_USB_DEVICE_ATTACHED ||
                action == UsbManager.ACTION_USB_DEVICE_DETACHED
            ) {
                val updated = readCurrentUsbHardware()
                _hardwareInfo.value = updated
                onUsbEventCallback?.invoke(action == UsbManager.ACTION_USB_DEVICE_ATTACHED)
            }
        }
    }

    fun startMonitoring(onUsbChanged: (attached: Boolean) -> Unit) {
        onUsbEventCallback = onUsbChanged
        _hardwareInfo.value = readCurrentUsbHardware()
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
                addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(usbReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                context.registerReceiver(usbReceiver, filter)
            }
            receiverRegistered = true
        }
    }

    fun stopMonitoring() {
        if (receiverRegistered) {
            runCatching { context.unregisterReceiver(usbReceiver) }
            receiverRegistered = false
        }
        onUsbEventCallback = null
    }

    fun refresh(): UsbHardwareInfo {
        val current = readCurrentUsbHardware()
        _hardwareInfo.value = current
        return current
    }

    private fun readCurrentUsbHardware(): UsbHardwareInfo {
        val devices = runCatching { usbManager?.deviceList?.values.orEmpty() }.getOrElse { emptyList() }
        val storageDevices = devices.filter { isMassStorageDevice(it) }
        return if (storageDevices.isNotEmpty()) {
            val first = storageDevices.first()
            val label = first.productName ?: first.manufacturerName ?: "Dispositivo USB Mass Storage"
            UsbHardwareInfo(
                massStorageConnected = true,
                deviceSummary = "$label (${storageDevices.size} unidade(s) USB)"
            )
        } else if (devices.isNotEmpty()) {
            UsbHardwareInfo(
                massStorageConnected = false,
                deviceSummary = "${devices.size} dispositivo(s) USB sem classe Mass Storage"
            )
        } else {
            UsbHardwareInfo(
                massStorageConnected = false,
                deviceSummary = "Nenhum pendrive USB conectado no barramento"
            )
        }
    }

    private fun isMassStorageDevice(device: UsbDevice): Boolean {
        if (device.deviceClass == UsbConstants.USB_CLASS_MASS_STORAGE) return true
        for (i in 0 until device.interfaceCount) {
            if (device.getInterface(i).interfaceClass == UsbConstants.USB_CLASS_MASS_STORAGE) {
                return true
            }
        }
        return false
    }
}
