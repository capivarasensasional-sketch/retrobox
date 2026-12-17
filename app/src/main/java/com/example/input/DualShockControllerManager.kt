package com.example.input

import android.content.Context
import android.hardware.input.InputManager
import android.os.Handler
import android.os.Looper
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import com.example.domain.model.ControllerDeviceStatus
import com.example.domain.model.LiveInputSnapshot
import com.example.domain.model.RetroButton
import com.example.emulation.NativeLibretroBridge
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.roundToInt

data class RetroPadInputFrame(
    val buttonMask: Int = 0,
    val leftX: Int = 0,
    val leftY: Int = 0,
    val rightX: Int = 0,
    val rightY: Int = 0
)

class DualShockControllerManager(context: Context) {

    private val inputManager: InputManager? =
        context.getSystemService(Context.INPUT_SERVICE) as? InputManager

    private val _deviceStatus = MutableStateFlow(detectConnectedController())
    val deviceStatus: StateFlow<ControllerDeviceStatus> = _deviceStatus.asStateFlow()

    private val _liveSnapshot = MutableStateFlow(LiveInputSnapshot())
    val liveSnapshot: StateFlow<LiveInputSnapshot> = _liveSnapshot.asStateFlow()

    private val pressedKeyCodes = mutableSetOf<Int>()
    private var analogL2Pressed = false
    private var analogR2Pressed = false
    private var hatX = 0f
    private var hatY = 0f
    private var leftStickX = 0f
    private var leftStickY = 0f
    private var rightStickX = 0f
    private var rightStickY = 0f

    private var lastAnalogNavTimeMs = 0L
    private var listenerRegistered = false

    private val deviceListener = object : InputManager.InputDeviceListener {
        override fun onInputDeviceAdded(deviceId: Int) {
            _deviceStatus.value = detectConnectedController()
        }

        override fun onInputDeviceRemoved(deviceId: Int) {
            _deviceStatus.value = detectConnectedController()
        }

        override fun onInputDeviceChanged(deviceId: Int) {
            _deviceStatus.value = detectConnectedController()
        }
    }

    fun startListening() {
        _deviceStatus.value = detectConnectedController()
        if (!listenerRegistered) {
            inputManager?.registerInputDeviceListener(deviceListener, Handler(Looper.getMainLooper()))
            listenerRegistered = true
        }
    }

    fun stopListening() {
        if (listenerRegistered) {
            inputManager?.unregisterInputDeviceListener(deviceListener)
            listenerRegistered = false
        }
    }

    fun refreshDevices() {
        _deviceStatus.value = detectConnectedController()
    }

    fun clearGameplayState() {
        pressedKeyCodes.clear()
        analogL2Pressed = false
        analogR2Pressed = false
        hatX = 0f
        hatY = 0f
        leftStickX = 0f
        leftStickY = 0f
        rightStickX = 0f
        rightStickY = 0f
    }

    fun recordKeyEvent(keyEvent: KeyEvent) {
        if (keyEvent.action == KeyEvent.ACTION_DOWN) {
            pressedKeyCodes.add(keyEvent.keyCode)
            _liveSnapshot.value = _liveSnapshot.value.copy(
                lastKeyCode = keyEvent.keyCode,
                lastKeyLabel = formatKeyCodeName(keyEvent.keyCode),
                timestampMs = System.currentTimeMillis()
            )
            if (!_deviceStatus.value.isConnected && isGamepadSource(keyEvent.source)) {
                _deviceStatus.value = detectConnectedController()
            }
        } else if (keyEvent.action == KeyEvent.ACTION_UP) {
            pressedKeyCodes.remove(keyEvent.keyCode)
        }
    }

    fun recordMotionEvent(event: MotionEvent, deadzone: Float): RetroButton? {
        if (!isJoystickSource(event.source)) return null

        val lx = event.getAxisValue(MotionEvent.AXIS_X)
        val ly = event.getAxisValue(MotionEvent.AXIS_Y)
        val rx = event.getAxisValue(MotionEvent.AXIS_Z)
        val ry = event.getAxisValue(MotionEvent.AXIS_RZ)
        val hx = event.getAxisValue(MotionEvent.AXIS_HAT_X)
        val hy = event.getAxisValue(MotionEvent.AXIS_HAT_Y)
        val l2 = maxOf(
            event.getAxisValue(MotionEvent.AXIS_LTRIGGER),
            event.getAxisValue(MotionEvent.AXIS_BRAKE)
        )
        val r2 = maxOf(
            event.getAxisValue(MotionEvent.AXIS_RTRIGGER),
            event.getAxisValue(MotionEvent.AXIS_GAS)
        )

        leftStickX = if (abs(lx) < deadzone) 0f else lx
        leftStickY = if (abs(ly) < deadzone) 0f else ly
        rightStickX = if (abs(rx) < deadzone) 0f else rx
        rightStickY = if (abs(ry) < deadzone) 0f else ry
        hatX = hx
        hatY = hy
        analogL2Pressed = l2 > 0.35f
        analogR2Pressed = r2 > 0.35f

        _liveSnapshot.value = _liveSnapshot.value.copy(
            leftStickX = leftStickX,
            leftStickY = leftStickY,
            rightStickX = rightStickX,
            rightStickY = rightStickY,
            dpadHatX = hx,
            dpadHatY = hy,
            timestampMs = System.currentTimeMillis()
        )

        val now = System.currentTimeMillis()
        if (now - lastAnalogNavTimeMs < 175L) {
            return null
        }

        val navAction = when {
            hx < -0.5f || lx < -deadzone.coerceAtLeast(0.45f) -> RetroButton.LEFT
            hx > 0.5f || lx > deadzone.coerceAtLeast(0.45f) -> RetroButton.RIGHT
            hy < -0.5f || ly < -deadzone.coerceAtLeast(0.45f) -> RetroButton.UP
            hy > 0.5f || ly > deadzone.coerceAtLeast(0.45f) -> RetroButton.DOWN
            else -> null
        }

        if (navAction != null) {
            lastAnalogNavTimeMs = now
        }
        return navAction
    }

    fun buildRetroPadInputFrame(mapping: Map<RetroButton, Int>): RetroPadInputFrame {
        var mask = 0

        fun isBtnDown(btn: RetroButton): Boolean {
            val mappedCode = mapping[btn] ?: btn.defaultKeyCode
            return pressedKeyCodes.contains(mappedCode)
        }

        if (isBtnDown(RetroButton.CONFIRM_A)) mask = mask or NativeLibretroBridge.BIT_A
        if (isBtnDown(RetroButton.BACK_B)) mask = mask or NativeLibretroBridge.BIT_B
        if (isBtnDown(RetroButton.ACTION_X)) mask = mask or NativeLibretroBridge.BIT_X
        if (isBtnDown(RetroButton.ACTION_Y)) mask = mask or NativeLibretroBridge.BIT_Y
        if (isBtnDown(RetroButton.L1)) mask = mask or NativeLibretroBridge.BIT_L
        if (isBtnDown(RetroButton.R1)) mask = mask or NativeLibretroBridge.BIT_R
        if (isBtnDown(RetroButton.L2) || analogL2Pressed) mask = mask or NativeLibretroBridge.BIT_L2
        if (isBtnDown(RetroButton.R2) || analogR2Pressed) mask = mask or NativeLibretroBridge.BIT_R2
        if (isBtnDown(RetroButton.START)) mask = mask or NativeLibretroBridge.BIT_START
        if (isBtnDown(RetroButton.SELECT)) mask = mask or NativeLibretroBridge.BIT_SELECT
        if (pressedKeyCodes.contains(KeyEvent.KEYCODE_BUTTON_THUMBL)) mask = mask or NativeLibretroBridge.BIT_L3
        if (pressedKeyCodes.contains(KeyEvent.KEYCODE_BUTTON_THUMBR)) mask = mask or NativeLibretroBridge.BIT_R3

        // Direcional D-Pad + Hat + Fallback analógico esquerdo para consoles 8/16 bits
        if (isBtnDown(RetroButton.UP) || hatY < -0.5f || leftStickY < -0.55f) {
            mask = mask or NativeLibretroBridge.BIT_UP
        }
        if (isBtnDown(RetroButton.DOWN) || hatY > 0.5f || leftStickY > 0.55f) {
            mask = mask or NativeLibretroBridge.BIT_DOWN
        }
        if (isBtnDown(RetroButton.LEFT) || hatX < -0.5f || leftStickX < -0.55f) {
            mask = mask or NativeLibretroBridge.BIT_LEFT
        }
        if (isBtnDown(RetroButton.RIGHT) || hatX > 0.5f || leftStickX > 0.55f) {
            mask = mask or NativeLibretroBridge.BIT_RIGHT
        }

        return RetroPadInputFrame(
            buttonMask = mask,
            leftX = (leftStickX.coerceIn(-1f, 1f) * 32767f).roundToInt(),
            leftY = (leftStickY.coerceIn(-1f, 1f) * 32767f).roundToInt(),
            rightX = (rightStickX.coerceIn(-1f, 1f) * 32767f).roundToInt(),
            rightY = (rightStickY.coerceIn(-1f, 1f) * 32767f).roundToInt()
        )
    }

    fun resolveMappedButton(keyCode: Int, mapping: Map<RetroButton, Int>): RetroButton? {
        mapping.entries.firstOrNull { it.value == keyCode }?.let { return it.key }
        return when (keyCode) {
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> RetroButton.CONFIRM_A
            KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> RetroButton.BACK_B
            else -> null
        }
    }

    private fun detectConnectedController(): ControllerDeviceStatus {
        val ids = InputDevice.getDeviceIds()
        var fallbackGamepad: InputDevice? = null

        for (id in ids) {
            val device = InputDevice.getDevice(id) ?: continue
            if (device.isVirtual) continue
            val isPad = isGamepadSource(device.sources) || isJoystickSource(device.sources)
            if (!isPad) continue

            val isSony = device.vendorId == SONY_VENDOR_ID
            val isDs4Name = device.name.contains("DualShock", ignoreCase = true) ||
                device.name.contains("Wireless Controller", ignoreCase = true) ||
                device.name.contains("PS4", ignoreCase = true)

            if (isSony || isDs4Name) {
                return ControllerDeviceStatus(
                    isConnected = true,
                    deviceName = device.name.ifBlank { "Sony DualShock 4" },
                    isDualShock4 = true,
                    vendorId = device.vendorId,
                    productId = device.productId,
                    connectionType = "Bluetooth HID (Sony 0x054C)"
                )
            }
            if (fallbackGamepad == null) {
                fallbackGamepad = device
            }
        }

        return if (fallbackGamepad != null) {
            ControllerDeviceStatus(
                isConnected = true,
                deviceName = fallbackGamepad.name.ifBlank { "Controle Bluetooth" },
                isDualShock4 = false,
                vendorId = fallbackGamepad.vendorId,
                productId = fallbackGamepad.productId,
                connectionType = "Gamepad / HID"
            )
        } else {
            ControllerDeviceStatus()
        }
    }

    private fun isGamepadSource(source: Int): Boolean =
        (source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD

    private fun isJoystickSource(source: Int): Boolean =
        (source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK

    companion object {
        private const val SONY_VENDOR_ID = 0x054C

        fun formatKeyCodeName(keyCode: Int): String {
            return when (keyCode) {
                KeyEvent.KEYCODE_BUTTON_A -> "Cruz / Botão A ($keyCode)"
                KeyEvent.KEYCODE_BUTTON_B -> "Bolinha / Botão B ($keyCode)"
                KeyEvent.KEYCODE_BUTTON_X -> "Quadrado / Botão X ($keyCode)"
                KeyEvent.KEYCODE_BUTTON_Y -> "Triângulo / Botão Y ($keyCode)"
                KeyEvent.KEYCODE_BUTTON_L1 -> "L1 ($keyCode)"
                KeyEvent.KEYCODE_BUTTON_R1 -> "R1 ($keyCode)"
                KeyEvent.KEYCODE_BUTTON_L2 -> "L2 ($keyCode)"
                KeyEvent.KEYCODE_BUTTON_R2 -> "R2 ($keyCode)"
                KeyEvent.KEYCODE_BUTTON_START -> "OPTIONS / Start ($keyCode)"
                KeyEvent.KEYCODE_BUTTON_SELECT -> "SHARE / Select ($keyCode)"
                KeyEvent.KEYCODE_BUTTON_MODE -> "Botão PS ($keyCode)"
                KeyEvent.KEYCODE_BUTTON_THUMBL -> "L3 ($keyCode)"
                KeyEvent.KEYCODE_BUTTON_THUMBR -> "R3 ($keyCode)"
                KeyEvent.KEYCODE_DPAD_UP -> "D-Pad Cima ($keyCode)"
                KeyEvent.KEYCODE_DPAD_DOWN -> "D-Pad Baixo ($keyCode)"
                KeyEvent.KEYCODE_DPAD_LEFT -> "D-Pad Esquerda ($keyCode)"
                KeyEvent.KEYCODE_DPAD_RIGHT -> "D-Pad Direita ($keyCode)"
                else -> KeyEvent.keyCodeToString(keyCode).removePrefix("KEYCODE_") + " ($keyCode)"
            }
        }
    }
}
