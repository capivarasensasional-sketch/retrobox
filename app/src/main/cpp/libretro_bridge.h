#ifndef RETROBOX_LIBRETRO_BRIDGE_H
#define RETROBOX_LIBRETRO_BRIDGE_H

#include <cstdint>
#include "libretro.h"

namespace retrobox {

constexpr int RETROBOX_OK = 0;
constexpr int RETROBOX_ERR_CORE_NOT_LOADED = -1;
constexpr int RETROBOX_ERR_DLOPEN_FAILED = -2;
constexpr int RETROBOX_ERR_INVALID_ROM = -3;
constexpr int RETROBOX_ERR_LOAD_GAME_FAILED = -4;
constexpr int RETROBOX_ERR_MISSING_SYMBOL = -5;
constexpr int RETROBOX_ERR_STATE_FAILED = -6;

struct LibretroSymbols {
    unsigned (*retro_api_version)() = nullptr;
    void (*retro_init)() = nullptr;
    void (*retro_deinit)() = nullptr;
    void (*retro_set_environment)(retro_environment_t) = nullptr;
    void (*retro_set_video_refresh)(retro_video_refresh_t) = nullptr;
    void (*retro_set_audio_sample)(retro_audio_sample_t) = nullptr;
    void (*retro_set_audio_sample_batch)(retro_audio_sample_batch_t) = nullptr;
    void (*retro_set_input_poll)(retro_input_poll_t) = nullptr;
    void (*retro_set_input_state)(retro_input_state_t) = nullptr;
    void (*retro_get_system_info)(struct retro_system_info*) = nullptr;
    void (*retro_get_system_av_info)(struct retro_system_av_info*) = nullptr;
    void (*retro_set_controller_port_device)(unsigned, unsigned) = nullptr;
    void (*retro_reset)() = nullptr;
    void (*retro_run)() = nullptr;
    size_t (*retro_serialize_size)() = nullptr;
    bool (*retro_serialize)(void*, size_t) = nullptr;
    bool (*retro_unserialize)(const void*, size_t) = nullptr;
    bool (*retro_load_game)(const struct retro_game_info*) = nullptr;
    void (*retro_unload_game)() = nullptr;
    void* (*retro_get_memory_data)(unsigned) = nullptr;
    size_t (*retro_get_memory_size)(unsigned) = nullptr;
};

} // namespace retrobox

#endif // RETROBOX_LIBRETRO_BRIDGE_H
