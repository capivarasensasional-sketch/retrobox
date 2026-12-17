package com.example.ui.screens

import androidx.compose.animation.Crossfade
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import com.example.domain.model.ConsoleSystem
import com.example.domain.model.ControllerDeviceStatus
import com.example.domain.model.GameRom
import com.example.domain.model.UsbStorageState
import com.example.ui.components.ConsoleMinimalSymbol
import com.example.ui.components.ControllerButtonHintsBar
import com.example.ui.components.RomCoverArtwork
import com.example.ui.components.UsbWarningBanner
import com.example.ui.navigation.RetroboxRoutes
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
import com.example.ui.theme.VoidBlack

/**
 * Tela Inicial estilo PlayStation 5 para TV / Projetor 16:9:
 * - Fundo dinâmico em tela cheia vinculado ao jogo selecionado
 * - Fileira horizontal superior/central de capas
 * - Destaque em baixo à esquerda (nome, console, Iniciar, Favoritar, Detalhes)
 * - Jogos recentes e dicas de botões DualShock 4 em baixo à direita
 */
@Composable
fun HomeScreen(
    usbState: UsbStorageState,
    controllerStatus: ControllerDeviceStatus,
    allRoms: List<GameRom>,
    favoritesCount: Int,
    history: List<GameRom>,
    consoleCounts: Map<String, Int>,
    onNavigate: (String) -> Unit,
    onSelectConsole: (ConsoleSystem) -> Unit,
    onOpenGameDetails: (GameRom) -> Unit,
    onLaunchGame: (GameRom) -> Unit,
    onToggleFavorite: (GameRom) -> Unit
) {
    val showcaseGames = remember(history, allRoms) {
        val seen = LinkedHashMap<String, GameRom>()
        history.forEach { seen[it.id] = it }
        allRoms.forEach { seen.putIfAbsent(it.id, it) }
        seen.values.take(18).toList()
    }

    var selectedRomId by remember(showcaseGames) {
        mutableStateOf(showcaseGames.firstOrNull()?.id)
    }
    var selectedQuickConsole by remember { mutableStateOf<ConsoleSystem?>(null) }

    val selectedRom = showcaseGames.find { it.id == selectedRomId } ?: showcaseGames.firstOrNull()
    val spotlightConsole = selectedRom?.console ?: selectedQuickConsole

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Fundo cinematográfico dinâmico em tela cheia (16:9 full bleed, sem vídeo)
        Image(
            painter = painterResource(id = R.drawable.img_retrobox_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Crossfade(
            targetState = selectedRom?.id ?: selectedQuickConsole?.id ?: "default",
            animationSpec = tween(durationMillis = 220),
            label = "ps5HomeBackdrop"
        ) { _ ->
            Box(modifier = Modifier.fillMaxSize()) {
                if (!selectedRom?.coverUri.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(selectedRom!!.coverUri)
                            .size(Size(480, 270))
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.34f,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                val accent = spotlightConsole?.let { Color(it.accentHex) } ?: ElectricBlue
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    VoidBlack.copy(alpha = 0.92f),
                                    MidnightNavy.copy(alpha = 0.68f),
                                    accent.copy(alpha = 0.14f)
                                )
                            )
                        )
                )
            }
        }

        // Gradiente vertical inferior para máxima legibilidade na TV/projetor
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            VoidBlack.copy(alpha = 0.35f),
                            Color.Transparent,
                            MidnightNavy.copy(alpha = 0.72f),
                            VoidBlack.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        // 2. Estrutura horizontal 16:9 ocupando toda a tela
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 78.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Região superior/central: Fileira horizontal de jogos estilo PS5
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (usbState is UsbStorageState.Disconnected || usbState is UsbStorageState.Error) {
                    UsbWarningBanner(
                        usbState = usbState,
                        onActionClick = { onNavigate(RetroboxRoutes.USB_MANAGER) }
                    )
                }

                if (showcaseGames.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_games_strip"),
                        contentPadding = PaddingValues(horizontal = 36.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        items(showcaseGames, key = { it.id }) { rom ->
                            val isSelected = selectedRom?.id == rom.id
                            Ps5HorizontalCoverTile(
                                rom = rom,
                                isSelected = isSelected,
                                onFocused = {
                                    selectedQuickConsole = null
                                    selectedRomId = rom.id
                                },
                                onClick = {
                                    if (isSelected) {
                                        onOpenGameDetails(rom)
                                    } else {
                                        selectedRomId = rom.id
                                    }
                                }
                            )
                        }
                        item {
                            StripActionTile(
                                title = "Biblioteca",
                                subtitle = "${allRoms.size} ROMs",
                                icon = Icons.Default.VideoLibrary,
                                testTag = "home_library_cta",
                                onClick = { onNavigate(RetroboxRoutes.LIBRARY) }
                            )
                        }
                    }
                } else {
                    // Quando não há pendrive configurado: fileira horizontal de consoles + tile USB
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_games_strip"),
                        contentPadding = PaddingValues(horizontal = 36.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        item {
                            StripActionTile(
                                title = "Conectar USB",
                                subtitle = "Pasta ROMS FAT32",
                                icon = Icons.Default.FolderOpen,
                                highlighted = selectedQuickConsole == null,
                                testTag = "home_strip_usb",
                                onFocused = { selectedQuickConsole = null },
                                onClick = { onNavigate(RetroboxRoutes.USB_MANAGER) }
                            )
                        }
                        items(ConsoleSystem.entries, key = { "empty_strip_${it.id}" }) { console ->
                            StripConsoleTile(
                                console = console,
                                romCount = consoleCounts[console.id] ?: 0,
                                isSelected = selectedQuickConsole == console,
                                onFocused = { selectedQuickConsole = console },
                                onClick = { onSelectConsole(console) }
                            )
                        }
                    }
                }
            }

            // Região inferior: Nome + Console + Ações (Esquerda) e Recentes + Controles (Direita)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 36.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // Esquerda: Título em destaque + console + botões
                Column(
                    modifier = Modifier.weight(1.25f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (selectedRom != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            selectedRom.console?.let { console ->
                                ConsoleMinimalSymbol(
                                    console = console,
                                    tint = IceBlueSoft,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Text(
                                text = (selectedRom.console?.displayName ?: selectedRom.consoleId).uppercase(),
                                style = MaterialTheme.typography.labelLarge,
                                color = IceBlueSoft
                            )
                            Text(
                                text = "•  .${selectedRom.extension.uppercase()}  •  ${selectedRom.formattedSize}",
                                style = MaterialTheme.typography.labelMedium,
                                color = RetroTextSecondary
                            )
                        }

                        Text(
                            text = selectedRom.title,
                            style = MaterialTheme.typography.displayLarge,
                            color = RetroTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Ps5PrimaryButton(
                                label = "Jogar",
                                icon = Icons.Default.PlayArrow,
                                testTag = "home_primary_cta",
                                onClick = { onLaunchGame(selectedRom) }
                            )

                            Ps5GlassButton(
                                label = "Detalhes",
                                icon = Icons.Default.Info,
                                testTag = "home_details_cta",
                                onClick = { onOpenGameDetails(selectedRom) }
                            )

                            Ps5CircleIconButton(
                                icon = if (selectedRom.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (selectedRom.isFavorite) "Remover favorito" else "Favoritar",
                                active = selectedRom.isFavorite,
                                testTag = "home_favorite_cta",
                                onClick = { onToggleFavorite(selectedRom) }
                            )
                        }
                    } else if (selectedQuickConsole != null) {
                        val c = selectedQuickConsole!!
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ConsoleMinimalSymbol(console = c, tint = Color(c.accentHex), modifier = Modifier.size(24.dp))
                            Text(
                                text = "${c.manufacturer.uppercase()} • ${c.releaseYear}",
                                style = MaterialTheme.typography.labelLarge,
                                color = IceBlueSoft
                            )
                        }
                        Text(
                            text = c.displayName,
                            style = MaterialTheme.typography.displayLarge,
                            color = RetroTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Ps5PrimaryButton(
                                label = "Explorar ${c.shortName}",
                                icon = Icons.Default.SportsEsports,
                                testTag = "home_primary_cta",
                                onClick = { onSelectConsole(c) }
                            )
                            Ps5GlassButton(
                                label = "Configurar USB",
                                icon = Icons.Default.FolderOpen,
                                testTag = "home_library_cta",
                                onClick = { onNavigate(RetroboxRoutes.USB_MANAGER) }
                            )
                        }
                    } else {
                        Text(
                            text = "CENTRAL RETROBOX • ANDROID TV / PROJETOR",
                            style = MaterialTheme.typography.labelLarge,
                            color = IceBlue
                        )
                        Text(
                            text = "Conecte o pendrive USB FAT32",
                            style = MaterialTheme.typography.displayLarge,
                            color = RetroTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Selecione a pasta ROMS para exibir capas em tela cheia • 12 sistemas com motores Libretro integrados",
                            style = MaterialTheme.typography.bodyLarge,
                            color = RetroTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Ps5PrimaryButton(
                                label = "Selecionar Pasta ROMS",
                                icon = Icons.Default.FolderOpen,
                                testTag = "home_primary_cta",
                                onClick = { onNavigate(RetroboxRoutes.USB_MANAGER) }
                            )
                            Ps5GlassButton(
                                label = "Consoles (12)",
                                icon = Icons.Default.SportsEsports,
                                testTag = "home_library_cta",
                                onClick = { onNavigate(RetroboxRoutes.CONSOLES) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(24.dp))

                // Direita: Acesso rápido aos jogos recentes + legenda de botões DualShock 4
                Column(
                    modifier = Modifier.weight(0.95f),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (history.isNotEmpty()) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "JOGOS RECENTES",
                                style = MaterialTheme.typography.labelSmall,
                                color = IceBlue
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(history.take(4), key = { "mini_recent_${it.id}" }) { recent ->
                                    RecentMiniBadge(
                                        rom = recent,
                                        onClick = { onLaunchGame(recent) }
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = GlassNavy.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, RetroBorderSubtle)
                        ) {
                            Text(
                                text = "${allRoms.size} jogos • $favoritesCount favoritos • ${
                                    if (controllerStatus.isConnected) controllerStatus.deviceName else "DualShock 4 pronto"
                                }",
                                style = MaterialTheme.typography.labelMedium,
                                color = RetroTextSecondary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }

                    ControllerButtonHintsBar(
                        hints = listOf(
                            "D-Pad" to "Navegar",
                            "✕" to "Confirmar",
                            "○" to "Voltar",
                            "L1 / R1" to "Abas",
                            "OPTIONS" to "Opções"
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun Ps5HorizontalCoverTile(
    rom: GameRom,
    isSelected: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val active = focused || isSelected
    val tileSize by animateDpAsState(
        targetValue = if (active) 166.dp else 124.dp,
        animationSpec = tween(durationMillis = 150),
        label = "tileSize"
    )

    Column(
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            modifier = Modifier
                .testTag("showcase_game_${rom.id}")
                .size(tileSize)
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
            RomCoverArtwork(
                rom = rom,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (active) {
            Text(
                text = rom.title,
                style = MaterialTheme.typography.labelLarge,
                color = RetroTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(tileSize)
            )
        }
    }
}

@Composable
private fun StripActionTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    highlighted: Boolean = false,
    onFocused: () -> Unit = {},
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val active = focused || highlighted
    val size by animateDpAsState(
        targetValue = if (active) 162.dp else 124.dp,
        animationSpec = tween(durationMillis = 150),
        label = "actionTileSize"
    )

    Surface(
        modifier = Modifier
            .testTag(testTag)
            .size(size)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused()
            }
            .focusable()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = if (active) GlassNavyElevated else GlassNavy,
        border = BorderStroke(
            width = if (active) 2.5.dp else 1.dp,
            color = if (focused) IceBlueSoft else if (active) ElectricBlue else RetroBorderSubtle
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (active) IceBlueSoft else IceBlue,
                modifier = Modifier.size(30.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = RetroTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = RetroTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StripConsoleTile(
    console: ConsoleSystem,
    romCount: Int,
    isSelected: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val active = focused || isSelected
    val accent = Color(console.accentHex)
    val size by animateDpAsState(
        targetValue = if (active) 162.dp else 124.dp,
        animationSpec = tween(durationMillis = 150),
        label = "consoleTileSize"
    )

    Surface(
        modifier = Modifier
            .testTag("home_console_${console.id}")
            .size(size)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused()
            }
            .focusable()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = if (active) GlassNavyElevated else GlassNavy,
        border = BorderStroke(
            width = if (focused) 3.dp else if (isSelected) 2.dp else 1.dp,
            color = if (focused) IceBlueSoft else if (isSelected) ElectricBlue else RetroBorderSubtle
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.16f), Color.Transparent)))
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            ConsoleMinimalSymbol(
                console = console,
                tint = if (active) accent else accent.copy(alpha = 0.8f),
                modifier = Modifier.size(34.dp)
            )
            Column {
                Text(
                    text = console.shortName,
                    style = MaterialTheme.typography.titleSmall,
                    color = RetroTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$romCount jogos",
                    style = MaterialTheme.typography.labelSmall,
                    color = IceBlue
                )
            }
        }
    }
}

@Composable
private fun RecentMiniBadge(
    rom: GameRom,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier
            .height(48.dp)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (focused) GlassNavyElevated else GlassNavy.copy(alpha = 0.82f),
        border = BorderStroke(
            width = if (focused) 2.dp else 1.dp,
            color = if (focused) IceBlueSoft else GlassHairline
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(6.dp))
            ) {
                RomCoverArtwork(rom = rom, modifier = Modifier.fillMaxSize())
            }
            Text(
                text = rom.title,
                style = MaterialTheme.typography.labelMedium,
                color = RetroTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(96.dp)
            )
        }
    }
}

@Composable
private fun Ps5PrimaryButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Button(
        onClick = onClick,
        modifier = Modifier
            .testTag(testTag)
            .height(48.dp)
            .onFocusChanged { focused = it.isFocused },
        shape = RoundedCornerShape(24.dp),
        border = if (focused) BorderStroke(2.5.dp, IceBlueSoft) else null,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (focused) IceBlueSoft else RetroTextPrimary,
            contentColor = VoidBlack
        )
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Ps5GlassButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .testTag(testTag)
            .height(48.dp)
            .onFocusChanged { focused = it.isFocused },
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            width = if (focused) 2.5.dp else 1.dp,
            color = if (focused) IceBlueSoft else GlassHairline
        ),
        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
            containerColor = if (focused) GlassNavyElevated else GlassNavy.copy(alpha = 0.78f),
            contentColor = RetroTextPrimary
        )
    ) {
        Icon(icon, contentDescription = null, tint = IceBlueSoft, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun Ps5CircleIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier
            .testTag(testTag)
            .size(48.dp)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = if (focused) GlassNavyElevated else GlassNavy.copy(alpha = 0.78f),
        border = BorderStroke(
            width = if (focused) 2.5.dp else 1.dp,
            color = if (focused) IceBlueSoft else if (active) ElectricBlue else GlassHairline
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active || focused) IceBlueSoft else RetroTextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
