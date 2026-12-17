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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.ConsoleSystem
import com.example.domain.model.GameRom
import com.example.domain.model.UsbStorageState
import com.example.ui.components.ConsoleMinimalSymbol
import com.example.ui.components.ControllerButtonHintsBar
import com.example.ui.components.RomGameCard
import com.example.ui.components.UsbWarningBanner
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassHairline
import com.example.ui.theme.GlassNavy
import com.example.ui.theme.IceBlue
import com.example.ui.theme.IceBlueSoft
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.RetroBorderSubtle
import com.example.ui.theme.RetroTextPrimary
import com.example.ui.theme.RetroTextSecondary
import com.example.ui.theme.VoidBlack

/**
 * Biblioteca widescreen 16:9 estilo PS5 com filtros horizontais por console,
 * busca discreta e grade ampla para TV/Projetor.
 */
@Composable
fun LibraryScreen(
    roms: List<GameRom>,
    consoleCounts: Map<String, Int>,
    selectedConsoleId: String?,
    searchQuery: String,
    usbState: UsbStorageState,
    onSelectConsoleFilter: (String?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenGameDetails: (GameRom) -> Unit,
    onToggleFavorite: (GameRom) -> Unit,
    onGoToUsbManager: () -> Unit
) {
    val activeConsole = selectedConsoleId?.let { ConsoleSystem.fromId(it) }
    val accent = activeConsole?.let { Color(it.accentHex) } ?: ElectricBlue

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
                            VoidBlack.copy(alpha = 0.60f),
                            MidnightNavy.copy(alpha = 0.88f),
                            VoidBlack.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 80.dp, bottom = 14.dp)
        ) {
            if (usbState is UsbStorageState.Disconnected || usbState is UsbStorageState.Error) {
                UsbWarningBanner(
                    usbState = usbState,
                    onActionClick = onGoToUsbManager
                )
            }

            // Linha única superior: Filtros de console à esquerda + busca compacta à direita
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        val totalAll = consoleCounts.values.sum()
                        FilterChip(
                            selected = selectedConsoleId == null,
                            onClick = { onSelectConsoleFilter(null) },
                            label = { Text("Todos ($totalAll)") },
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .testTag("filter_all")
                                .height(48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricBlue.copy(alpha = 0.30f),
                                selectedLabelColor = RetroTextPrimary,
                                containerColor = GlassNavy,
                                labelColor = RetroTextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedConsoleId == null,
                                borderColor = RetroBorderSubtle,
                                selectedBorderColor = IceBlueSoft
                            )
                        )
                    }
                    items(ConsoleSystem.entries, key = { it.id }) { console ->
                        val count = consoleCounts[console.id] ?: 0
                        FilterChip(
                            selected = selectedConsoleId == console.id,
                            onClick = { onSelectConsoleFilter(console.id) },
                            leadingIcon = {
                                ConsoleMinimalSymbol(
                                    console = console,
                                    tint = if (selectedConsoleId == console.id) IceBlueSoft else Color(console.accentHex),
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("${console.shortName} ($count)") },
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .testTag("filter_${console.id}")
                                .height(48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.28f),
                                selectedLabelColor = IceBlueSoft,
                                containerColor = GlassNavy,
                                labelColor = RetroTextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedConsoleId == console.id,
                                borderColor = RetroBorderSubtle,
                                selectedBorderColor = IceBlueSoft
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Buscar jogo...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Buscar",
                            tint = IceBlue
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.testTag("library_clear_search")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Limpar busca",
                                    tint = RetroTextSecondary
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IceBlueSoft,
                        unfocusedBorderColor = RetroBorderSubtle,
                        focusedContainerColor = GlassNavy,
                        unfocusedContainerColor = GlassNavy,
                        focusedTextColor = RetroTextPrimary,
                        unfocusedTextColor = RetroTextPrimary
                    ),
                    modifier = Modifier
                        .width(270.dp)
                        .testTag("library_search_input")
                )
            }

            if (roms.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = GlassNavy,
                        border = BorderStroke(1.dp, GlassHairline)
                    ) {
                        Row(
                            modifier = Modifier.padding(28.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VideoLibrary,
                                contentDescription = null,
                                tint = IceBlue,
                                modifier = Modifier.size(48.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f, fill = false),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (selectedConsoleId != null || searchQuery.isNotBlank()) {
                                        "Nenhum jogo encontrado para ${activeConsole?.displayName ?: "este filtro"}"
                                    } else {
                                        "Biblioteca vazia — conecte o pendrive USB"
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = RetroTextPrimary
                                )
                                Text(
                                    text = "Selecione a pasta ROMS no pendrive FAT32 para carregar os jogos diretamente sem cópia interna.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = RetroTextSecondary
                                )
                            }
                            Button(
                                onClick = onGoToUsbManager,
                                modifier = Modifier
                                    .testTag("library_empty_usb_btn")
                                    .height(48.dp),
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RetroTextPrimary,
                                    contentColor = VoidBlack
                                )
                            ) {
                                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Abrir USB")
                            }
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 166.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 32.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(roms, key = { it.id }) { rom ->
                        RomGameCard(
                            rom = rom,
                            onClick = { onOpenGameDetails(rom) },
                            onToggleFavorite = { onToggleFavorite(rom) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (activeConsole != null) {
                        "${activeConsole.displayName} • ${roms.size} jogo(s)"
                    } else {
                        "Biblioteca completa • ${roms.size} jogo(s)"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = IceBlue
                )
                ControllerButtonHintsBar(
                    hints = listOf(
                        "D-Pad" to "Mover",
                        "✕" to "Detalhes",
                        "L1 / R1" to "Abas",
                        "○" to "Voltar"
                    )
                )
            }
        }
    }
}
