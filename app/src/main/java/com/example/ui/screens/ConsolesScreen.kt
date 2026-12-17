package com.example.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.ConsoleSystem
import com.example.domain.model.CoreAvailability
import com.example.domain.model.EngineCoreStatus
import com.example.ui.components.ConsoleMinimalSymbol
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
import com.example.ui.theme.StatusRed
import com.example.ui.theme.VoidBlack

/**
 * Seleção horizontal de consoles em tela cheia 16:9 estilo console de sala.
 */
@Composable
fun ConsolesScreen(
    consoleCounts: Map<String, Int>,
    coreStatuses: List<EngineCoreStatus>,
    onSelectConsole: (ConsoleSystem) -> Unit
) {
    val statusById = remember(coreStatuses) { coreStatuses.associateBy { it.console.id } }
    var focusedConsole by remember { mutableStateOf(ConsoleSystem.entries.first()) }
    val focusedCount = consoleCounts[focusedConsole.id] ?: 0
    val focusedStatus = statusById[focusedConsole.id]
    val focusedAvailability = focusedStatus?.availability ?: CoreAvailability.AWAITING_NATIVE_INTEGRATION
    val focusedAccent = Color(focusedConsole.accentHex)

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_retrobox_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.72f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            VoidBlack.copy(alpha = 0.90f),
                            MidnightNavy.copy(alpha = 0.74f),
                            focusedAccent.copy(alpha = 0.16f)
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            VoidBlack.copy(alpha = 0.45f),
                            Color.Transparent,
                            VoidBlack.copy(alpha = 0.95f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 82.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Fileira horizontal de consoles (região superior/central)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "SISTEMAS DE VIDEOGAME (${ConsoleSystem.entries.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = IceBlue,
                    modifier = Modifier.padding(horizontal = 36.dp)
                )

                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("consoles_horizontal_list"),
                    contentPadding = PaddingValues(horizontal = 36.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    items(ConsoleSystem.entries, key = { it.id }) { console ->
                        val count = consoleCounts[console.id] ?: 0
                        val coreStatus = statusById[console.id]
                        Ps5ConsoleTile(
                            console = console,
                            romCount = count,
                            availability = coreStatus?.availability ?: CoreAvailability.AWAITING_NATIVE_INTEGRATION,
                            isSelected = console == focusedConsole,
                            onFocused = { focusedConsole = console },
                            onClick = {
                                if (focusedConsole == console) {
                                    onSelectConsole(console)
                                } else {
                                    focusedConsole = console
                                }
                            }
                        )
                    }
                }
            }

            // Região inferior: Identidade do console selecionado + Ação + Dicas de controle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 36.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Row(
                    modifier = Modifier.weight(1.3f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = GlassNavy,
                        border = BorderStroke(1.5.dp, focusedAccent.copy(alpha = 0.6f)),
                        modifier = Modifier.size(92.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            ConsoleMinimalSymbol(
                                console = focusedConsole,
                                tint = focusedAccent,
                                modifier = Modifier.size(50.dp)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val (statusColor, statusLabel) = when (focusedAvailability) {
                            CoreAvailability.READY -> StatusGreen to "Motor ${focusedConsole.coreSpec.coreName} Integrado"
                            CoreAvailability.EXPERIMENTAL_LOW_RAM -> StatusAmber to "${focusedConsole.coreSpec.coreName} • Experimental (1 GB RAM)"
                            CoreAvailability.AWAITING_NATIVE_INTEGRATION -> StatusRed to "Núcleo ausente na ABI"
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "${focusedConsole.manufacturer.uppercase()} • ${focusedConsole.releaseYear}",
                                style = MaterialTheme.typography.labelLarge,
                                color = IceBlueSoft
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = statusColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            text = focusedConsole.displayName,
                            style = MaterialTheme.typography.displayLarge,
                            color = RetroTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = "$focusedCount jogo(s) encontrados  •  Extensões: ${
                                focusedConsole.extensions.joinToString(", ") { ".$it" }
                            }",
                            style = MaterialTheme.typography.bodyMedium,
                            color = RetroTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        var ctaFocused by remember { mutableStateOf(false) }
                        Button(
                            onClick = { onSelectConsole(focusedConsole) },
                            modifier = Modifier
                                .testTag("console_open_library_button")
                                .height(48.dp)
                                .onFocusChanged { ctaFocused = it.isFocused },
                            shape = RoundedCornerShape(24.dp),
                            border = if (ctaFocused) BorderStroke(2.5.dp, IceBlueSoft) else null,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (ctaFocused) IceBlueSoft else RetroTextPrimary,
                                contentColor = VoidBlack
                            )
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Abrir Jogos de ${focusedConsole.shortName}",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                ControllerButtonHintsBar(
                    hints = listOf(
                        "D-Pad" to "Escolher Sistema",
                        "✕" to "Abrir Biblioteca",
                        "○" to "Voltar"
                    )
                )
            }
        }
    }
}

@Composable
private fun Ps5ConsoleTile(
    console: ConsoleSystem,
    romCount: Int,
    availability: CoreAvailability,
    isSelected: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val active = focused || isSelected
    val accent = Color(console.accentHex)
    val tileWidth by animateDpAsState(
        targetValue = if (active) 204.dp else 166.dp,
        animationSpec = tween(durationMillis = 150),
        label = "consoleTileWidth"
    )
    val tileHeight by animateDpAsState(
        targetValue = if (active) 146.dp else 124.dp,
        animationSpec = tween(durationMillis = 150),
        label = "consoleTileHeight"
    )

    Surface(
        modifier = Modifier
            .testTag("console_card_${console.id}")
            .width(tileWidth)
            .height(tileHeight)
            .onFocusChanged { state ->
                focused = state.isFocused
                if (state.isFocused) onFocused()
            }
            .focusable()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = if (active) GlassNavyElevated else GlassNavy,
        border = BorderStroke(
            width = if (focused) 3.dp else if (isSelected) 2.5.dp else 1.dp,
            color = when {
                focused -> IceBlueSoft
                isSelected -> ElectricBlue
                else -> RetroBorderSubtle
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(
                            accent.copy(alpha = if (active) 0.24f else 0.12f),
                            Color.Transparent
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ConsoleMinimalSymbol(
                    console = console,
                    tint = if (active) accent else accent.copy(alpha = 0.85f),
                    modifier = Modifier.size(36.dp)
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ElectricBlue.copy(alpha = 0.24f),
                    border = BorderStroke(1.dp, GlassHairline)
                ) {
                    Text(
                        text = "$romCount",
                        style = MaterialTheme.typography.labelMedium,
                        color = IceBlueSoft,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = console.shortName,
                    style = MaterialTheme.typography.titleMedium,
                    color = RetroTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val statusHint = when (availability) {
                    CoreAvailability.READY -> "${console.manufacturer} • ${console.releaseYear}"
                    CoreAvailability.EXPERIMENTAL_LOW_RAM -> "Experimental (1 GB RAM)"
                    CoreAvailability.AWAITING_NATIVE_INTEGRATION -> "Ausente na ABI"
                }
                Text(
                    text = statusHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (availability == CoreAvailability.EXPERIMENTAL_LOW_RAM) StatusAmber else IceBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
