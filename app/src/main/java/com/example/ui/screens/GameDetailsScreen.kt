package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size
import com.example.R
import com.example.domain.model.CoreAvailability
import com.example.domain.model.EngineCoreStatus
import com.example.domain.model.GameRom
import com.example.ui.components.ConsoleMinimalSymbol
import com.example.ui.components.ControllerButtonHintsBar
import com.example.ui.components.RomCoverArtwork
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
import com.example.ui.theme.StatusRed
import com.example.ui.theme.VoidBlack
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Tela de Detalhes do Jogo 16:9 widescreen estilo PS5:
 * - Arte de fundo em tela cheia com gradientes escuros e azul-marinho
 * - Capa grande à esquerda
 * - Título, descrição, botão INICIAR, favoritar, último progresso e motor à direita
 */
@Composable
fun GameDetailsScreen(
    rom: GameRom?,
    coreStatus: EngineCoreStatus?,
    checkSavePresence: suspend (String) -> Pair<Boolean, Boolean>,
    onBack: () -> Unit,
    onLaunchGame: (GameRom) -> Unit,
    onToggleFavorite: (GameRom) -> Unit,
    onOpenEngines: () -> Unit
) {
    if (rom == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(VoidBlack),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Jogo não encontrado no catálogo atual.",
                    style = MaterialTheme.typography.titleLarge,
                    color = RetroTextPrimary
                )
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, GlassHairline)
                ) {
                    Text("Voltar", color = RetroTextPrimary)
                }
            }
        }
        return
    }

    var savePresence by remember(rom.id) { mutableStateOf(false to false) }
    LaunchedEffect(rom.id) {
        savePresence = checkSavePresence(rom.id)
    }

    val console = rom.console
    val accent = Color(console?.accentHex ?: 0xFF0070F3)

    Box(modifier = Modifier.fillMaxSize()) {
        // Fundo panorâmico em tela cheia
        Image(
            painter = painterResource(id = R.drawable.img_retrobox_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.7f,
            modifier = Modifier.fillMaxSize()
        )
        if (!rom.coverUri.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(rom.coverUri)
                    .size(Size(480, 270))
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.30f,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            VoidBlack.copy(alpha = 0.90f),
                            MidnightNavy.copy(alpha = 0.84f),
                            accent.copy(alpha = 0.14f)
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            VoidBlack.copy(alpha = 0.45f),
                            Color.Transparent,
                            VoidBlack.copy(alpha = 0.92f)
                        )
                    )
                )
        )

        // Composição horizontal exclusiva para TV / Projetor 16:9
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 36.dp, end = 36.dp, top = 84.dp, bottom = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(32.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Esquerda: Capa grande com identidade do sistema
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.width(248.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = GlassNavy,
                    border = BorderStroke(2.dp, GlassHairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.78f)
                ) {
                    RomCoverArtwork(
                        rom = rom,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = GlassNavy.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (console != null) {
                            ConsoleMinimalSymbol(
                                console = console,
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = "${console?.displayName ?: rom.consoleId.uppercase()} • ${console?.releaseYear ?: ""}",
                            style = MaterialTheme.typography.labelLarge,
                            color = RetroTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Direita: Metadados, INICIAR, Favoritar, Último Progresso + Motor
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                GameDetailsMetadataColumn(
                    rom = rom,
                    coreStatus = coreStatus,
                    hasSramSave = savePresence.first,
                    hasStateSlot1 = savePresence.second,
                    onBack = onBack,
                    onLaunchGame = onLaunchGame,
                    onToggleFavorite = onToggleFavorite,
                    onOpenEngines = onOpenEngines
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    ControllerButtonHintsBar(
                        hints = listOf(
                            "D-Pad" to "Navegar",
                            "✕" to "Confirmar",
                            "○" to "Voltar",
                            "OPTIONS" to "Configurações"
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun GameDetailsMetadataColumn(
    rom: GameRom,
    coreStatus: EngineCoreStatus?,
    hasSramSave: Boolean,
    hasStateSlot1: Boolean,
    onBack: () -> Unit,
    onLaunchGame: (GameRom) -> Unit,
    onToggleFavorite: (GameRom) -> Unit,
    onOpenEngines: () -> Unit
) {
    val console = rom.console
    val availability = coreStatus?.availability ?: CoreAvailability.AWAITING_NATIVE_INTEGRATION
    val canLaunch = availability != CoreAvailability.AWAITING_NATIVE_INTEGRATION
    val (statusColor, statusTitle, ctaLabel) = when (availability) {
        CoreAvailability.READY -> Triple(StatusGreen, "Motor Libretro Integrado", "INICIAR")
        CoreAvailability.EXPERIMENTAL_LOW_RAM -> Triple(
            StatusAmber,
            "Experimental em 1 GB RAM (Núcleo Integrado)",
            "INICIAR (EXPERIMENTAL)"
        )
        CoreAvailability.AWAITING_NATIVE_INTEGRATION -> Triple(
            StatusRed,
            "Núcleo Ausente para ABI ${coreStatus?.detectedAbi ?: "-"}",
            "Verificar Motor"
        )
    }

    val shortSummary = buildString {
        append("Título clássico de ${console?.displayName ?: rom.consoleId.uppercase()}")
        if (console != null) {
            append(" (${console.manufacturer}, ${console.releaseYear})")
        }
        append(" em formato .${rom.extension.uppercase()} (${rom.formattedSize}), executado diretamente de '${rom.relativeFolder}' no pendrive via SAF.")
    }

    var launchFocused by remember { mutableStateOf(false) }
    var favFocused by remember { mutableStateOf(false) }
    var backFocused by remember { mutableStateOf(false) }
    var enginesFocused by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = rom.title,
            style = MaterialTheme.typography.displayMedium,
            color = RetroTextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = shortSummary,
            style = MaterialTheme.typography.bodyLarge,
            color = RetroTextSecondary
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { onLaunchGame(rom) },
                modifier = Modifier
                    .testTag("details_launch_button")
                    .height(48.dp)
                    .onFocusChanged { launchFocused = it.isFocused },
                shape = RoundedCornerShape(24.dp),
                border = if (launchFocused) BorderStroke(2.5.dp, IceBlueSoft) else null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        launchFocused -> IceBlueSoft
                        canLaunch -> RetroTextPrimary
                        else -> StatusAmber
                    },
                    contentColor = VoidBlack
                )
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = ctaLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = { onToggleFavorite(rom) },
                modifier = Modifier
                    .testTag("details_favorite_button")
                    .height(48.dp)
                    .onFocusChanged { favFocused = it.isFocused },
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(
                    width = if (favFocused || rom.isFavorite) 2.dp else 1.dp,
                    color = if (favFocused || rom.isFavorite) IceBlueSoft else GlassHairline
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (favFocused) GlassNavyElevated else GlassNavy.copy(alpha = 0.78f),
                    contentColor = RetroTextPrimary
                )
            ) {
                Icon(
                    imageVector = if (rom.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = null,
                    tint = if (rom.isFavorite) IceBlueSoft else RetroTextSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = if (rom.isFavorite) "Favoritado" else "Favoritar")
            }

            OutlinedButton(
                onClick = onBack,
                modifier = Modifier
                    .testTag("details_back_button")
                    .height(48.dp)
                    .onFocusChanged { backFocused = it.isFocused },
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(
                    width = if (backFocused) 2.dp else 1.dp,
                    color = if (backFocused) IceBlueSoft else GlassHairline
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (backFocused) GlassNavyElevated else GlassNavy.copy(alpha = 0.78f),
                    contentColor = RetroTextPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Voltar",
                    tint = IceBlueSoft,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Voltar")
            }
        }

        // Linha dupla lado a lado: Último Progresso + Motor Libretro NDK
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val hasProgress = rom.lastPlayedAt > 0L || rom.playCount > 0 || hasSramSave || hasStateSlot1
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = GlassNavy,
                border = BorderStroke(1.dp, RetroBorderSubtle),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (hasSramSave || hasStateSlot1) Icons.Default.Save else Icons.Default.History,
                            contentDescription = null,
                            tint = IceBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (hasProgress) "ÚLTIMO PROGRESSO" else "ARQUIVO E SESSÃO",
                            style = MaterialTheme.typography.labelMedium,
                            color = IceBlue
                        )
                    }

                    if (rom.lastPlayedAt > 0L) {
                        val dateLabel = SimpleDateFormat("dd/MM/yyyy 'às' HH:mm", Locale.getDefault())
                            .format(Date(rom.lastPlayedAt))
                        DetailRow("Última execução:", dateLabel)
                    } else {
                        DetailRow("Última execução:", "Ainda não iniciado")
                    }

                    DetailRow("Sessões:", "${rom.playCount} vez(es)")

                    val saveSummary = when {
                        hasSramSave && hasStateSlot1 -> "SRAM (.srm) • Slot 1"
                        hasSramSave -> "SRAM (.srm)"
                        hasStateSlot1 -> "Save State Slot 1"
                        else -> "Sem save gravado"
                    }
                    DetailRow("Progresso salvo:", saveSummary)
                    DetailRow("Arquivo:", rom.fileName)
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = GlassNavy,
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Memory,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = statusTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = statusColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${console?.coreSpec?.coreName ?: "-"} (${console?.coreSpec?.sharedLibraryName ?: "-"}) • ABI ${coreStatus?.detectedAbi ?: "-"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = RetroTextPrimary
                    )
                    Text(
                        text = console?.coreSpec?.biosHint ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = RetroTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    OutlinedButton(
                        onClick = onOpenEngines,
                        modifier = Modifier
                            .testTag("details_engines_button")
                            .height(48.dp)
                            .onFocusChanged { enginesFocused = it.isFocused },
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(
                            width = if (enginesFocused) 2.dp else 1.dp,
                            color = if (enginesFocused) IceBlueSoft else GlassHairline
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (enginesFocused) GlassNavyElevated else Color.Transparent,
                            contentColor = RetroTextPrimary
                        )
                    ) {
                        Text("Configurar Motores NDK")
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = RetroTextSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = RetroTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
