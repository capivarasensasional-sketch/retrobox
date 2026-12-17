package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.UsbOff
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as ComposeSize
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size
import com.example.domain.model.ConsoleSystem
import com.example.domain.model.ControllerDeviceStatus
import com.example.domain.model.GameLaunchResult
import com.example.domain.model.GameRom
import com.example.domain.model.UsbStorageState
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassHairline
import com.example.ui.theme.GlassNavy
import com.example.ui.theme.GlassNavyElevated
import com.example.ui.theme.IceBlue
import com.example.ui.theme.IceBlueSoft
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.RetroBorderSubtle
import com.example.ui.theme.RetroObsidian
import com.example.ui.theme.RetroSurface
import com.example.ui.theme.RetroSurfaceHigh
import com.example.ui.theme.RetroTextMuted
import com.example.ui.theme.RetroTextPrimary
import com.example.ui.theme.RetroTextSecondary
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed

@Composable
fun RetroTopStatusHud(
    title: String,
    usbState: UsbStorageState,
    controllerStatus: ControllerDeviceStatus,
    onUsbClick: () -> Unit,
    onControllerClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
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
                    .background(Brush.linearGradient(listOf(ElectricBlue, IceBlue)))
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = RetroTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val (usbLabel, usbColor, usbIcon) = when (usbState) {
                is UsbStorageState.Connected -> Triple(
                    "${usbState.folderName} (${usbState.totalRoms})",
                    StatusGreen,
                    Icons.Default.Usb
                )
                is UsbStorageState.Scanning -> Triple(
                    "Lendo USB...",
                    NeonBlue,
                    Icons.Default.Usb
                )
                is UsbStorageState.Disconnected -> Triple(
                    "USB Off",
                    StatusRed,
                    Icons.Default.UsbOff
                )
                is UsbStorageState.Error -> Triple(
                    "Erro USB",
                    StatusRed,
                    Icons.Default.UsbOff
                )
                UsbStorageState.NotConfigured -> Triple(
                    "USB",
                    StatusAmber,
                    Icons.Default.Usb
                )
            }

            StatusPillChip(
                label = usbLabel,
                accentColor = usbColor,
                icon = usbIcon,
                contentDescription = "Status do pendrive USB",
                testTag = "hud_usb_chip",
                onClick = onUsbClick
            )

            StatusPillChip(
                label = if (controllerStatus.isConnected) {
                    if (controllerStatus.isDualShock4) "DS4" else "Controle"
                } else {
                    "Sem Controle"
                },
                accentColor = if (controllerStatus.isConnected) IceBlue else RetroTextMuted,
                icon = Icons.Default.SportsEsports,
                contentDescription = "Status do controle DualShock 4",
                testTag = "hud_controller_chip",
                onClick = onControllerClick
            )
        }
    }
}

@Composable
fun StatusPillChip(
    label: String,
    accentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        modifier = Modifier
            .testTag(testTag)
            .onFocusChanged { focused = it.isFocused }
            .height(48.dp),
        shape = RoundedCornerShape(24.dp),
        color = if (focused) GlassNavyElevated else GlassNavy,
        border = BorderStroke(
            width = if (focused) 2.dp else 1.dp,
            color = if (focused) IceBlueSoft else accentColor.copy(alpha = 0.45f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = RetroTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Símbolo geométrico original para cada sistema retrô (sem logotipos proprietários).
 */
@Composable
fun ConsoleMinimalSymbol(
    console: ConsoleSystem,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = size.minDimension * 0.08f)
        when (console) {
            ConsoleSystem.NES, ConsoleSystem.SNES, ConsoleSystem.MEGA_DRIVE, ConsoleSystem.MASTER_SYSTEM -> {
                // Cartucho minimalista estilizado
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(size.width * 0.16f, size.height * 0.12f),
                    size = ComposeSize(size.width * 0.68f, size.height * 0.76f),
                    cornerRadius = CornerRadius(size.minDimension * 0.12f),
                    style = stroke
                )
                drawRoundRect(
                    color = tint.copy(alpha = 0.35f),
                    topLeft = Offset(size.width * 0.28f, size.height * 0.26f),
                    size = ComposeSize(size.width * 0.44f, size.height * 0.34f),
                    cornerRadius = CornerRadius(size.minDimension * 0.06f)
                )
                drawLine(
                    color = tint,
                    start = Offset(size.width * 0.28f, size.height * 0.74f),
                    end = Offset(size.width * 0.72f, size.height * 0.74f),
                    strokeWidth = size.minDimension * 0.07f
                )
            }
            ConsoleSystem.GAME_BOY, ConsoleSystem.GAME_BOY_COLOR, ConsoleSystem.GAME_AND_WATCH -> {
                // Portátil vertical clássico
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(size.width * 0.22f, size.height * 0.1f),
                    size = ComposeSize(size.width * 0.56f, size.height * 0.8f),
                    cornerRadius = CornerRadius(size.minDimension * 0.14f),
                    style = stroke
                )
                drawRoundRect(
                    color = tint.copy(alpha = 0.38f),
                    topLeft = Offset(size.width * 0.32f, size.height * 0.2f),
                    size = ComposeSize(size.width * 0.36f, size.height * 0.28f),
                    cornerRadius = CornerRadius(size.minDimension * 0.05f)
                )
                drawCircle(
                    color = tint,
                    radius = size.minDimension * 0.06f,
                    center = Offset(size.width * 0.62f, size.height * 0.68f)
                )
            }
            ConsoleSystem.GAME_BOY_ADVANCE -> {
                // Portátil horizontal estilizado
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(size.width * 0.08f, size.height * 0.24f),
                    size = ComposeSize(size.width * 0.84f, size.height * 0.52f),
                    cornerRadius = CornerRadius(size.minDimension * 0.2f),
                    style = stroke
                )
                drawRoundRect(
                    color = tint.copy(alpha = 0.38f),
                    topLeft = Offset(size.width * 0.28f, size.height * 0.33f),
                    size = ComposeSize(size.width * 0.44f, size.height * 0.34f),
                    cornerRadius = CornerRadius(size.minDimension * 0.06f)
                )
            }
            ConsoleSystem.PLAYSTATION_1, ConsoleSystem.SEGA_SATURN, ConsoleSystem.PC_ENGINE -> {
                // Mídia óptica / disco minimalista
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    color = tint,
                    radius = size.minDimension * 0.38f,
                    center = center,
                    style = stroke
                )
                drawCircle(
                    color = tint.copy(alpha = 0.3f),
                    radius = size.minDimension * 0.22f,
                    center = center
                )
                drawCircle(
                    color = MidnightNavy,
                    radius = size.minDimension * 0.09f,
                    center = center
                )
            }
            ConsoleSystem.ATARI_JAGUAR -> {
                // Losango / módulo futurista
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(size.width * 0.14f, size.height * 0.2f),
                    size = ComposeSize(size.width * 0.72f, size.height * 0.6f),
                    cornerRadius = CornerRadius(size.minDimension * 0.18f),
                    style = stroke
                )
                drawCircle(
                    color = tint,
                    radius = size.minDimension * 0.1f,
                    center = Offset(size.width * 0.5f, size.height * 0.5f)
                )
            }
        }
    }
}

@Composable
fun UsbWarningBanner(
    usbState: UsbStorageState,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (title, message, actionText) = when (usbState) {
        is UsbStorageState.Disconnected -> Triple(
            "Pendrive USB desconectado",
            usbState.reason,
            "Reconectar"
        )
        is UsbStorageState.Error -> Triple(
            usbState.title,
            usbState.message,
            "Corrigir USB"
        )
        UsbStorageState.NotConfigured -> Triple(
            "Nenhum pendrive configurado",
            "Conecte o pendrive FAT32 e escolha a pasta ROMS para listar os jogos diretamente.",
            "Selecionar Pasta"
        )
        else -> return
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        shape = RoundedCornerShape(18.dp),
        color = GlassNavy,
        border = BorderStroke(
            1.dp,
            (if (usbState is UsbStorageState.NotConfigured) IceBlue else StatusRed).copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = if (usbState is UsbStorageState.NotConfigured) {
                        Icons.Default.Usb
                    } else {
                        Icons.Default.ErrorOutline
                    },
                    contentDescription = title,
                    tint = if (usbState is UsbStorageState.NotConfigured) IceBlue else StatusRed,
                    modifier = Modifier.size(24.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = RetroTextPrimary
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = RetroTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Button(
                onClick = onActionClick,
                modifier = Modifier
                    .testTag("usb_banner_action_button")
                    .height(48.dp),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricBlue,
                    contentColor = RetroTextPrimary
                )
            ) {
                Text(text = actionText, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun RomCoverArtwork(
    rom: GameRom,
    modifier: Modifier = Modifier
) {
    val console = rom.console ?: ConsoleSystem.NES
    val primaryAccent = Color(console.accentHex)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        MidnightNavy,
                        GlassNavyElevated,
                        primaryAccent.copy(alpha = 0.22f)
                    )
                )
            )
            .border(1.dp, GlassHairline, RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (!rom.coverUri.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(rom.coverUri)
                    .size(Size(220, 300))
                    .build(),
                contentDescription = "Capa de ${rom.title}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.Start
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ElectricBlue.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, IceBlue.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = console.shortName.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = IceBlueSoft,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                ConsoleMinimalSymbol(
                    console = console,
                    tint = IceBlue.copy(alpha = 0.72f),
                    modifier = Modifier
                        .size(46.dp)
                        .align(Alignment.CenterHorizontally)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = ".${rom.extension.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = IceBlue
                    )
                    Text(
                        text = rom.formattedSize,
                        style = MaterialTheme.typography.labelSmall,
                        color = RetroTextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun RomGameCard(
    rom: GameRom,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    onFocused: (() -> Unit)? = null
) {
    var focused by remember { mutableStateOf(false) }
    val highlighted = focused || isSelected
    val scale by animateFloatAsState(
        targetValue = if (highlighted) 1.03f else 1f,
        animationSpec = tween(durationMillis = 140),
        label = "cardFocusScale"
    )
    val console = rom.console
    val borderColor = when {
        focused -> IceBlueSoft
        isSelected -> ElectricBlue
        else -> RetroBorderSubtle
    }

    Surface(
        modifier = modifier
            .testTag("rom_card_${rom.id}")
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .onFocusChanged { state ->
                focused = state.isFocused
                if (state.isFocused) {
                    onFocused?.invoke()
                }
            }
            .focusable()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (highlighted) GlassNavyElevated else GlassNavy,
        border = BorderStroke(if (highlighted) 2.5.dp else 1.dp, borderColor),
        tonalElevation = if (highlighted) 6.dp else 1.dp
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.85f)
            ) {
                RomCoverArtwork(
                    rom = rom,
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("favorite_btn_${rom.id}")
                ) {
                    Icon(
                        imageVector = if (rom.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (rom.isFavorite) "Remover dos favoritos" else "Adicionar aos favoritos",
                        tint = if (rom.isFavorite) IceBlueSoft else RetroTextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = rom.title,
                style = MaterialTheme.typography.titleSmall,
                color = RetroTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${console?.shortName ?: rom.consoleId.uppercase()} • ${rom.formattedSize}",
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) IceBlue else RetroTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GameLaunchStatusDialog(
    result: GameLaunchResult,
    onDismiss: () -> Unit,
    onGoToEngines: () -> Unit,
    onGoToUsb: () -> Unit
) {
    when (result) {
        is GameLaunchResult.AwaitingNativeCore -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = RetroSurface,
                titleContentColor = RetroTextPrimary,
                textContentColor = RetroTextSecondary,
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Memory,
                        contentDescription = "Motor Libretro",
                        tint = StatusAmber,
                        modifier = Modifier.size(32.dp)
                    )
                },
                title = {
                    Text(
                        text = "Núcleo Aguardando Integração NDK",
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = result.rom.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = RetroTextPrimary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = StatusGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Leitura direta SAF verificada no pendrive (${result.rom.formattedSize})",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusGreen
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = RetroObsidian,
                            border = BorderStroke(1.dp, RetroBorderSubtle)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Console: ${result.console.displayName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RetroTextPrimary
                                )
                                Text(
                                    text = "Núcleo alvo: ${result.console.coreSpec.coreName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IceBlue
                                )
                                Text(
                                    text = "Biblioteca esperada: ${result.console.coreSpec.sharedLibraryName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonBlue
                                )
                            }
                        }
                        Text(
                            text = result.reason,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = onGoToEngines,
                        modifier = Modifier
                            .testTag("dialog_engines_button")
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                    ) {
                        Text("Ver Motores NDK")
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .testTag("dialog_close_button")
                            .height(48.dp)
                    ) {
                        Text("Fechar")
                    }
                }
            )
        }

        is GameLaunchResult.UsbAccessError -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = RetroSurface,
                icon = {
                    Icon(
                        imageVector = Icons.Default.UsbOff,
                        contentDescription = "Erro USB",
                        tint = StatusRed,
                        modifier = Modifier.size(32.dp)
                    )
                },
                title = {
                    Text(
                        text = "Pendrive Indisponível",
                        style = MaterialTheme.typography.headlineSmall,
                        color = RetroTextPrimary
                    )
                },
                text = {
                    Text(
                        text = result.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = RetroTextSecondary
                    )
                },
                confirmButton = {
                    Button(
                        onClick = onGoToUsb,
                        modifier = Modifier
                            .testTag("dialog_usb_fix_button")
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                    ) {
                        Text("Gerenciador USB")
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .testTag("dialog_usb_close_button")
                            .height(48.dp)
                    ) {
                        Text("Voltar")
                    }
                }
            )
        }

        is GameLaunchResult.ReadyToLaunch -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = RetroSurface,
                icon = {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Núcleo pronto",
                        tint = StatusGreen,
                        modifier = Modifier.size(32.dp)
                    )
                },
                title = {
                    Text(
                        text = "Núcleo Nativo Detectado",
                        style = MaterialTheme.typography.headlineSmall,
                        color = RetroTextPrimary
                    )
                },
                text = {
                    Text(
                        text = "O núcleo ${result.console.coreSpec.sharedLibraryName} foi localizado para ${result.rom.title}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = RetroTextSecondary
                    )
                },
                confirmButton = {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StatusGreen)
                    ) {
                        Text("OK", fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    }
}

@Composable
fun ControllerButtonHintsBar(
    hints: List<Pair<String, String>>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        hints.forEach { (keyLabel, actionLabel) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = GlassNavy,
                    border = BorderStroke(1.dp, GlassHairline)
                ) {
                    Text(
                        text = keyLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = IceBlueSoft,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = RetroTextSecondary
                )
            }
        }
    }
}
