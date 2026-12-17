package com.example.ui.screens

import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.domain.model.ConsoleSystem
import com.example.domain.model.GameRom
import com.example.emulation.NativeLibretroBridge
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.RetroBorderSubtle
import com.example.ui.theme.RetroObsidian
import com.example.ui.theme.RetroSurface
import com.example.ui.theme.RetroTextPrimary
import com.example.ui.theme.RetroTextSecondary
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusRed

data class ActiveEmulationUiState(
    val rom: GameRom,
    val console: ConsoleSystem,
    val isPaused: Boolean = false,
    val statusNotice: String? = null
)

@Composable
fun EmulationScreen(
    session: ActiveEmulationUiState?,
    libretroBridge: NativeLibretroBridge,
    onTogglePause: () -> Unit,
    onSaveState: (slot: Int) -> Unit,
    onLoadState: (slot: Int) -> Unit,
    onResetGame: () -> Unit,
    onExitGame: () -> Unit
) {
    if (session == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(RetroObsidian),
            contentAlignment = Alignment.Center
        ) {
            OutlinedButton(onClick = onExitGame, modifier = Modifier.height(48.dp)) {
                Text("Voltar à Biblioteca")
            }
        }
        return
    }

    BackHandler {
        onTogglePause()
    }

    DisposableEffect(Unit) {
        onDispose {
            libretroBridge.nativeSetSurface(null, 0, 0)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .testTag("emulation_surface_view"),
            factory = { ctx ->
                SurfaceView(ctx).apply {
                    holder.addCallback(object : SurfaceHolder.Callback {
                        override fun surfaceCreated(holder: SurfaceHolder) {
                            val r = holder.surfaceFrame
                            libretroBridge.nativeSetSurface(holder.surface, r.width(), r.height())
                        }

                        override fun surfaceChanged(
                            holder: SurfaceHolder,
                            format: Int,
                            width: Int,
                            height: Int
                        ) {
                            libretroBridge.nativeSetSurface(holder.surface, width, height)
                        }

                        override fun surfaceDestroyed(holder: SurfaceHolder) {
                            libretroBridge.nativeSetSurface(null, 0, 0)
                        }
                    })
                }
            }
        )

        // Botão discreto de Pausa/Menu no canto superior direito (48dp+)
        IconButton(
            onClick = onTogglePause,
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = RetroObsidian.copy(alpha = 0.65f),
                contentColor = NeonBlue
            ),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(10.dp)
                .testTag("emulation_pause_button")
        ) {
            Icon(
                imageVector = if (session.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                contentDescription = "Pausar ou abrir menu do jogo"
            )
        }

        if (session.isPaused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(RetroObsidian.copy(alpha = 0.84f))
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = RetroSurface,
                    border = BorderStroke(1.5.dp, NeonPurple.copy(alpha = 0.7f)),
                    modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "JOGO PAUSADO",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonBlue
                        )
                        Text(
                            text = session.rom.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = RetroTextPrimary
                        )
                        Text(
                            text = "${session.console.displayName} • ${session.console.coreSpec.coreName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = RetroTextSecondary
                        )

                        if (session.console.coreSpec.isExperimentalOnLowRam) {
                            Text(
                                text = "Modo experimental em 1 GB RAM (${session.console.coreSpec.recommendedRamMb} MB recomendados).",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusAmber
                            )
                        }

                        if (!session.statusNotice.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = RetroObsidian,
                                border = BorderStroke(1.dp, NeonBlue.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = session.statusNotice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NeonBlue,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Button(
                            onClick = onTogglePause,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pause_resume_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Continuar Jogo")
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onSaveState(1) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pause_save_slot1_button"),
                                border = BorderStroke(1.dp, NeonBlue.copy(alpha = 0.6f))
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Salvar Slot 1", color = NeonBlue)
                            }
                            OutlinedButton(
                                onClick = { onLoadState(1) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pause_load_slot1_button"),
                                border = BorderStroke(1.dp, RetroBorderSubtle)
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Carregar Slot 1")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onResetGame,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pause_reset_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Reiniciar")
                            }
                            OutlinedButton(
                                onClick = onExitGame,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pause_exit_button"),
                                border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.6f))
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ExitToApp,
                                    contentDescription = null,
                                    tint = StatusRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sair e Liberar RAM", color = StatusRed)
                            }
                        }
                    }
                }
            }
        }
    }
}
