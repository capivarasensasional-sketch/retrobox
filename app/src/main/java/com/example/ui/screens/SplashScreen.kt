package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.ControllerDeviceStatus
import com.example.domain.model.UsbStorageState
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassHairline
import com.example.ui.theme.GlassNavy
import com.example.ui.theme.IceBlue
import com.example.ui.theme.IceBlueSoft
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.RetroTextPrimary
import com.example.ui.theme.RetroTextSecondary
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.VoidBlack

@Composable
fun SplashScreen(
    bootComplete: Boolean,
    usbState: UsbStorageState,
    controllerStatus: ControllerDeviceStatus,
    bridgeReady: Boolean,
    integratedCoresCount: Int,
    onContinue: () -> Unit
) {
    LaunchedEffect(bootComplete) {
        if (bootComplete) {
            onContinue()
        }
    }

    var enterFocused by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_retrobox_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.85f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            VoidBlack.copy(alpha = 0.88f),
                            MidnightNavy.copy(alpha = 0.72f),
                            VoidBlack.copy(alpha = 0.90f)
                        )
                    )
                )
        )

        // Composição horizontal widescreen 16:9 de console para TV/Projetor
        Row(
            modifier = Modifier
                .widthIn(max = 1040.dp)
                .fillMaxWidth()
                .padding(horizontal = 48.dp, vertical = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(44.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Esquerda: Marca e emblema RETROBOX
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = GlassNavy,
                    border = BorderStroke(2.dp, Brush.linearGradient(listOf(ElectricBlue, IceBlueSoft))),
                    modifier = Modifier.size(118.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_retrobox_emblem),
                        contentDescription = "Emblema RETROBOX",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Text(
                    text = "RETROBOX",
                    style = MaterialTheme.typography.displayLarge,
                    color = RetroTextPrimary
                )
                Text(
                    text = "CENTRAL DE JOGOS PARA TV E PROJETOR • ANDROID 13 (1 GB RAM)",
                    style = MaterialTheme.typography.labelLarge,
                    color = IceBlue
                )
            }

            // Direita: Diagnóstico de inicialização e botão Entrar
            Column(
                modifier = Modifier.weight(1.1f),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = GlassNavy,
                    border = BorderStroke(1.dp, GlassHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BootCheckRow(
                            label = "Armazenamento USB (SAF):",
                            value = when (usbState) {
                                is UsbStorageState.Connected -> "${usbState.folderName} (${usbState.totalRoms} ROMs)"
                                is UsbStorageState.Scanning -> "Varrendo ${usbState.currentFolder}..."
                                is UsbStorageState.Disconnected -> "Pendrive desconectado"
                                is UsbStorageState.Error -> "Erro de leitura USB"
                                UsbStorageState.NotConfigured -> "Aguardando pasta ROMS"
                            },
                            isOk = usbState is UsbStorageState.Connected
                        )
                        BootCheckRow(
                            label = "DualShock 4 Bluetooth:",
                            value = if (controllerStatus.isConnected) {
                                controllerStatus.deviceName
                            } else {
                                "Pronto para parear"
                            },
                            isOk = controllerStatus.isConnected
                        )
                        BootCheckRow(
                            label = "Motores Libretro NDK:",
                            value = if (bridgeReady && integratedCoresCount > 0) {
                                "$integratedCoresCount/12 sistemas nativos (.so)"
                            } else if (bridgeReady) {
                                "Ponte JNI pronta"
                            } else {
                                "Modo verificação JVM"
                            },
                            isOk = bridgeReady && integratedCoresCount > 0
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Button(
                        onClick = onContinue,
                        modifier = Modifier
                            .testTag("splash_enter_button")
                            .height(50.dp)
                            .onFocusChanged { enterFocused = it.isFocused },
                        shape = RoundedCornerShape(25.dp),
                        border = if (enterFocused) BorderStroke(2.5.dp, IceBlueSoft) else null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (enterFocused) IceBlueSoft else RetroTextPrimary,
                            contentColor = VoidBlack
                        )
                    ) {
                        Text(
                            text = "Entrar no RETROBOX",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }

                    if (!bootComplete) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                color = IceBlue,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Carregando catálogo...",
                                style = MaterialTheme.typography.bodySmall,
                                color = RetroTextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BootCheckRow(
    label: String,
    value: String,
    isOk: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (isOk) StatusGreen else StatusAmber)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = RetroTextSecondary
        )
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = RetroTextPrimary
        )
    }
}
