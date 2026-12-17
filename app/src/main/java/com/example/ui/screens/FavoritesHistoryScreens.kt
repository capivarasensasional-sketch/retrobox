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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.domain.model.GameRom
import com.example.ui.components.ControllerButtonHintsBar
import com.example.ui.components.RomGameCard
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassHairline
import com.example.ui.theme.GlassNavy
import com.example.ui.theme.IceBlue
import com.example.ui.theme.IceBlueSoft
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.RetroTextPrimary
import com.example.ui.theme.RetroTextSecondary
import com.example.ui.theme.VoidBlack

@Composable
fun FavoritesScreen(
    favorites: List<GameRom>,
    onOpenGameDetails: (GameRom) -> Unit,
    onToggleFavorite: (GameRom) -> Unit
) {
    WidescreenBackdropContainer {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 80.dp, bottom = 14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Favoritos • ${favorites.size} título(s) fixado(s)",
                    style = MaterialTheme.typography.titleMedium,
                    color = IceBlueSoft
                )
                ControllerButtonHintsBar(
                    hints = listOf(
                        "D-Pad" to "Navegar",
                        "✕" to "Detalhes",
                        "○" to "Voltar"
                    )
                )
            }

            if (favorites.isEmpty()) {
                EmptyCollectionCard(
                    icon = Icons.Default.Favorite,
                    accent = IceBlueSoft,
                    title = "Nenhum jogo nos favoritos",
                    subtitle = "Selecione qualquer título na Biblioteca ou Tela Inicial e marque como Favorito."
                )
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
                    items(favorites, key = { it.id }) { rom ->
                        RomGameCard(
                            rom = rom,
                            onClick = { onOpenGameDetails(rom) },
                            onToggleFavorite = { onToggleFavorite(rom) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(
    history: List<GameRom>,
    onOpenGameDetails: (GameRom) -> Unit,
    onToggleFavorite: (GameRom) -> Unit,
    onClearHistory: () -> Unit
) {
    WidescreenBackdropContainer {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 80.dp, bottom = 14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Jogados Recentemente • ${history.size} título(s)",
                    style = MaterialTheme.typography.titleMedium,
                    color = IceBlueSoft
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (history.isNotEmpty()) {
                        OutlinedButton(
                            onClick = onClearHistory,
                            modifier = Modifier
                                .testTag("history_clear_button")
                                .height(48.dp),
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, GlassHairline)
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Limpar Histórico", color = RetroTextPrimary)
                        }
                    }
                    ControllerButtonHintsBar(
                        hints = listOf(
                            "D-Pad" to "Navegar",
                            "✕" to "Detalhes",
                            "○" to "Voltar"
                        )
                    )
                }
            }

            if (history.isEmpty()) {
                EmptyCollectionCard(
                    icon = Icons.Default.History,
                    accent = ElectricBlue,
                    title = "Nenhum jogo executado recentemente",
                    subtitle = "Os jogos abertos a partir do pendrive aparecerão aqui para retorno rápido na TV."
                )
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
                    items(history, key = { it.id }) { rom ->
                        RomGameCard(
                            rom = rom,
                            onClick = { onOpenGameDetails(rom) },
                            onToggleFavorite = { onToggleFavorite(rom) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WidescreenBackdropContainer(content: @Composable () -> Unit) {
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
        content()
    }
}

@Composable
private fun EmptyCollectionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    title: String,
    subtitle: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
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
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(44.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = RetroTextPrimary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = RetroTextSecondary
                    )
                }
            }
        }
    }
}
