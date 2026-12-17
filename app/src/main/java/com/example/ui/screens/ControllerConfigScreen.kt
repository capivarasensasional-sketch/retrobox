package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.ControllerDeviceStatus
import com.example.domain.model.LiveInputSnapshot
import com.example.domain.model.RetroButton
import com.example.input.DualShockControllerManager
import com.example.ui.components.ControllerButtonHintsBar
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassHairline
import com.example.ui.theme.GlassNavy
import com.example.ui.theme.GlassNavyElevated
import com.example.ui.theme.IceBlue
import com.example.ui.theme.IceBlueSoft
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.RetroBorderSubtle
import com.example.ui.theme.RetroTextPrimary
import com.example.ui.theme.RetroTextSecondary
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.VoidBlack
import kotlin.math.abs

/**
 * Tela de Controle DualShock 4 em 16:9 widescreen (2 colunas: diagnóstico ao vivo + remapeamento).
 */
@Composable
fun ControllerConfigScreen(
    deviceStatus: ControllerDeviceStatus,
    liveInput: LiveInputSnapshot,
    buttonMapping: Map<RetroButton, Int>,
    analogDeadzone: Float,
    remappingTarget: RetroButton?,
    onStartRemap: (RetroButton) -> Unit,
    onCancelRemap: () -> Unit,
    onDeadzoneChange: (Float) -> Unit,
    onResetDefaults: () -> Unit,
    onRefreshDevices: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_retrobox_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.55f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            VoidBlack.copy(alpha = 0.62f),
                            MidnightNavy.copy(alpha = 0.90f),
                            VoidBlack.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 82.dp, start = 32.dp, end = 32.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Esquerda: Status Bluetooth DualShock 4 + Monitor de entrada em tempo real
                Column(
                    modifier = Modifier.weight(0.95f),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = GlassNavy,
                        border = BorderStroke(
                            1.dp,
                            if (deviceStatus.isConnected) IceBlue.copy(alpha = 0.6f) else RetroBorderSubtle
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (deviceStatus.isConnected) {
                                            Icons.Default.BluetoothConnected
                                        } else {
                                            Icons.Default.BluetoothSearching
                                        },
                                        contentDescription = "Status Bluetooth",
                                        tint = if (deviceStatus.isConnected) StatusGreen else StatusAmber,
                                        modifier = Modifier.size(30.dp)
                                    )
                                    Column {
                                        Text(
                                            text = deviceStatus.deviceName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = RetroTextPrimary
                                        )
                                        Text(
                                            text = if (deviceStatus.isConnected) {
                                                "${deviceStatus.connectionType} • VID 0x%04X / PID 0x%04X".format(
                                                    deviceStatus.vendorId,
                                                    deviceStatus.productId
                                                )
                                            } else {
                                                "Pareie o DualShock 4 no Android 13 (Share + Botão PS)."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = RetroTextSecondary
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = onRefreshDevices,
                                    modifier = Modifier
                                        .testTag("controller_refresh_button")
                                        .height(48.dp),
                                    shape = RoundedCornerShape(24.dp),
                                    border = BorderStroke(1.dp, GlassHairline)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, tint = IceBlueSoft, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Atualizar", color = RetroTextPrimary)
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = GlassNavy,
                        border = BorderStroke(1.dp, RetroBorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "MONITOR DE ENTRADA E ANALÓGICOS",
                                style = MaterialTheme.typography.labelLarge,
                                color = IceBlueSoft
                            )
                            Text(
                                text = "Última tecla recebida: ${liveInput.lastKeyLabel}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = RetroTextPrimary
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Esq. X: ${"%.2f".format(liveInput.leftStickX)} | Y: ${"%.2f".format(liveInput.leftStickY)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RetroTextSecondary
                                    )
                                    LinearProgressIndicator(
                                        progress = { ((liveInput.leftStickX + 1f) / 2f).coerceIn(0f, 1f) },
                                        color = IceBlueSoft,
                                        trackColor = VoidBlack,
                                        modifier = Modifier.fillMaxWidth().height(7.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Dir. X: ${"%.2f".format(liveInput.rightStickX)} | Y: ${"%.2f".format(liveInput.rightStickY)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RetroTextSecondary
                                    )
                                    LinearProgressIndicator(
                                        progress = { ((liveInput.rightStickX + 1f) / 2f).coerceIn(0f, 1f) },
                                        color = ElectricBlue,
                                        trackColor = VoidBlack,
                                        modifier = Modifier.fillMaxWidth().height(7.dp)
                                    )
                                }
                            }

                            Text(
                                text = "Zona morta dos analógicos: ${(analogDeadzone * 100).toInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = RetroTextPrimary
                            )
                            Slider(
                                value = analogDeadzone,
                                onValueChange = onDeadzoneChange,
                                valueRange = 0.05f..0.45f,
                                colors = SliderDefaults.colors(
                                    thumbColor = IceBlueSoft,
                                    activeTrackColor = ElectricBlue
                                ),
                                modifier = Modifier.testTag("controller_deadzone_slider")
                            )
                        }
                    }
                }

                // Direita: Remapeamento de botões RetroPad / DS4
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = GlassNavy,
                    border = BorderStroke(1.dp, RetroBorderSubtle),
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CONFIGURAÇÃO DE BOTÕES (RETROPAD / DS4)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = IceBlueSoft
                                )
                                Text(
                                    text = if (remappingTarget != null) {
                                        "Pressione um botão no DualShock 4 para '${remappingTarget.labelPt}'..."
                                    } else {
                                        "Escolha uma ação para personalizar o mapeamento."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (remappingTarget != null) IceBlue else RetroTextSecondary
                                )
                            }

                            OutlinedButton(
                                onClick = onResetDefaults,
                                modifier = Modifier
                                    .testTag("controller_reset_button")
                                    .height(48.dp),
                                shape = RoundedCornerShape(24.dp),
                                border = BorderStroke(1.dp, GlassHairline)
                            ) {
                                Icon(Icons.Default.Restore, contentDescription = null, tint = IceBlueSoft, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Padrão DS4", color = RetroTextPrimary)
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(RetroButton.entries, key = { it.id }) { retroBtn ->
                                val currentCode = buttonMapping[retroBtn] ?: retroBtn.defaultKeyCode
                                val isCapturing = remappingTarget == retroBtn
                                val isRecentlyPressed = liveInput.lastKeyCode == currentCode &&
                                    abs(System.currentTimeMillis() - liveInput.timestampMs) < 900L

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isCapturing) GlassNavyElevated else VoidBlack.copy(alpha = 0.42f),
                                    border = BorderStroke(
                                        width = if (isCapturing) 2.dp else 1.dp,
                                        color = when {
                                            isCapturing -> IceBlueSoft
                                            isRecentlyPressed -> StatusGreen
                                            else -> RetroBorderSubtle
                                        }
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        when {
                                                            isCapturing -> IceBlueSoft
                                                            isRecentlyPressed -> StatusGreen
                                                            else -> ElectricBlue.copy(alpha = 0.75f)
                                                        }
                                                    )
                                            )
                                            Column {
                                                Text(
                                                    text = retroBtn.labelPt,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = RetroTextPrimary
                                                )
                                                Text(
                                                    text = "Padrão: ${retroBtn.ds4DefaultLabel} • Atual: ${
                                                        DualShockControllerManager.formatKeyCodeName(currentCode)
                                                    }",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = RetroTextSecondary
                                                )
                                            }
                                        }

                                        if (isCapturing) {
                                            OutlinedButton(
                                                onClick = onCancelRemap,
                                                modifier = Modifier
                                                    .testTag("remap_cancel_${retroBtn.id}")
                                                    .height(48.dp),
                                                shape = RoundedCornerShape(24.dp)
                                            ) {
                                                Text("Cancelar", color = StatusAmber)
                                            }
                                        } else {
                                            Button(
                                                onClick = { onStartRemap(retroBtn) },
                                                modifier = Modifier
                                                    .testTag("remap_btn_${retroBtn.id}")
                                                    .height(48.dp),
                                                shape = RoundedCornerShape(24.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = ElectricBlue,
                                                    contentColor = RetroTextPrimary
                                                )
                                            ) {
                                                Text("Mapear")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                ControllerButtonHintsBar(
                    hints = listOf(
                        "D-Pad" to "Navegar",
                        "✕" to "Mapear",
                        "○" to "Voltar"
                    )
                )
            }
        }
    }
}
