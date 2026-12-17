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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AppSettings
import com.example.domain.model.CoreAvailability
import com.example.domain.model.EngineConfig
import com.example.domain.model.EngineCoreStatus
import com.example.ui.SystemMemoryStats
import com.example.ui.components.ConsoleMinimalSymbol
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

@Composable
fun EnginesConfigScreen(
    coreStatuses: List<EngineCoreStatus>,
    onUpdateEngineConfig: (EngineConfig) -> Unit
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
                .padding(top = 80.dp, bottom = 14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = GlassNavy,
                border = BorderStroke(1.dp, IceBlue.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Memory,
                        contentDescription = null,
                        tint = IceBlueSoft,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Motores Libretro NDK Integrados (OpenGL ES 2.0 + OpenSL ES) • Sega Saturn e Jaguar estão em modo experimental no limite de 1 GB de RAM.",
                        style = MaterialTheme.typography.bodySmall,
                        color = RetroTextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 420.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("engines_list"),
                contentPadding = PaddingValues(horizontal = 32.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(coreStatuses, key = { it.console.id }) { status ->
                    val console = status.console
                    val cfg = status.config
                    val statusColor = when (status.availability) {
                        CoreAvailability.READY -> StatusGreen
                        CoreAvailability.EXPERIMENTAL_LOW_RAM -> StatusAmber
                        CoreAvailability.AWAITING_NATIVE_INTEGRATION -> StatusRed
                    }
                    val accent = Color(console.accentHex)

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = GlassNavy,
                        border = BorderStroke(1.dp, RetroBorderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("engine_card_${console.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ConsoleMinimalSymbol(
                                        console = console,
                                        tint = accent,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "${console.displayName} (${console.shortName})",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = RetroTextPrimary
                                        )
                                        Text(
                                            text = "${console.coreSpec.coreName} • ${console.coreSpec.sharedLibraryName} (${status.detectedAbi})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = IceBlue
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = statusColor.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = status.availability.labelPt,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            Text(
                                text = console.coreSpec.biosHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = RetroTextSecondary
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Frameskip: ${cfg.frameSkip}  •  RAM: ${cfg.maxMemoryMb} MB",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = IceBlueSoft
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            onUpdateEngineConfig(cfg.copy(frameSkip = (cfg.frameSkip + 1) % 4))
                                        },
                                        modifier = Modifier
                                            .testTag("engine_frameskip_${console.id}")
                                            .height(48.dp),
                                        shape = RoundedCornerShape(24.dp),
                                        border = BorderStroke(1.dp, GlassHairline)
                                    ) {
                                        Text("Frameskip: ${cfg.frameSkip}", color = RetroTextPrimary)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Bilinear",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RetroTextSecondary,
                                            modifier = Modifier.padding(end = 6.dp)
                                        )
                                        Switch(
                                            checked = cfg.bilinearFilter,
                                            onCheckedChange = { checked ->
                                                onUpdateEngineConfig(cfg.copy(bilinearFilter = checked))
                                            },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = IceBlueSoft,
                                                checkedTrackColor = ElectricBlue.copy(alpha = 0.65f)
                                            ),
                                            modifier = Modifier.testTag("engine_bilinear_${console.id}")
                                        )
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
                    .padding(horizontal = 32.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.End
            ) {
                ControllerButtonHintsBar(
                    hints = listOf(
                        "D-Pad" to "Navegar",
                        "✕" to "Alternar",
                        "○" to "Voltar"
                    )
                )
            }
        }
    }
}

@Composable
fun GeneralSettingsScreen(
    settings: AppSettings,
    memoryStats: SystemMemoryStats,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onClearImageCache: () -> Unit
) {
    val context = LocalContext.current
    var selectedLicenseTitle by remember { mutableStateOf<String?>(null) }
    var selectedLicenseText by remember { mutableStateOf<String?>(null) }

    val licenseEntries = remember {
        listOf(
            "FCEUmm (NES)" to "LICENSE_FCEUmm.txt",
            "Genesis Plus GX (SMS / MD)" to "LICENSE_GenesisPlusGX.txt",
            "Gambatte (GB / GBC)" to "LICENSE_Gambatte.txt",
            "GW-Libretro (Game & Watch)" to "LICENSE_GW.txt",
            "Snes9x 2010 (SNES)" to "LICENSE_Snes9x2010.txt",
            "mGBA (GBA)" to "LICENSE_mGBA.txt",
            "Beetle PCE Fast (PC Engine)" to "LICENSE_BeetlePCEFast.txt",
            "PCSX ReARMed (PS1)" to "LICENSE_PCSXReARMed.txt",
            "Yabause (Saturn)" to "LICENSE_Yabause.txt",
            "Virtual Jaguar (Jaguar)" to "LICENSE_VirtualJaguar.txt"
        )
    }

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
                .padding(top = 80.dp, bottom = 14.dp)
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("settings_list"),
                contentPadding = PaddingValues(horizontal = 32.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Linha superior em 2 colunas: Hardware/RAM à esquerda + Ajustes do Projetor à direita
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = GlassNavy,
                            border = BorderStroke(1.dp, IceBlue.copy(alpha = 0.35f)),
                            modifier = Modifier.weight(0.9f)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Speed,
                                        contentDescription = null,
                                        tint = IceBlueSoft,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = "Perfil de Baixo Consumo (AL-S338)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = RetroTextPrimary
                                    )
                                }

                                val ramRatio = (memoryStats.usedRamMb.toFloat() / memoryStats.totalRamMb.toFloat())
                                    .coerceIn(0f, 1f)
                                Text(
                                    text = "Memória RAM: ${memoryStats.usedRamMb} MB em uso de ${memoryStats.totalRamMb} MB",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RetroTextSecondary
                                )
                                LinearProgressIndicator(
                                    progress = { ramRatio },
                                    color = ElectricBlue,
                                    trackColor = VoidBlack,
                                    modifier = Modifier.fillMaxWidth().height(8.dp)
                                )
                                Text(
                                    text = "Armazenamento livre: ${memoryStats.availableInternalMb} MB de ${memoryStats.totalInternalMb} MB (ROMs permanecem no pendrive)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IceBlue
                                )
                                Text(
                                    text = "ABI principal: ${memoryStats.primaryAbi} • Suportadas: ${memoryStats.supportedAbis.joinToString(", ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RetroTextSecondary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "RETROBOX v1.0 • Edição TV / Projetor",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = IceBlueSoft
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = GlassNavy,
                            border = BorderStroke(1.dp, RetroBorderSubtle),
                            modifier = Modifier.weight(1.1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "AJUSTES DE DESEMPENHO E PROJETOR",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = IceBlueSoft
                                )

                                SettingSwitchRow(
                                    title = "Atualizar biblioteca USB na inicialização",
                                    subtitle = "Verifica a pasta ROMS do pendrive ao abrir.",
                                    checked = settings.autoScanUsbOnBoot,
                                    testTag = "setting_autoscan",
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(autoScanUsbOnBoot = v) } }
                                )

                                SettingSwitchRow(
                                    title = "Animações leves (economia de RAM/GPU)",
                                    subtitle = "Sem vídeos de fundo ou desfoques pesados.",
                                    checked = settings.lowMotionMode,
                                    testTag = "setting_lowmotion",
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(lowMotionMode = v) } }
                                )

                                SettingSwitchRow(
                                    title = "Exibir identificadores técnicos (.so / extensão)",
                                    subtitle = "Mostra diagnósticos de núcleo Libretro.",
                                    checked = settings.showTechnicalBadges,
                                    testTag = "setting_techbadges",
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(showTechnicalBadges = v) } }
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Margem de segurança (Overscan TV/Projetor): ${settings.overscanMarginDp} dp",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = RetroTextPrimary
                                    )
                                    Slider(
                                        value = settings.overscanMarginDp.toFloat(),
                                        onValueChange = { v ->
                                            onUpdateSettings { it.copy(overscanMarginDp = v.toInt()) }
                                        },
                                        valueRange = 0f..32f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = IceBlueSoft,
                                            activeTrackColor = ElectricBlue
                                        ),
                                        modifier = Modifier.testTag("setting_overscan_slider")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 14.dp)) {
                                        Text(
                                            text = "Limite de cache de capas em RAM: ${settings.coverCacheLimitMb} MB",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = RetroTextPrimary
                                        )
                                        Slider(
                                            value = settings.coverCacheLimitMb.toFloat(),
                                            onValueChange = { v ->
                                                onUpdateSettings { it.copy(coverCacheLimitMb = v.toInt()) }
                                            },
                                            valueRange = 8f..32f,
                                            colors = SliderDefaults.colors(
                                                thumbColor = IceBlueSoft,
                                                activeTrackColor = ElectricBlue
                                            ),
                                            modifier = Modifier.testTag("setting_cache_slider")
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = onClearImageCache,
                                        modifier = Modifier
                                            .testTag("setting_clear_cache_button")
                                            .height(48.dp),
                                        shape = RoundedCornerShape(24.dp),
                                        border = BorderStroke(1.dp, GlassHairline)
                                    ) {
                                        Icon(Icons.Default.CleaningServices, contentDescription = null, tint = IceBlueSoft, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Limpar Cache", color = RetroTextPrimary)
                                    }
                                }
                            }
                        }
                    }
                }

                // Licenças Open-Source em grade horizontal de 2 colunas
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = GlassNavy,
                        border = BorderStroke(1.dp, RetroBorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = IceBlueSoft,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Licenças Open-Source dos Núcleos Libretro Embarcados",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = RetroTextPrimary
                                )
                            }

                            licenseEntries.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    pair.forEach { (label, fileName) ->
                                        OutlinedButton(
                                            onClick = {
                                                val text = runCatching {
                                                    context.assets.open("licenses/$fileName").bufferedReader().use { it.readText() }
                                                }.getOrElse { "Licença não encontrada: $fileName" }
                                                selectedLicenseTitle = label
                                                selectedLicenseText = text
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("license_btn_$fileName"),
                                            shape = RoundedCornerShape(24.dp),
                                            border = BorderStroke(1.dp, GlassHairline)
                                        ) {
                                            Text(label, color = RetroTextPrimary)
                                        }
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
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
                    .padding(horizontal = 32.dp, vertical = 4.dp),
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

    val dlgTitle = selectedLicenseTitle
    val dlgText = selectedLicenseText
    if (dlgTitle != null && dlgText != null) {
        AlertDialog(
            onDismissRequest = {
                selectedLicenseTitle = null
                selectedLicenseText = null
            },
            containerColor = MidnightNavy,
            title = {
                Text(text = dlgTitle, style = MaterialTheme.typography.titleMedium, color = RetroTextPrimary)
            },
            text = {
                Text(
                    text = dlgText,
                    style = MaterialTheme.typography.bodySmall,
                    color = RetroTextSecondary,
                    modifier = Modifier
                        .height(280.dp)
                        .verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedLicenseTitle = null
                        selectedLicenseText = null
                    },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Fechar", color = IceBlueSoft)
                }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = RetroTextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = RetroTextSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = IceBlueSoft,
                checkedTrackColor = ElectricBlue.copy(alpha = 0.65f)
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
