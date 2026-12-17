package com.example.domain.model

import android.view.KeyEvent

enum class RetroButton(
    val id: String,
    val labelPt: String,
    val ds4DefaultLabel: String,
    val defaultKeyCode: Int
) {
    UP("up", "Direcional Cima", "D-Pad Cima", KeyEvent.KEYCODE_DPAD_UP),
    DOWN("down", "Direcional Baixo", "D-Pad Baixo", KeyEvent.KEYCODE_DPAD_DOWN),
    LEFT("left", "Direcional Esquerda", "D-Pad Esquerda", KeyEvent.KEYCODE_DPAD_LEFT),
    RIGHT("right", "Direcional Direita", "D-Pad Direita", KeyEvent.KEYCODE_DPAD_RIGHT),
    CONFIRM_A("a", "Confirmar / Ação (A)", "Cruz (✕)", KeyEvent.KEYCODE_BUTTON_A),
    BACK_B("b", "Voltar / Cancelar (B)", "Bolinha (○)", KeyEvent.KEYCODE_BUTTON_B),
    ACTION_X("x", "Detalhes / Favorito (X)", "Quadrado (□)", KeyEvent.KEYCODE_BUTTON_X),
    ACTION_Y("y", "Favoritar / Filtro (Y)", "Triângulo (△)", KeyEvent.KEYCODE_BUTTON_Y),
    L1("l1", "Aba Anterior (L1)", "L1", KeyEvent.KEYCODE_BUTTON_L1),
    R1("r1", "Próxima Aba (R1)", "R1", KeyEvent.KEYCODE_BUTTON_R1),
    L2("l2", "Gatilho Esquerdo (L2)", "L2", KeyEvent.KEYCODE_BUTTON_L2),
    R2("r2", "Gatilho Direito (R2)", "R2", KeyEvent.KEYCODE_BUTTON_R2),
    START("start", "Start / Opções", "OPTIONS", KeyEvent.KEYCODE_BUTTON_START),
    SELECT("select", "Select / Share", "SHARE / CREATE", KeyEvent.KEYCODE_BUTTON_SELECT),
    MENU("menu", "Menu RETROBOX", "Botão PS", KeyEvent.KEYCODE_BUTTON_MODE);

    companion object {
        fun defaultMap(): Map<RetroButton, Int> = entries.associateWith { it.defaultKeyCode }
    }
}

data class ControllerDeviceStatus(
    val isConnected: Boolean = false,
    val deviceName: String = "Nenhum controle Bluetooth detectado",
    val isDualShock4: Boolean = false,
    val vendorId: Int = 0,
    val productId: Int = 0,
    val connectionType: String = "Bluetooth / HID"
)

data class LiveInputSnapshot(
    val lastKeyCode: Int = 0,
    val lastKeyLabel: String = "Aguardando entrada...",
    val leftStickX: Float = 0f,
    val leftStickY: Float = 0f,
    val rightStickX: Float = 0f,
    val rightStickY: Float = 0f,
    val dpadHatX: Float = 0f,
    val dpadHatY: Float = 0f,
    val timestampMs: Long = 0L
)
