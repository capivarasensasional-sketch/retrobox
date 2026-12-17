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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.UsbOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.usb.UsbHardwareInfo
import com.example.domain.model.ConsoleSystem
import com.example.domain.model.UsbScanSummary
import com.example.domain.model.UsbStorageState
import com.example.ui.components.ControllerButtonHintsBar
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassHairline
import com.example.ui.theme.GlassNavy
import com.example.ui.theme.IceBlue
import com.example.ui.theme.IceBlueSoft
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.RetroBorderSubtle
import com.example.ui.theme.RetroTextPrimary
import com.example.ui.theme.RetroTextSecondary
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed
import com.example.ui.theme.VoidBlack
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Painel USB Widescreen 16:9 em duas colunas horizontais para TV / Projetor.
 */
@Composable
fun UsbManagerScreen(
    usbState: UsbStorageState,
    hardwareInfo: UsbHardwareInfo,
    lastSummary: UsbScanSummary?,
    consoleCounts: Map<String, Int>,
    onPickRomsFolder: () -> Unit,
    onRescanLibrary: () -> Unit,
    onVerifyConnection: () -> Unit,
    onClearConfiguration: () -> Unit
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
                .padding(top = 82.dp, start = 32.dp, end = 32.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Coluna Esquerda: Estado SAF + Ações principais
                val (statusTitle, statusDetail, accentColor, icon) = when (usbState) {
                    is UsbStorageState.Connected -> Quad(
                        "Pendrive Conectado: ${usbState.folderName}",
                        "${usbState.totalRoms} ROM(s) indexada(s) diretamente do pendrive (leitura sem cópia interna).",
                        StatusGreen,
                        Icons.Default.CheckCircle
                    )
                    is UsbStorageState.Scanning -> Quad(
                        "Varrendo pasta ${usbState.folderName}...",
                        "Analisados: ${usbState.scannedFiles} arquivo(s) • ROMs: ${usbState.foundRoms} • ${usbState.currentFolder}",
                        ElectricBlue,
                        Icons.Default.Usb
                    )
                    is UsbStorageState.Disconnected -> Quad(
                        "Pendrive Desconectado (${usbState.previousFolderName})",
                        usbState.reason,
                        StatusRed,
                        Icons.Default.UsbOff
                    )
                    is UsbStorageState.Error -> Quad(
                        usbState.title,
                        usbState.message,
                        StatusRed,
                        Icons.Default.UsbOff
                    )
                    UsbStorageState.NotConfigured -> Quad(
                        "Nenhuma pasta ROMS selecionada",
                        "Conecte o pendrive FAT32 de 8 GB no projetor AL-S338 e selecione a pasta ROMS via SAF.",
                        StatusAmber,
                        Icons.Default.Usb
                    )
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = GlassNavy,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .padding(22.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (usbState is UsbStorageState.Scanning) {
                                CircularProgressIndicator(
                                    color = IceBlueSoft,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(30.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = statusTitle,
                                    tint = accentColor,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = statusTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = RetroTextPrimary
                                )
                                Text(
                                    text = statusDetail,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = RetroTextSecondary
                                )
                            }
                        }

                        Text(
                            text = "Barramento USB Android: ${hardwareInfo.deviceSummary}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (hardwareInfo.massStorageConnected) StatusGreen else RetroTextSecondary
                        )

                        if (usbState is UsbStorageState.Connected && usbState.lastScanEpochMs > 0L) {
                            val formattedTime = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
                                .format(Date(usbState.lastScanEpochMs))
                            Text(
                                text = "Última atualização: $formattedTime",
                                style = MaterialTheme.typography.labelMedium,
                                color = IceBlue
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = onPickRomsFolder,
                                enabled = usbState !is UsbStorageState.Scanning,
                                modifier = Modifier
                                    .testTag("usb_pick_folder_button")
                                    .height(48.dp),
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RetroTextPrimary,
                                    contentColor = VoidBlack
                                )
                            ) {
                                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Selecionar Pasta ROMS", fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = onRescanLibrary,
                                enabled = usbState !is UsbStorageState.Scanning && usbState !is UsbStorageState.NotConfigured,
                                modifier = Modifier
                                    .testTag("usb_rescan_button")
                                    .height(48.dp),
                                shape = RoundedCornerShape(24.dp),
                                border = BorderStroke(1.dp, IceBlue.copy(alpha = 0.6f))
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, tint = IceBlueSoft, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Atualizar Biblioteca", color = IceBlueSoft)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(
                                onClick = onVerifyConnection,
                                modifier = Modifier
                                    .testTag("usb_verify_button")
                                    .height(48.dp),
                                shape = RoundedCornerShape(24.dp),
                                border = BorderStroke(1.dp, GlassHairline)
                            ) {
                                Text("Verificar Pendrive", color = RetroTextPrimary)
                            }
                            if (usbState !is UsbStorageState.NotConfigured) {
                                OutlinedButton(
                                    onClick = onClearConfiguration,
                                    modifier = Modifier
                                        .testTag("usb_clear_button")
                                        .height(48.dp),
                                    shape = RoundedCornerShape(24.dp),
                                    border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.5f))
                                ) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = null,
                                        tint = StatusRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Desvincular", color = StatusRed)
                                }
                            }
                        }
                    }
                }

                // Coluna Direita: Resumo do catálogo + Estrutura recomendada FAT32
                Column(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = GlassNavy,
                        border = BorderStroke(1.dp, RetroBorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "RESUMO DA BIBLIOTECA NO PENDRIVE",
                                style = MaterialTheme.typography.labelLarge,
                                color = IceBlueSoft
                            )
                            if (lastSummary != null) {
                                Text(
                                    text = "${lastSummary.totalRomsFound} ROMs • ${lastSummary.coversMatched} capa(s) • ${lastSummary.skippedFiles} ignorado(s) • ${lastSummary.durationMs} ms",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RetroTextSecondary
                                )
                            } else {
                                Text(
                                    text = "Total indexado: ${consoleCounts.values.sum()} jogo(s)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RetroTextSecondary
                                )
                            }

                            ConsoleSystem.entries.forEach { console ->
                                val count = consoleCounts[console.id] ?: 0
                                if (count > 0) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = console.displayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = RetroTextPrimary
                                        )
                                        Text(
                                            text = "$count ROM(s)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = IceBlue
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = GlassNavy,
                        border = BorderStroke(1.dp, GlassHairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "ESTRUTURA RECOMENDADA NO PENDRIVE FAT32",
                                style = MaterialTheme.typography.labelLarge,
                                color = IceBlueSoft
                            )
                            Text(
                                text = "Organize seus jogos em subpastas dentro de ROMS/ para identificação automática (incluindo .bin, .cue, .chd e .iso). Capas em ROMS/covers/ com o mesmo nome da ROM.",
                                style = MaterialTheme.typography.bodySmall,
                                color = RetroTextSecondary
                            )
                            Text(
                                text = "ROMS/NES  •  ROMS/SMS  •  ROMS/GB  •  ROMS/GW\nROMS/SNES •  ROMS/MD   •  ROMS/GBC •  ROMS/GBA\nROMS/PCE  •  ROMS/PS1  •  ROMS/SATURN • ROMS/JAGUAR",
                                style = MaterialTheme.typography.labelSmall,
                                color = IceBlue
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.End
            ) {
                ControllerButtonHintsBar(
                    hints = listOf(
                        "D-Pad" to "Navegar",
                        "✕" to "Confirmar",
                        "○" to "Voltar"
                    )
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
