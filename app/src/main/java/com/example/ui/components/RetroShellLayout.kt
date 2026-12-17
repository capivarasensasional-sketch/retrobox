package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.UsbOff
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Gamepad
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppSettings
import com.example.domain.model.ControllerDeviceStatus
import com.example.domain.model.UsbStorageState
import com.example.ui.navigation.RetroboxRoutes
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassNavy
import com.example.ui.theme.GlassNavyElevated
import com.example.ui.theme.IceBlue
import com.example.ui.theme.IceBlueSoft
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.RetroBorderSubtle
import com.example.ui.theme.RetroTextMuted
import com.example.ui.theme.RetroTextPrimary
import com.example.ui.theme.RetroTextSecondary
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RetroNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

val PrimaryRetroNavItems = listOf(
    RetroNavItem(RetroboxRoutes.HOME, "Início", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    RetroNavItem(RetroboxRoutes.LIBRARY, "Biblioteca", Icons.Filled.VideoLibrary, Icons.Outlined.VideoLibrary, "nav_library"),
    RetroNavItem(RetroboxRoutes.CONSOLES, "Consoles", Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports, "nav_consoles"),
    RetroNavItem(RetroboxRoutes.FAVORITES, "Favoritos", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder, "nav_favorites"),
    RetroNavItem(RetroboxRoutes.HISTORY, "Recentes", Icons.Filled.History, Icons.Outlined.History, "nav_history"),
    RetroNavItem(RetroboxRoutes.GENERAL_SETTINGS, "Configurações", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
)

/**
 * Shell widescreen 16:9 exclusivo de TV/Projetor no estilo PlayStation 5:
 * fundo em tela cheia sem barras do sistema e barra superior flutuante.
 */
@Composable
fun RetroShellLayout(
    showChrome: Boolean = true,
    currentRoute: String,
    screenTitle: String,
    usbState: UsbStorageState,
    controllerStatus: ControllerDeviceStatus,
    appSettings: AppSettings,
    onNavigate: (String) -> Unit,
    content: @Composable () -> Unit
) {
    if (!showChrome) {
        Box(modifier = Modifier.fillMaxSize()) {
            content()
        }
        return
    }

    val overscan = appSettings.overscanMarginDp.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        // Conteúdo principal ocupa 100% da tela 16:9 (sem barra inferior nem drawer lateral de celular)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = (overscan / 2).coerceAtLeast(0.dp))
        ) {
            content()
        }

        // Barra superior flutuante discreta sobre o topo widescreen
        ConsoleTopHeaderBar(
            currentRoute = currentRoute,
            usbState = usbState,
            controllerStatus = controllerStatus,
            onNavigate = onNavigate,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            VoidBlack.copy(alpha = 0.88f),
                            VoidBlack.copy(alpha = 0.45f),
                            Color.Transparent
                        )
                    )
                )
                .padding(
                    start = (overscan / 2 + 28.dp),
                    end = (overscan / 2 + 28.dp),
                    top = 14.dp,
                    bottom = 14.dp
                )
        )
    }
}

@Composable
private fun ConsoleTopHeaderBar(
    currentRoute: String,
    usbState: UsbStorageState,
    controllerStatus: ControllerDeviceStatus,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var clockText by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            clockText = fmt.format(Date())
            delay(30_000L)
        }
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Esquerda: Marca RETROBOX + categorias horizontais minimalistas
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(end = 18.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(ElectricBlue, IceBlueSoft)))
                )
                Text(
                    text = "RETROBOX",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = RetroTextPrimary
                )
            }

            // Categorias principais estilo PS5 (Início, Biblioteca, Consoles, Favoritos, Recentes)
            PrimaryRetroNavItems.take(5).forEach { item ->
                val selected = currentRoute.startsWith(item.route.substringBefore("?"))
                ConsoleTopTextTab(
                    label = item.label,
                    selected = selected,
                    testTag = item.testTag,
                    onClick = { onNavigate(item.route) }
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Direita: Ícones minimalistas de sistema (USB, DualShock 4, Motores, Configurações, Hora)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val (usbAccent, usbIcon) = when (usbState) {
                is UsbStorageState.Connected -> StatusGreen to Icons.Default.Usb
                is UsbStorageState.Scanning -> NeonBlue to Icons.Default.Usb
                is UsbStorageState.Disconnected, is UsbStorageState.Error -> StatusRed to Icons.Default.UsbOff
                UsbStorageState.NotConfigured -> StatusAmber to Icons.Default.Usb
            }

            ConsoleTopIconChip(
                icon = usbIcon,
                label = when (usbState) {
                    is UsbStorageState.Connected -> "${usbState.totalRoms}"
                    is UsbStorageState.Scanning -> "..."
                    is UsbStorageState.Disconnected -> "Off"
                    is UsbStorageState.Error -> "!"
                    UsbStorageState.NotConfigured -> "USB"
                },
                selected = currentRoute == RetroboxRoutes.USB_MANAGER,
                accentColor = usbAccent,
                contentDescription = "Gerenciador USB",
                testTag = "nav_usb",
                onClick = { onNavigate(RetroboxRoutes.USB_MANAGER) }
            )

            ConsoleTopIconButton(
                icon = if (currentRoute == RetroboxRoutes.CONTROLLER_CONFIG) Icons.Filled.Gamepad else Icons.Outlined.Gamepad,
                selected = currentRoute == RetroboxRoutes.CONTROLLER_CONFIG,
                accentColor = if (controllerStatus.isConnected) IceBlueSoft else RetroTextMuted,
                contentDescription = "Controle DualShock 4",
                testTag = "nav_controller",
                onClick = { onNavigate(RetroboxRoutes.CONTROLLER_CONFIG) }
            )

            ConsoleTopIconButton(
                icon = if (currentRoute == RetroboxRoutes.ENGINES_CONFIG) Icons.Filled.Memory else Icons.Outlined.Memory,
                selected = currentRoute == RetroboxRoutes.ENGINES_CONFIG,
                accentColor = IceBlue,
                contentDescription = "Motores Libretro",
                testTag = "nav_engines",
                onClick = { onNavigate(RetroboxRoutes.ENGINES_CONFIG) }
            )

            ConsoleTopIconButton(
                icon = if (currentRoute == RetroboxRoutes.GENERAL_SETTINGS) Icons.Filled.Settings else Icons.Outlined.Settings,
                selected = currentRoute == RetroboxRoutes.GENERAL_SETTINGS,
                accentColor = IceBlueSoft,
                contentDescription = "Configurações",
                testTag = "nav_settings",
                onClick = { onNavigate(RetroboxRoutes.GENERAL_SETTINGS) }
            )

            if (clockText.isNotEmpty()) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = clockText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = RetroTextPrimary.copy(alpha = 0.9f)
                )
            }
        }
    }
}

@Composable
private fun ConsoleTopTextTab(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .testTag(testTag)
            .height(48.dp)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = when {
            focused -> GlassNavyElevated
            selected -> RetroTextPrimary.copy(alpha = 0.12f)
            else -> Color.Transparent
        },
        border = when {
            focused -> BorderStroke(2.dp, IceBlueSoft)
            else -> null
        }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (selected || focused) FontWeight.Bold else FontWeight.Medium,
                color = when {
                    selected || focused -> RetroTextPrimary
                    else -> RetroTextSecondary.copy(alpha = 0.85f)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (selected) {
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .width(22.dp)
                        .height(2.5.dp)
                        .clip(CircleShape)
                        .background(IceBlueSoft)
                )
            }
        }
    }
}

@Composable
private fun ConsoleTopIconButton(
    icon: ImageVector,
    selected: Boolean,
    accentColor: Color,
    contentDescription: String,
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
        color = when {
            focused -> GlassNavyElevated
            selected -> ElectricBlue.copy(alpha = 0.25f)
            else -> GlassNavy.copy(alpha = 0.72f)
        },
        border = BorderStroke(
            width = if (focused) 2.dp else 1.dp,
            color = when {
                focused -> IceBlueSoft
                selected -> IceBlue
                else -> RetroBorderSubtle
            }
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (selected || focused) accentColor else RetroTextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ConsoleTopIconChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accentColor: Color,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier
            .testTag(testTag)
            .height(48.dp)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = when {
            focused -> GlassNavyElevated
            selected -> ElectricBlue.copy(alpha = 0.25f)
            else -> GlassNavy.copy(alpha = 0.72f)
        },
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
