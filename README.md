# RETROBOX — Central Retrô Independente para Android (Libretro + NDK)

Aplicativo Android nativo (Kotlin + Jetpack Compose + C++ / JNI / Android NDK) desenvolvido para operar de forma autônoma — sem depender do RetroArch ou aplicativos externos — em dispositivos horizontais com recursos limitados, como o projetor **AL-S338 (Android 13, 1 GB de RAM, 8 GB internos, pendrive FAT32 e controle DualShock 4 Bluetooth)**.

---

## 1. Arquitetura Nativa Implementada

- **Ponte JNI (`libretrobox_libretro.so`)**: implementada em `app/src/main/cpp/retrobox_libretro_jni.cpp` e `libretro_bridge.h`, compilada via `CMakeLists.txt` (NDK `28.2.13676358`, CMake `3.22.1`) com alinhamento de página de 16 KB (`-Wl,-z,max-page-size=16384`).
- **Carregamento dinâmico (`dlopen` / `dlsym`)**: carrega apenas um núcleo Libretro por vez conforme o console selecionado, implementando `retro_api_version`, `retro_init`, `retro_deinit`, `retro_set_environment`, `retro_set_video_refresh`, `retro_set_audio_sample`, `retro_set_audio_sample_batch`, `retro_set_input_poll`, `retro_set_input_state`, `retro_load_game`, `retro_run`, `retro_unload_game`, `retro_get_system_info`, `retro_get_system_av_info`, `retro_serialize`/`unserialize` e `retro_get_memory_data`/`size`.
- **Vídeo OpenGL ES 2.0 + EGL**: renderização por `ANativeWindow` ligado ao `SurfaceView` em `EmulationScreen.kt`, com suporte a `RGB565`, `XRGB8888` e `0RGB1555`, filtro nearest/bilinear configurável e preservação de proporção (aspect ratio).
- **Áudio OpenSL ES**: ring buffer nativo sem bloqueio alimentado pelos callbacks `retro_audio_sample` e `retro_audio_sample_batch`, respeitando a taxa nativa reportada em `retro_get_system_av_info`.
- **Loop de emulação dedicado**: execução em `std::thread` separada com pausa/retomada, reset, frameskip configurável e encerramento seguro liberando `dlclose` e memória antes de trocar de jogo.

---

## 2. Núcleos Libretro Compilados (`jniLibs/{armeabi-v7a,arm64-v8a,x86_64}`)

| Sistema | Núcleo Libretro | Biblioteca `.so` | Status no Hardware 1 GB RAM |
| :--- | :--- | :--- | :--- |
| Nintendo NES | FCEUmm | `libretro_fceumm.so` | **Integrado** |
| Sega Master System | Genesis Plus GX | `libretro_genesis_plus_gx.so` | **Integrado** |
| Game Boy | Gambatte | `libretro_gambatte.so` | **Integrado** |
| Game & Watch | GW-Libretro | `libretro_gw.so` | **Integrado** |
| Super Nintendo (SNES) | Snes9x 2010 | `libretro_snes9x.so` | **Integrado** |
| Sega Mega Drive / Genesis | Genesis Plus GX | `libretro_genesis_plus_gx.so` | **Integrado** |
| Game Boy Color | Gambatte | `libretro_gambatte.so` | **Integrado** |
| Game Boy Advance | mGBA | `libretro_mgba.so` | **Integrado** |
| PC Engine / TurboGrafx-16 | Beetle PCE Fast | `libretro_mednafen_pce_fast.so` | **Integrado** |
| PlayStation 1 | PCSX ReARMed | `libretro_pcsx_rearmed.so` | **Integrado** (BIOS `scph5501.bin`/`scph1001.bin` recomendada) |
| Sega Saturn | Yabause | `libretro_yabause.so` | **Experimental (1 GB RAM)** — exige mais RAM/CPU; usar `.chd` + BIOS |
| Atari Jaguar | Virtual Jaguar | `libretro_virtualjaguar.so` | **Experimental (1 GB RAM)** — interpretação pesada de CPU |

> **Licenças Open-Source**: os textos originais de licença de todos os 10 núcleos estão incluídos em `/LICENSES/` e embarcados no APK em `app/src/main/assets/licenses/` (visualizáveis diretamente na tela **Configurações Gerais**).

---

## 3. Estrutura do Pendrive FAT32 (Storage Access Framework)

Selecione a pasta raiz `RETROBOX` ou `ROMS` no gerenciador USB do aplicativo. As ROMs **não** são copiadas permanentemente para os 8 GB internos (somente arquivos que exigem `need_fullpath`, como `.cue`+`.bin`/`.chd`, usam staging temporário limpo automaticamente ao sair do jogo).

```text
RETROBOX/
├── ROMS/
│   ├── NES/
│   ├── SMS/
│   ├── GB/
│   ├── GW/
│   ├── SNES/
│   ├── MD/
│   ├── GBC/
│   ├── GBA/
│   ├── PCE/
│   ├── PS1/        (ex.: .chd, .pbp ou .cue + .bin)
│   ├── SATURN/     (experimental)
│   └── JAGUAR/     (experimental)
├── CAPAS/          (imagens .png/.jpg com o mesmo nome base da ROM)
├── SAVES/          (SRAM .srm e Save States .state1 automáticos)
└── CONFIG/         (ou BIOS/ — arquivos de BIOS opcionais ex.: scph5501.bin)
```

---

## 4. Controle DualShock 4 Bluetooth

- **Interface**: D-Pad/Analógico esquerdo navegam pelas listas, **Cruz (A)** confirma, **Bolinha (B)** volta, **L1/R1** alternam abas principais e **PS** retorna ao menu ou abre o menu de pausa durante o jogo.
- **Em jogo**: eventos `KeyEvent` (`ACTION_DOWN` e `ACTION_UP`) e `MotionEvent` (analógicos esquerdo/direito, gatilhos L2/R2, D-Pad Hat, L3/R3) são convertidos em bitmask RetroPad e encaminhados via `nativeSetInputState` diretamente para `retro_input_state_t`.
- **Remapeamento**: configurável na tela **Controle DualShock 4** com ajuste de zona morta analógica.

---

## 5. Compilação e Testes

```bash
# Compilar APK Debug com núcleos NDK embarcados
./gradlew :app:assembleDebug

# Executar testes unitários e Robolectric (SDK 36)
./gradlew :app:testDebugUnitTest
```

### Limitações e Verificação neste Ambiente
- Os 10 núcleos Libretro C/C++ e a ponte JNI foram compilados via NDK `28.2.13676358` para `armeabi-v7a`, `arm64-v8a` e `x86_64`, e o APK debug compilou com sucesso.
- A suíte de testes unitários e Robolectric (`RetroboxCoreDomainTest`, `RetroboxRobolectricIntegrationTest`, `ExampleUnitTest`, `ExampleRobolectricTest`) foi executada via `./gradlew :app:testDebugUnitTest` com aprovação integral.
- **Importante**: este ambiente de build não possui ADB nem emulador Android em execução nem acesso físico ao projetor **AL-S338** ou a um **DualShock 4** real; portanto, testes interativos de áudio/vídeo em tempo real com ROMs e controle Bluetooth precisam ser validados diretamente no dispositivo físico após a instalação do APK.
