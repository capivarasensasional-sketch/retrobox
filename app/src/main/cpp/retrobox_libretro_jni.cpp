#include <jni.h>
#include <dlfcn.h>
#include <unistd.h>
#include <sys/stat.h>
#include <android/log.h>
#include <android/native_window.h>
#include <android/native_window_jni.h>
#include <EGL/egl.h>
#include <GLES2/gl2.h>
#include <SLES/OpenSLES.h>
#include <SLES/OpenSLES_Android.h>

#include <atomic>
#include <chrono>
#include <cstdarg>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <mutex>
#include <string>
#include <thread>
#include <unordered_map>
#include <vector>

#include "libretro.h"
#include "libretro_bridge.h"

#define LOG_TAG "RetroboxLibretro"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace {

// ============================================================================
// Estado Global do Núcleo & Loop de Emulação (1 jogo por vez)
// ============================================================================
struct EmulatorRuntime {
    std::mutex coreMutex;
    void* coreHandle = nullptr;
    retrobox::LibretroSymbols sym{};
    retro_system_info sysInfo{};
    retro_system_av_info avInfo{};
    std::string corePath;
    std::string systemDir;
    std::string saveDir;
    std::string lastError;

    bool coreInitialized = false;
    bool gameLoaded = false;
    int pixelFormat = RETRO_PIXEL_FORMAT_RGB565;

    // Loop de emulação em thread dedicada
    std::thread emuThread;
    std::atomic<bool> running{false};
    std::atomic<bool> paused{false};
    std::atomic<int> frameSkip{0};
    std::atomic<bool> bilinearFilter{false};
    std::atomic<bool> audioMuted{false};
    std::atomic<uint64_t> renderedFrames{0};

    // Entradas RetroPad Porta 0 (DualShock 4)
    std::atomic<uint32_t> joypadMask{0};
    std::atomic<int16_t> leftStickX{0};
    std::atomic<int16_t> leftStickY{0};
    std::atomic<int16_t> rightStickX{0};
    std::atomic<int16_t> rightStickY{0};

    // Variáveis internas do núcleo
    std::mutex varMutex;
    std::unordered_map<std::string, std::string> coreVariables;
    bool variablesDirty = false;
};

EmulatorRuntime g_emu;

// ============================================================================
// Renderizador OpenGL ES 2.0 + EGL ligado ao ANativeWindow
// ============================================================================
struct GlesRenderer {
    std::mutex windowMutex;
    ANativeWindow* pendingWindow = nullptr;
    ANativeWindow* activeWindow = nullptr;
    bool windowChanged = false;
    int surfaceWidth = 0;
    int surfaceHeight = 0;

    EGLDisplay display = EGL_NO_DISPLAY;
    EGLSurface surface = EGL_NO_SURFACE;
    EGLContext context = EGL_NO_CONTEXT;
    EGLConfig config = nullptr;

    GLuint program = 0;
    GLuint texture = 0;
    GLint attrPos = -1;
    GLint attrTex = -1;
    GLint unifSampler = -1;
    GLint unifSwizzleRb = -1;

    int texWidth = 0;
    int texHeight = 0;
    int texFormat = -1;
    std::vector<uint8_t> convertBuffer;

    void setWindow(ANativeWindow* win, int width, int height) {
        std::lock_guard<std::mutex> lock(windowMutex);
        if (pendingWindow && pendingWindow != win) {
            ANativeWindow_release(pendingWindow);
        }
        pendingWindow = win;
        surfaceWidth = width;
        surfaceHeight = height;
        windowChanged = true;
    }

    void destroyEglSurfaceOnly() {
        if (display != EGL_NO_DISPLAY) {
            eglMakeCurrent(display, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
            if (surface != EGL_NO_SURFACE) {
                eglDestroySurface(display, surface);
                surface = EGL_NO_SURFACE;
            }
        }
    }

    void shutdownEgl() {
        if (display != EGL_NO_DISPLAY) {
            eglMakeCurrent(display, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
            if (texture) {
                glDeleteTextures(1, &texture);
                texture = 0;
            }
            if (program) {
                glDeleteProgram(program);
                program = 0;
            }
            if (surface != EGL_NO_SURFACE) {
                eglDestroySurface(display, surface);
                surface = EGL_NO_SURFACE;
            }
            if (context != EGL_NO_CONTEXT) {
                eglDestroyContext(display, context);
                context = EGL_NO_CONTEXT;
            }
            eglTerminate(display);
            display = EGL_NO_DISPLAY;
        }
        if (activeWindow) {
            ANativeWindow_release(activeWindow);
            activeWindow = nullptr;
        }
        texWidth = 0;
        texHeight = 0;
        texFormat = -1;
    }

    GLuint compileShader(GLenum type, const char* src) {
        GLuint shader = glCreateShader(type);
        glShaderSource(shader, 1, &src, nullptr);
        glCompileShader(shader);
        GLint compiled = 0;
        glGetShaderiv(shader, GL_COMPILE_STATUS, &compiled);
        if (!compiled) {
            char info[256];
            glGetShaderInfoLog(shader, sizeof(info), nullptr, info);
            LOGE("Shader compile error: %s", info);
            glDeleteShader(shader);
            return 0;
        }
        return shader;
    }

    bool initEglIfNeeded() {
        std::lock_guard<std::mutex> lock(windowMutex);
        if (!windowChanged && surface != EGL_NO_SURFACE) {
            return true;
        }

        if (windowChanged) {
            destroyEglSurfaceOnly();
            if (activeWindow) {
                ANativeWindow_release(activeWindow);
                activeWindow = nullptr;
            }
            activeWindow = pendingWindow;
            pendingWindow = nullptr;
            windowChanged = false;
        }

        if (!activeWindow) {
            return false;
        }

        if (display == EGL_NO_DISPLAY) {
            display = eglGetDisplay(EGL_DEFAULT_DISPLAY);
            if (display == EGL_NO_DISPLAY) return false;
            if (!eglInitialize(display, nullptr, nullptr)) return false;

            const EGLint attribs[] = {
                EGL_RENDERABLE_TYPE, EGL_OPENGL_ES2_BIT,
                EGL_SURFACE_TYPE, EGL_WINDOW_BIT,
                EGL_RED_SIZE, 8,
                EGL_GREEN_SIZE, 8,
                EGL_BLUE_SIZE, 8,
                EGL_NONE
            };
            EGLint numConfigs = 0;
            if (!eglChooseConfig(display, attribs, &config, 1, &numConfigs) || numConfigs < 1) {
                return false;
            }
            const EGLint ctxAttribs[] = {EGL_CONTEXT_CLIENT_VERSION, 2, EGL_NONE};
            context = eglCreateContext(display, config, EGL_NO_CONTEXT, ctxAttribs);
            if (context == EGL_NO_CONTEXT) return false;
        }

        if (surface == EGL_NO_SURFACE) {
            surface = eglCreateWindowSurface(display, config, activeWindow, nullptr);
            if (surface == EGL_NO_SURFACE) return false;
        }

        if (!eglMakeCurrent(display, surface, surface, context)) {
            return false;
        }

        if (program == 0) {
            const char* vShader =
                "attribute vec2 aPos;\n"
                "attribute vec2 aTex;\n"
                "varying vec2 vTex;\n"
                "void main() {\n"
                "  gl_Position = vec4(aPos, 0.0, 1.0);\n"
                "  vTex = aTex;\n"
                "}\n";
            const char* fShader =
                "precision mediump float;\n"
                "varying vec2 vTex;\n"
                "uniform sampler2D uTex;\n"
                "uniform int uSwizzleRb;\n"
                "void main() {\n"
                "  vec4 c = texture2D(uTex, vTex);\n"
                "  if (uSwizzleRb == 1) {\n"
                "    gl_FragColor = vec4(c.b, c.g, c.r, 1.0);\n"
                "  } else {\n"
                "    gl_FragColor = vec4(c.r, c.g, c.b, 1.0);\n"
                "  }\n"
                "}\n";
            GLuint vs = compileShader(GL_VERTEX_SHADER, vShader);
            GLuint fs = compileShader(GL_FRAGMENT_SHADER, fShader);
            program = glCreateProgram();
            glAttachShader(program, vs);
            glAttachShader(program, fs);
            glLinkProgram(program);
            glDeleteShader(vs);
            glDeleteShader(fs);

            attrPos = glGetAttribLocation(program, "aPos");
            attrTex = glGetAttribLocation(program, "aTex");
            unifSampler = glGetUniformLocation(program, "uTex");
            unifSwizzleRb = glGetUniformLocation(program, "uSwizzleRb");
        }

        if (texture == 0) {
            glGenTextures(1, &texture);
            glBindTexture(GL_TEXTURE_2D, texture);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        }

        eglSwapInterval(display, 0);
        return true;
    }

    void renderFrame(const void* data, unsigned width, unsigned height, size_t pitch) {
        if (!data || width == 0 || height == 0) return;
        if (!initEglIfNeeded()) return;

        int vpW = 0, vpH = 0;
        {
            std::lock_guard<std::mutex> lock(windowMutex);
            vpW = surfaceWidth;
            vpH = surfaceHeight;
        }
        if (vpW <= 0 || vpH <= 0) {
            eglQuerySurface(display, surface, EGL_WIDTH, &vpW);
            eglQuerySurface(display, surface, EGL_HEIGHT, &vpH);
        }
        if (vpW <= 0 || vpH <= 0) return;

        glBindTexture(GL_TEXTURE_2D, texture);
        GLint filter = g_emu.bilinearFilter.load() ? GL_LINEAR : GL_NEAREST;
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, filter);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, filter);

        int swizzle = 0;
        const uint8_t* src = static_cast<const uint8_t*>(data);

        if (g_emu.pixelFormat == RETRO_PIXEL_FORMAT_XRGB8888) {
            swizzle = 1;
            const size_t rowBytes = static_cast<size_t>(width) * 4;
            const void* uploadPtr = data;
            if (pitch != rowBytes) {
                convertBuffer.resize(rowBytes * height);
                for (unsigned y = 0; y < height; ++y) {
                    std::memcpy(convertBuffer.data() + y * rowBytes, src + y * pitch, rowBytes);
                }
                uploadPtr = convertBuffer.data();
            }
            if (texWidth != static_cast<int>(width) || texHeight != static_cast<int>(height) ||
                texFormat != RETRO_PIXEL_FORMAT_XRGB8888) {
                glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, width, height, 0, GL_RGBA, GL_UNSIGNED_BYTE, uploadPtr);
                texWidth = static_cast<int>(width);
                texHeight = static_cast<int>(height);
                texFormat = RETRO_PIXEL_FORMAT_XRGB8888;
            } else {
                glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, width, height, GL_RGBA, GL_UNSIGNED_BYTE, uploadPtr);
            }
        } else if (g_emu.pixelFormat == RETRO_PIXEL_FORMAT_RGB565) {
            const size_t rowBytes = static_cast<size_t>(width) * 2;
            const void* uploadPtr = data;
            if (pitch != rowBytes) {
                convertBuffer.resize(rowBytes * height);
                for (unsigned y = 0; y < height; ++y) {
                    std::memcpy(convertBuffer.data() + y * rowBytes, src + y * pitch, rowBytes);
                }
                uploadPtr = convertBuffer.data();
            }
            if (texWidth != static_cast<int>(width) || texHeight != static_cast<int>(height) ||
                texFormat != RETRO_PIXEL_FORMAT_RGB565) {
                glTexImage2D(GL_TEXTURE_2D, 0, GL_RGB, width, height, 0, GL_RGB, GL_UNSIGNED_SHORT_5_6_5, uploadPtr);
                texWidth = static_cast<int>(width);
                texHeight = static_cast<int>(height);
                texFormat = RETRO_PIXEL_FORMAT_RGB565;
            } else {
                glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, width, height, GL_RGB, GL_UNSIGNED_SHORT_5_6_5, uploadPtr);
            }
        } else {
            // 0RGB1555 -> converter para RGB565
            const size_t rowBytes = static_cast<size_t>(width) * 2;
            convertBuffer.resize(rowBytes * height);
            uint16_t* dst = reinterpret_cast<uint16_t*>(convertBuffer.data());
            for (unsigned y = 0; y < height; ++y) {
                const uint16_t* sRow = reinterpret_cast<const uint16_t*>(src + y * pitch);
                for (unsigned x = 0; x < width; ++x) {
                    uint16_t p = sRow[x];
                    uint16_t r = (p >> 10) & 0x1F;
                    uint16_t g = (p >> 5) & 0x1F;
                    uint16_t b = p & 0x1F;
                    dst[y * width + x] = static_cast<uint16_t>((r << 11) | (g << 6) | b);
                }
            }
            if (texWidth != static_cast<int>(width) || texHeight != static_cast<int>(height) ||
                texFormat != RETRO_PIXEL_FORMAT_0RGB1555) {
                glTexImage2D(GL_TEXTURE_2D, 0, GL_RGB, width, height, 0, GL_RGB, GL_UNSIGNED_SHORT_5_6_5, convertBuffer.data());
                texWidth = static_cast<int>(width);
                texHeight = static_cast<int>(height);
                texFormat = RETRO_PIXEL_FORMAT_0RGB1555;
            } else {
                glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, width, height, GL_RGB, GL_UNSIGNED_SHORT_5_6_5, convertBuffer.data());
            }
        }

        // Aspect ratio letterbox/pillarbox
        float targetAspect = g_emu.avInfo.geometry.aspect_ratio > 0.01f
            ? g_emu.avInfo.geometry.aspect_ratio
            : (static_cast<float>(width) / static_cast<float>(height));
        float viewAspect = static_cast<float>(vpW) / static_cast<float>(vpH);
        float scaleX = 1.0f;
        float scaleY = 1.0f;
        if (viewAspect > targetAspect) {
            scaleX = targetAspect / viewAspect;
        } else {
            scaleY = viewAspect / targetAspect;
        }

        const GLfloat verts[] = {
            -scaleX,  scaleY, 0.0f, 0.0f,
            -scaleX, -scaleY, 0.0f, 1.0f,
             scaleX,  scaleY, 1.0f, 0.0f,
             scaleX, -scaleY, 1.0f, 1.0f
        };

        glViewport(0, 0, vpW, vpH);
        glClearColor(0.039f, 0.039f, 0.07f, 1.0f);
        glClear(GL_COLOR_BUFFER_BIT);

        glUseProgram(program);
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, texture);
        glUniform1i(unifSampler, 0);
        glUniform1i(unifSwizzleRb, swizzle);

        glEnableVertexAttribArray(attrPos);
        glEnableVertexAttribArray(attrTex);
        glVertexAttribPointer(attrPos, 2, GL_FLOAT, GL_FALSE, 4 * sizeof(GLfloat), verts);
        glVertexAttribPointer(attrTex, 2, GL_FLOAT, GL_FALSE, 4 * sizeof(GLfloat), verts + 2);
        glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
        glDisableVertexAttribArray(attrPos);
        glDisableVertexAttribArray(attrTex);

        eglSwapBuffers(display, surface);
        g_emu.renderedFrames.fetch_add(1, std::memory_order_relaxed);
    }
};

GlesRenderer g_video;

// ============================================================================
// Motor de Áudio OpenSL ES (Baixa Latência, Zero Alocação no Loop)
// ============================================================================
struct OpenSlAudioEngine {
    static constexpr size_t kRingCapacitySamples = 32768; // ~370ms @ 44.1kHz stereo
    static constexpr size_t kPeriodFrames = 512;
    static constexpr size_t kPeriodSamples = kPeriodFrames * 2;

    std::mutex audioMutex;
    SLObjectItf engineObj = nullptr;
    SLEngineItf engineItf = nullptr;
    SLObjectItf outputMixObj = nullptr;
    SLObjectItf playerObj = nullptr;
    SLPlayItf playerPlay = nullptr;
    SLAndroidSimpleBufferQueueItf bufferQueue = nullptr;

    std::vector<int16_t> ringBuffer;
    size_t readPos = 0;
    size_t writePos = 0;
    size_t availableSamples = 0;

    int16_t playBuffers[2][kPeriodSamples]{};
    int currentBufIdx = 0;
    bool initialized = false;

    static void bqCallback(SLAndroidSimpleBufferQueueItf /*bq*/, void* context) {
        auto* self = static_cast<OpenSlAudioEngine*>(context);
        self->enqueueNextBuffer();
    }

    void enqueueNextBuffer() {
        if (!initialized || !bufferQueue) return;
        int16_t* dst = playBuffers[currentBufIdx];
        currentBufIdx = (currentBufIdx + 1) & 1;

        {
            std::lock_guard<std::mutex> lock(audioMutex);
            if (g_emu.paused.load() || g_emu.audioMuted.load() || availableSamples < kPeriodSamples) {
                std::memset(dst, 0, kPeriodSamples * sizeof(int16_t));
            } else {
                for (size_t i = 0; i < kPeriodSamples; ++i) {
                    dst[i] = ringBuffer[readPos];
                    readPos = (readPos + 1) % kRingCapacitySamples;
                }
                availableSamples -= kPeriodSamples;
            }
        }
        (*bufferQueue)->Enqueue(bufferQueue, dst, kPeriodSamples * sizeof(int16_t));
    }

    bool start(int sampleRateHz) {
        stop();
        if (sampleRateHz < 8000 || sampleRateHz > 96000) {
            sampleRateHz = 44100;
        }

        ringBuffer.assign(kRingCapacitySamples, 0);
        readPos = 0;
        writePos = 0;
        availableSamples = 0;

        SLresult res = slCreateEngine(&engineObj, 0, nullptr, 0, nullptr, nullptr);
        if (res != SL_RESULT_SUCCESS) return false;
        if ((*engineObj)->Realize(engineObj, SL_BOOLEAN_FALSE) != SL_RESULT_SUCCESS) return false;
        if ((*engineObj)->GetInterface(engineObj, SL_IID_ENGINE, &engineItf) != SL_RESULT_SUCCESS) return false;

        if ((*engineItf)->CreateOutputMix(engineItf, &outputMixObj, 0, nullptr, nullptr) != SL_RESULT_SUCCESS) return false;
        if ((*outputMixObj)->Realize(outputMixObj, SL_BOOLEAN_FALSE) != SL_RESULT_SUCCESS) return false;

        SLDataLocator_AndroidSimpleBufferQueue locBufq = {SL_DATALOCATOR_ANDROIDSIMPLEBUFFERQUEUE, 2};
        SLDataFormat_PCM formatPcm = {
            SL_DATAFORMAT_PCM,
            2,
            static_cast<SLuint32>(sampleRateHz) * 1000,
            SL_PCMSAMPLEFORMAT_FIXED_16,
            SL_PCMSAMPLEFORMAT_FIXED_16,
            SL_SPEAKER_FRONT_LEFT | SL_SPEAKER_FRONT_RIGHT,
            SL_BYTEORDER_LITTLEENDIAN
        };
        SLDataSource audioSrc = {&locBufq, &formatPcm};

        SLDataLocator_OutputMix locOutmix = {SL_DATALOCATOR_OUTPUTMIX, outputMixObj};
        SLDataSink audioSnk = {&locOutmix, nullptr};

        const SLInterfaceID ids[1] = {SL_IID_BUFFERQUEUE};
        const SLboolean req[1] = {SL_BOOLEAN_TRUE};

        if ((*engineItf)->CreateAudioPlayer(engineItf, &playerObj, &audioSrc, &audioSnk, 1, ids, req) != SL_RESULT_SUCCESS) {
            return false;
        }
        if ((*playerObj)->Realize(playerObj, SL_BOOLEAN_FALSE) != SL_RESULT_SUCCESS) return false;
        if ((*playerObj)->GetInterface(playerObj, SL_IID_PLAY, &playerPlay) != SL_RESULT_SUCCESS) return false;
        if ((*playerObj)->GetInterface(playerObj, SL_IID_BUFFERQUEUE, &bufferQueue) != SL_RESULT_SUCCESS) return false;
        if ((*bufferQueue)->RegisterCallback(bufferQueue, bqCallback, this) != SL_RESULT_SUCCESS) return false;

        initialized = true;
        std::memset(playBuffers, 0, sizeof(playBuffers));
        (*playerPlay)->SetPlayState(playerPlay, SL_PLAYSTATE_PLAYING);
        (*bufferQueue)->Enqueue(bufferQueue, playBuffers[0], kPeriodSamples * sizeof(int16_t));
        (*bufferQueue)->Enqueue(bufferQueue, playBuffers[1], kPeriodSamples * sizeof(int16_t));
        LOGI("OpenSL ES iniciado a %d Hz", sampleRateHz);
        return true;
    }

    void pushSamples(const int16_t* data, size_t frames) {
        if (!initialized || !data || frames == 0 || g_emu.audioMuted.load()) return;
        const size_t totalSamples = frames * 2;
        std::lock_guard<std::mutex> lock(audioMutex);
        for (size_t i = 0; i < totalSamples; ++i) {
            if (availableSamples >= kRingCapacitySamples) {
                readPos = (readPos + 1) % kRingCapacitySamples;
                availableSamples--;
            }
            ringBuffer[writePos] = data[i];
            writePos = (writePos + 1) % kRingCapacitySamples;
            availableSamples++;
        }
    }

    void stop() {
        initialized = false;
        if (playerPlay) {
            (*playerPlay)->SetPlayState(playerPlay, SL_PLAYSTATE_STOPPED);
            playerPlay = nullptr;
        }
        if (bufferQueue) {
            (*bufferQueue)->Clear(bufferQueue);
            bufferQueue = nullptr;
        }
        if (playerObj) {
            (*playerObj)->Destroy(playerObj);
            playerObj = nullptr;
        }
        if (outputMixObj) {
            (*outputMixObj)->Destroy(outputMixObj);
            outputMixObj = nullptr;
        }
        if (engineObj) {
            (*engineObj)->Destroy(engineObj);
            engineObj = nullptr;
            engineItf = nullptr;
        }
    }
};

OpenSlAudioEngine g_audio;

// ============================================================================
// Callbacks Libretro
// ============================================================================
void RETRO_CALLCONV coreLogPrintf(enum retro_log_level level, const char* fmt, ...) {
    int prio = ANDROID_LOG_INFO;
    if (level == RETRO_LOG_WARN) prio = ANDROID_LOG_WARN;
    else if (level == RETRO_LOG_ERROR) prio = ANDROID_LOG_ERROR;
    else if (level == RETRO_LOG_DEBUG) prio = ANDROID_LOG_DEBUG;
    va_list args;
    va_start(args, fmt);
    __android_log_vprint(prio, "LibretroCore", fmt, args);
    va_end(args);
}

bool RETRO_CALLCONV coreEnvironmentCallback(unsigned cmd, void* data) {
    switch (cmd) {
        case RETRO_ENVIRONMENT_GET_CAN_DUPE: {
            *static_cast<bool*>(data) = true;
            return true;
        }
        case RETRO_ENVIRONMENT_SET_PIXEL_FORMAT: {
            auto fmt = *static_cast<const enum retro_pixel_format*>(data);
            if (fmt == RETRO_PIXEL_FORMAT_0RGB1555 ||
                fmt == RETRO_PIXEL_FORMAT_XRGB8888 ||
                fmt == RETRO_PIXEL_FORMAT_RGB565) {
                g_emu.pixelFormat = fmt;
                return true;
            }
            return false;
        }
        case RETRO_ENVIRONMENT_GET_SYSTEM_DIRECTORY: {
            *static_cast<const char**>(data) = g_emu.systemDir.c_str();
            return true;
        }
        case RETRO_ENVIRONMENT_GET_SAVE_DIRECTORY: {
            *static_cast<const char**>(data) = g_emu.saveDir.c_str();
            return true;
        }
        case RETRO_ENVIRONMENT_GET_CORE_ASSETS_DIRECTORY: {
            *static_cast<const char**>(data) = g_emu.systemDir.c_str();
            return true;
        }
        case RETRO_ENVIRONMENT_GET_LOG_INTERFACE: {
            auto* cb = static_cast<struct retro_log_callback*>(data);
            cb->log = coreLogPrintf;
            return true;
        }
        case RETRO_ENVIRONMENT_GET_OVERSCAN: {
            *static_cast<bool*>(data) = false;
            return true;
        }
        case RETRO_ENVIRONMENT_SET_PERFORMANCE_LEVEL:
        case RETRO_ENVIRONMENT_SET_INPUT_DESCRIPTORS:
        case RETRO_ENVIRONMENT_SET_CONTROLLER_INFO:
        case RETRO_ENVIRONMENT_SET_SUPPORT_NO_GAME:
        case RETRO_ENVIRONMENT_SET_CORE_OPTIONS:
        case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_V2:
        case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_INTL:
        case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_V2_INTL:
        case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_DISPLAY:
            return true;
        case RETRO_ENVIRONMENT_SET_VARIABLES: {
            const auto* vars = static_cast<const struct retro_variable*>(data);
            std::lock_guard<std::mutex> lock(g_emu.varMutex);
            while (vars && vars->key) {
                if (vars->value) {
                    const char* semi = std::strchr(vars->value, ';');
                    if (semi) {
                        const char* valStart = semi + 1;
                        while (*valStart == ' ') valStart++;
                        const char* pipe = std::strchr(valStart, '|');
                        std::string defVal = pipe ? std::string(valStart, pipe - valStart) : std::string(valStart);
                        g_emu.coreVariables.emplace(vars->key, defVal);
                    }
                }
                vars++;
            }
            return true;
        }
        case RETRO_ENVIRONMENT_GET_VARIABLE: {
            auto* var = static_cast<struct retro_variable*>(data);
            if (!var || !var->key) return false;
            std::lock_guard<std::mutex> lock(g_emu.varMutex);
            auto it = g_emu.coreVariables.find(var->key);
            if (it != g_emu.coreVariables.end()) {
                var->value = it->second.c_str();
                return true;
            }
            return false;
        }
        case RETRO_ENVIRONMENT_GET_VARIABLE_UPDATE: {
            *static_cast<bool*>(data) = g_emu.variablesDirty;
            g_emu.variablesDirty = false;
            return true;
        }
        case RETRO_ENVIRONMENT_GET_INPUT_DEVICE_CAPABILITIES: {
            *static_cast<uint64_t*>(data) = (1ULL << RETRO_DEVICE_JOYPAD) | (1ULL << RETRO_DEVICE_ANALOG);
            return true;
        }
        case RETRO_ENVIRONMENT_SET_GEOMETRY: {
            const auto* geom = static_cast<const struct retro_game_geometry*>(data);
            if (geom) {
                g_emu.avInfo.geometry = *geom;
            }
            return true;
        }
        case RETRO_ENVIRONMENT_SET_SYSTEM_AV_INFO: {
            const auto* info = static_cast<const struct retro_system_av_info*>(data);
            if (info) {
                g_emu.avInfo = *info;
            }
            return true;
        }
        case RETRO_ENVIRONMENT_SHUTDOWN: {
            g_emu.running.store(false);
            return true;
        }
        default:
            return false;
    }
}

void RETRO_CALLCONV coreVideoRefreshCallback(const void* data, unsigned width, unsigned height, size_t pitch) {
    if (!data) {
        // Quadro duplicado (frameskip ou frame sem alteração)
        return;
    }
    g_video.renderFrame(data, width, height, pitch);
}

void RETRO_CALLCONV coreAudioSampleCallback(int16_t left, int16_t right) {
    int16_t pair[2] = {left, right};
    g_audio.pushSamples(pair, 1);
}

size_t RETRO_CALLCONV coreAudioSampleBatchCallback(const int16_t* data, size_t frames) {
    g_audio.pushSamples(data, frames);
    return frames;
}

void RETRO_CALLCONV coreInputPollCallback() {
    // Estado é atualizado atomicamente via JNI antes de retro_run
}

int16_t RETRO_CALLCONV coreInputStateCallback(unsigned port, unsigned device, unsigned index, unsigned id) {
    if (port != 0) return 0;

    if (device == RETRO_DEVICE_JOYPAD) {
        uint32_t mask = g_emu.joypadMask.load(std::memory_order_relaxed);
        if (id == RETRO_DEVICE_ID_JOYPAD_MASK) {
            return static_cast<int16_t>(mask & 0xFFFF);
        }
        if (id < 16) {
            return ((mask >> id) & 1U) ? 1 : 0;
        }
        return 0;
    }

    if (device == RETRO_DEVICE_ANALOG) {
        if (index == RETRO_DEVICE_INDEX_ANALOG_LEFT) {
            if (id == RETRO_DEVICE_ID_ANALOG_X) return g_emu.leftStickX.load(std::memory_order_relaxed);
            if (id == RETRO_DEVICE_ID_ANALOG_Y) return g_emu.leftStickY.load(std::memory_order_relaxed);
        } else if (index == RETRO_DEVICE_INDEX_ANALOG_RIGHT) {
            if (id == RETRO_DEVICE_ID_ANALOG_X) return g_emu.rightStickX.load(std::memory_order_relaxed);
            if (id == RETRO_DEVICE_ID_ANALOG_Y) return g_emu.rightStickY.load(std::memory_order_relaxed);
        }
    }
    return 0;
}

void emulationThreadLoop() {
    LOGI("Thread de emulação iniciada (%.2f fps)", g_emu.avInfo.timing.fps);
    double fps = g_emu.avInfo.timing.fps > 1.0 ? g_emu.avInfo.timing.fps : 60.0;
    const auto frameDuration = std::chrono::duration_cast<std::chrono::steady_clock::duration>(
        std::chrono::duration<double>(1.0 / fps)
    );

    uint64_t tick = 0;
    auto nextFrameTime = std::chrono::steady_clock::now();

    while (g_emu.running.load(std::memory_order_acquire)) {
        if (g_emu.paused.load(std::memory_order_acquire)) {
            std::this_thread::sleep_for(std::chrono::milliseconds(16));
            nextFrameTime = std::chrono::steady_clock::now();
            continue;
        }

        if (g_emu.sym.retro_run) {
            g_emu.sym.retro_run();
        }
        tick++;

        nextFrameTime += frameDuration;
        auto now = std::chrono::steady_clock::now();
        if (nextFrameTime > now) {
            std::this_thread::sleep_until(nextFrameTime);
        } else if (now - nextFrameTime > frameDuration * 4) {
            // Evita espiral da morte em CPU limitada (1 GB RAM)
            nextFrameTime = now;
        }
    }

    g_video.shutdownEgl();
    LOGI("Thread de emulação encerrada.");
}

void stopLoopAndUnloadLocked() {
    g_emu.running.store(false);
    if (g_emu.emuThread.joinable()) {
        g_emu.emuThread.join();
    }
    g_audio.stop();

    if (g_emu.gameLoaded && g_emu.sym.retro_unload_game) {
        g_emu.sym.retro_unload_game();
        g_emu.gameLoaded = false;
    }
    if (g_emu.coreInitialized && g_emu.sym.retro_deinit) {
        g_emu.sym.retro_deinit();
        g_emu.coreInitialized = false;
    }
    if (g_emu.coreHandle) {
        dlclose(g_emu.coreHandle);
        g_emu.coreHandle = nullptr;
    }
    g_emu.sym = {};
    g_emu.joypadMask.store(0);
    g_emu.leftStickX.store(0);
    g_emu.leftStickY.store(0);
    g_emu.rightStickX.store(0);
    g_emu.rightStickY.store(0);
    g_emu.renderedFrames.store(0);
    {
        std::lock_guard<std::mutex> lock(g_emu.varMutex);
        g_emu.coreVariables.clear();
    }
}

template <typename T>
bool loadSym(void* handle, const char* name, T& outPtr) {
    outPtr = reinterpret_cast<T>(dlsym(handle, name));
    if (!outPtr) {
        LOGE("Símbolo Libretro ausente: %s", name);
        return false;
    }
    return true;
}

} // namespace

// ============================================================================
// JNI Exports
// ============================================================================
extern "C" {

JNIEXPORT jstring JNICALL
Java_com_example_emulation_NativeLibretroBridge_nativeGetBridgeVersion(
    JNIEnv* env,
    jobject /* thiz */
) {
    return env->NewStringUTF("RETROBOX Libretro NDK Engine v2.0 (EGL/GLES2 + OpenSL ES)");
}

JNIEXPORT jstring JNICALL
Java_com_example_emulation_NativeLibretroBridge_nativeGetLastError(
    JNIEnv* env,
    jobject /* thiz */
) {
    std::lock_guard<std::mutex> lock(g_emu.coreMutex);
    return env->NewStringUTF(g_emu.lastError.c_str());
}

JNIEXPORT jint JNICALL
Java_com_example_emulation_NativeLibretroBridge_nativeLoadCore(
    JNIEnv* env,
    jobject /* thiz */,
    jstring coreSoPath,
    jstring systemDirPath,
    jstring saveDirPath,
    jint frameSkip,
    jboolean bilinearFilter
) {
    std::lock_guard<std::mutex> lock(g_emu.coreMutex);
    stopLoopAndUnloadLocked();

    const char* cCore = env->GetStringUTFChars(coreSoPath, nullptr);
    const char* cSys = env->GetStringUTFChars(systemDirPath, nullptr);
    const char* cSave = env->GetStringUTFChars(saveDirPath, nullptr);

    g_emu.corePath = cCore ? cCore : "";
    g_emu.systemDir = cSys ? cSys : "";
    g_emu.saveDir = cSave ? cSave : "";

    if (cCore) env->ReleaseStringUTFChars(coreSoPath, cCore);
    if (cSys) env->ReleaseStringUTFChars(systemDirPath, cSys);
    if (cSave) env->ReleaseStringUTFChars(saveDirPath, cSave);

    g_emu.frameSkip.store(frameSkip);
    g_emu.bilinearFilter.store(bilinearFilter == JNI_TRUE);
    g_emu.pixelFormat = RETRO_PIXEL_FORMAT_RGB565;

    g_emu.coreHandle = dlopen(g_emu.corePath.c_str(), RTLD_NOW);
    if (!g_emu.coreHandle) {
        const char* err = dlerror();
        g_emu.lastError = err ? err : "Falha no dlopen do núcleo";
        LOGE("dlopen falhou (%s): %s", g_emu.corePath.c_str(), g_emu.lastError.c_str());
        return retrobox::RETROBOX_ERR_DLOPEN_FAILED;
    }

    auto& s = g_emu.sym;
    bool ok = loadSym(g_emu.coreHandle, "retro_api_version", s.retro_api_version) &&
              loadSym(g_emu.coreHandle, "retro_init", s.retro_init) &&
              loadSym(g_emu.coreHandle, "retro_deinit", s.retro_deinit) &&
              loadSym(g_emu.coreHandle, "retro_set_environment", s.retro_set_environment) &&
              loadSym(g_emu.coreHandle, "retro_set_video_refresh", s.retro_set_video_refresh) &&
              loadSym(g_emu.coreHandle, "retro_set_audio_sample", s.retro_set_audio_sample) &&
              loadSym(g_emu.coreHandle, "retro_set_audio_sample_batch", s.retro_set_audio_sample_batch) &&
              loadSym(g_emu.coreHandle, "retro_set_input_poll", s.retro_set_input_poll) &&
              loadSym(g_emu.coreHandle, "retro_set_input_state", s.retro_set_input_state) &&
              loadSym(g_emu.coreHandle, "retro_get_system_info", s.retro_get_system_info) &&
              loadSym(g_emu.coreHandle, "retro_get_system_av_info", s.retro_get_system_av_info) &&
              loadSym(g_emu.coreHandle, "retro_set_controller_port_device", s.retro_set_controller_port_device) &&
              loadSym(g_emu.coreHandle, "retro_reset", s.retro_reset) &&
              loadSym(g_emu.coreHandle, "retro_run", s.retro_run) &&
              loadSym(g_emu.coreHandle, "retro_serialize_size", s.retro_serialize_size) &&
              loadSym(g_emu.coreHandle, "retro_serialize", s.retro_serialize) &&
              loadSym(g_emu.coreHandle, "retro_unserialize", s.retro_unserialize) &&
              loadSym(g_emu.coreHandle, "retro_load_game", s.retro_load_game) &&
              loadSym(g_emu.coreHandle, "retro_unload_game", s.retro_unload_game) &&
              loadSym(g_emu.coreHandle, "retro_get_memory_data", s.retro_get_memory_data) &&
              loadSym(g_emu.coreHandle, "retro_get_memory_size", s.retro_get_memory_size);

    if (!ok) {
        g_emu.lastError = "Biblioteca nativa não exporta todos os símbolos Libretro necessários.";
        stopLoopAndUnloadLocked();
        return retrobox::RETROBOX_ERR_MISSING_SYMBOL;
    }

    unsigned apiVer = s.retro_api_version();
    std::memset(&g_emu.sysInfo, 0, sizeof(g_emu.sysInfo));
    s.retro_get_system_info(&g_emu.sysInfo);
    LOGI("Núcleo carregado: %s %s (API v%u, need_fullpath=%d)",
         g_emu.sysInfo.library_name ? g_emu.sysInfo.library_name : "?",
         g_emu.sysInfo.library_version ? g_emu.sysInfo.library_version : "?",
         apiVer,
         g_emu.sysInfo.need_fullpath ? 1 : 0);

    s.retro_set_environment(coreEnvironmentCallback);
    s.retro_set_video_refresh(coreVideoRefreshCallback);
    s.retro_set_audio_sample(coreAudioSampleCallback);
    s.retro_set_audio_sample_batch(coreAudioSampleBatchCallback);
    s.retro_set_input_poll(coreInputPollCallback);
    s.retro_set_input_state(coreInputStateCallback);

    s.retro_init();
    g_emu.coreInitialized = true;
    g_emu.lastError.clear();
    return retrobox::RETROBOX_OK;
}

JNIEXPORT jboolean JNICALL
Java_com_example_emulation_NativeLibretroBridge_nativeCoreNeedsFullPath(
    JNIEnv* /* env */,
    jobject /* thiz */
) {
    std::lock_guard<std::mutex> lock(g_emu.coreMutex);
    return g_emu.sysInfo.need_fullpath ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jint JNICALL
Java_com_example_emulation_NativeLibretroBridge_nativeLoadGameFromFd(
    JNIEnv* env,
    jobject /* thiz */,
    jint fileDescriptor,
    jstring romVirtualPath
) {
    std::lock_guard<std::mutex> lock(g_emu.coreMutex);
    if (!g_emu.coreInitialized || !g_emu.sym.retro_load_game) {
        g_emu.lastError = "Núcleo não inicializado.";
        return retrobox::RETROBOX_ERR_CORE_NOT_LOADED;
    }
    if (fileDescriptor < 0) {
        g_emu.lastError = "Descritor de arquivo SAF inválido.";
        return retrobox::RETROBOX_ERR_INVALID_ROM;
    }

    struct stat st{};
    if (fstat(fileDescriptor, &st) != 0 || st.st_size <= 0) {
        g_emu.lastError = "Não foi possível obter o tamanho da ROM via SAF.";
        return retrobox::RETROBOX_ERR_INVALID_ROM;
    }

    // Limite de segurança de leitura em RAM para hardware de 1 GB RAM
    constexpr off_t kMaxRamRomBytes = 128LL * 1024LL * 1024LL;
    if (st.st_size > kMaxRamRomBytes) {
        g_emu.lastError = "ROM excede o limite de memória RAM direta (128 MB); use carregamento por arquivo.";
        return retrobox::RETROBOX_ERR_INVALID_ROM;
    }

    std::vector<uint8_t> romData(static_cast<size_t>(st.st_size));
    lseek(fileDescriptor, 0, SEEK_SET);
    size_t totalRead = 0;
    while (totalRead < romData.size()) {
        ssize_t n = read(fileDescriptor, romData.data() + totalRead, romData.size() - totalRead);
        if (n <= 0) break;
        totalRead += static_cast<size_t>(n);
    }
    if (totalRead != romData.size()) {
        g_emu.lastError = "Leitura incompleta da ROM a partir do pendrive USB.";
        return retrobox::RETROBOX_ERR_INVALID_ROM;
    }

    const char* vPath = env->GetStringUTFChars(romVirtualPath, nullptr);
    std::string pathStr = vPath ? vPath : "rom.bin";
    if (vPath) env->ReleaseStringUTFChars(romVirtualPath, vPath);

    retro_game_info info{};
    info.path = pathStr.c_str();
    info.data = romData.data();
    info.size = romData.size();
    info.meta = nullptr;

    bool loaded = g_emu.sym.retro_load_game(&info);
    // Libera imediatamente o buffer temporário em RAM
    std::vector<uint8_t>().swap(romData);

    if (!loaded) {
        g_emu.lastError = "O núcleo Libretro recusou o arquivo ROM (formato ou BIOS ausente).";
        return retrobox::RETROBOX_ERR_LOAD_GAME_FAILED;
    }

    std::memset(&g_emu.avInfo, 0, sizeof(g_emu.avInfo));
    g_emu.sym.retro_get_system_av_info(&g_emu.avInfo);
    g_emu.sym.retro_set_controller_port_device(0, RETRO_DEVICE_JOYPAD);
    g_emu.gameLoaded = true;
    g_emu.paused.store(false);
    g_emu.running.store(true);

    g_audio.start(static_cast<int>(g_emu.avInfo.timing.sample_rate));
    g_emu.emuThread = std::thread(emulationThreadLoop);
    return retrobox::RETROBOX_OK;
}

JNIEXPORT jint JNICALL
Java_com_example_emulation_NativeLibretroBridge_nativeLoadGameFromPath(
    JNIEnv* env,
    jobject /* thiz */,
    jstring romFilePath
) {
    std::lock_guard<std::mutex> lock(g_emu.coreMutex);
    if (!g_emu.coreInitialized || !g_emu.sym.retro_load_game) {
        g_emu.lastError = "Núcleo não inicializado.";
        return retrobox::RETROBOX_ERR_CORE_NOT_LOADED;
    }

    const char* cPath = env->GetStringUTFChars(romFilePath, nullptr);
    std::string pathStr = cPath ? cPath : "";
    if (cPath) env->ReleaseStringUTFChars(romFilePath, cPath);

    retro_game_info info{};
    info.path = pathStr.c_str();
    info.meta = nullptr;

    std::vector<uint8_t> romData;
    if (!g_emu.sysInfo.need_fullpath) {
        FILE* f = std::fopen(pathStr.c_str(), "rb");
        if (!f) {
            g_emu.lastError = "Arquivo temporário da ROM inacessível.";
            return retrobox::RETROBOX_ERR_INVALID_ROM;
        }
        std::fseek(f, 0, SEEK_END);
        long sz = std::ftell(f);
        std::fseek(f, 0, SEEK_SET);
        if (sz > 0) {
            romData.resize(static_cast<size_t>(sz));
            std::fread(romData.data(), 1, romData.size(), f);
        }
        std::fclose(f);
        info.data = romData.data();
        info.size = romData.size();
    } else {
        info.data = nullptr;
        info.size = 0;
    }

    bool loaded = g_emu.sym.retro_load_game(&info);
    std::vector<uint8_t>().swap(romData);

    if (!loaded) {
        g_emu.lastError = "Núcleo recusou a imagem/ROM (verifique formato ou BIOS na pasta CONFIG/BIOS).";
        return retrobox::RETROBOX_ERR_LOAD_GAME_FAILED;
    }

    std::memset(&g_emu.avInfo, 0, sizeof(g_emu.avInfo));
    g_emu.sym.retro_get_system_av_info(&g_emu.avInfo);
    g_emu.sym.retro_set_controller_port_device(0, RETRO_DEVICE_JOYPAD);
    g_emu.gameLoaded = true;
    g_emu.paused.store(false);
    g_emu.running.store(true);

    g_audio.start(static_cast<int>(g_emu.avInfo.timing.sample_rate));
    g_emu.emuThread = std::thread(emulationThreadLoop);
    return retrobox::RETROBOX_OK;
}

JNIEXPORT void JNICALL
Java_com_example_emulation_NativeLibretroBridge_nativeSetSurface(
    JNIEnv* env,
    jobject /* thiz */,
    jobject surface,
    jint width,
    jint height
) {
    ANativeWindow* win = surface ? ANativeWindow_fromSurface(env, surface) : nullptr;
    g_video.setWindow(win, width, height);
}

JNIEXPORT void JNICALL
Java_com_example_emulation_NativeLibretroBridge_nativeSetPaused(
    JNIEnv* /* env */,
    jobject /* thiz */,
    jboolean paused
) {
    g_emu.paused.store(paused == JNI_TRUE);
}

JNIEXPORT void JNICALL
Java_com_example_emulation_NativeLibretroBridge_nativeResetGame(
    JNIEnv* /* env */,
    jobject /* thiz */
) {
    std::lock_guard<std::mutex> lock(g_emu.coreMutex);
    if (g_emu.gameLoaded && g_emu.sym.retro_reset) {
        bool wasPaused = g_emu.paused.exchange(true);
        std::this_thread::sleep_for(std::chrono::milliseconds(20));
        g_emu.sym.retro_reset();
        g_emu.paused.store(wasPaused);
    }
}

JNIEXPORT void JNICALL
Java_com_example_emulation_NativeLibretroBridge_nativeRunSingleStep(
    JNIEnv* /* env */,
    jobject /* thiz */
) {
    std::lock_guard<std::mutex> lock(g_emu.coreMutex);
    if (g_emu.gameLoaded && g_emu.sym.retro_run) {
        g_emu.sym.retro_run();
    }
}

JNIEXPORT void JNICALL
Java_com_example_emulation_NativeLibretroBridge_nativeUnloadGame(
    JNIEnv* /* env */,
    jobject /* thiz */
) {
    std::lock_guard<std::mutex> lock(g_emu.coreMutex);
    stopLoopAndUnloadLocked();
    g_video.setWindow(nullptr, 0, 0);
}

JNIEXPORT void JNICALL
Java_com_example_emulation_NativeLibretroBridge_nativeSetInputState(
    JNIEnv* /* env */,
    jobject /* thiz */,
    jint /* port */,
    jint buttonMask,
    jint leftX,
    jint leftY,
    jint rightX,
    jint rightY
) {
    g_emu.joypadMask.store(static_cast<uint32_t>(buttonMask), std::memory_order_relaxed);
    g_emu.leftStickX.store(static_cast<int16_t>(leftX), std::memory_order_relaxed);
    g_emu.leftStickY.store(static_cast<int16_t>(leftY), std::memory_order_relaxed);
    g_emu.rightStickX.store(static_cast<int16_t>(rightX), std::memory_order_relaxed);
    g_emu.rightStickY.store(static_cast<int16_t>(rightY), std::memory_order_relaxed);
}

JNIEXPORT jbyteArray JNICALL
Java_com_example_emulation_NativeLibretroBridge_nativeSaveStateBytes(
    JNIEnv* env,
    jobject /* thiz */
) {
    std::lock_guard<std::mutex> lock(g_emu.coreMutex);
    if (!g_emu.gameLoaded || !g_emu.sym.retro_serialize_size || !g_emu.sym.retro_serialize) {
        return nullptr;
    }
    bool wasPaused = g_emu.paused.exchange(true);
    std::this_thread::sleep_for(std::chrono::milliseconds(20));

    size_t sz = g_emu.sym.retro_serialize_size();
    jbyteArray out = nullptr;
    if (sz > 0 && sz <= 32 * 1024 * 1024) {
        std::vector<uint8_t> buf(sz);
        if (g_emu.sym.retro_serialize(buf.data(), sz)) {
            out = env->NewByteArray(static_cast<jsize>(sz));
            if (out) {
                env->SetByteArrayRegion(out, 0, static_cast<jsize>(sz), reinterpret_cast<const jbyte*>(buf.data()));
            }
        }
    }
    g_emu.paused.store(wasPaused);
    return out;
}

JNIEXPORT jboolean JNICALL
Java_com_example_emulation_NativeLibretroBridge_nativeLoadStateBytes(
    JNIEnv* env,
    jobject /* thiz */,
    jbyteArray stateData
) {
    std::lock_guard<std::mutex> lock(g_emu.coreMutex);
    if (!g_emu.gameLoaded || !g_emu.sym.retro_unserialize || !stateData) {
        return JNI_FALSE;
    }
    jsize len = env->GetArrayLength(stateData);
    if (len <= 0) return JNI_FALSE;

    bool wasPaused = g_emu.paused.exchange(true);
    std::this_thread::sleep_for(std::chrono::milliseconds(20));

    jbyte* ptr = env->GetByteArrayElements(stateData, nullptr);
    bool ok = ptr && g_emu.sym.retro_unserialize(ptr, static_cast<size_t>(len));
    if (ptr) env->ReleaseByteArrayElements(stateData, ptr, JNI_ABORT);

    g_emu.paused.store(wasPaused);
    return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jbyteArray JNICALL
Java_com_example_emulation_NativeLibretroBridge_nativeSaveSramBytes(
    JNIEnv* env,
    jobject /* thiz */
) {
    std::lock_guard<std::mutex> lock(g_emu.coreMutex);
    if (!g_emu.gameLoaded || !g_emu.sym.retro_get_memory_data || !g_emu.sym.retro_get_memory_size) {
        return nullptr;
    }
    size_t sz = g_emu.sym.retro_get_memory_size(RETRO_MEMORY_SAVE_RAM);
    void* ptr = g_emu.sym.retro_get_memory_data(RETRO_MEMORY_SAVE_RAM);
    if (!ptr || sz == 0 || sz > 4 * 1024 * 1024) return nullptr;

    jbyteArray out = env->NewByteArray(static_cast<jsize>(sz));
    if (out) {
        env->SetByteArrayRegion(out, 0, static_cast<jsize>(sz), reinterpret_cast<const jbyte*>(ptr));
    }
    return out;
}

JNIEXPORT jboolean JNICALL
Java_com_example_emulation_NativeLibretroBridge_nativeLoadSramBytes(
    JNIEnv* env,
    jobject /* thiz */,
    jbyteArray sramData
) {
    std::lock_guard<std::mutex> lock(g_emu.coreMutex);
    if (!g_emu.gameLoaded || !g_emu.sym.retro_get_memory_data || !g_emu.sym.retro_get_memory_size || !sramData) {
        return JNI_FALSE;
    }
    size_t sz = g_emu.sym.retro_get_memory_size(RETRO_MEMORY_SAVE_RAM);
    void* ptr = g_emu.sym.retro_get_memory_data(RETRO_MEMORY_SAVE_RAM);
    if (!ptr || sz == 0) return JNI_FALSE;

    jsize len = env->GetArrayLength(sramData);
    size_t copyLen = static_cast<size_t>(len) < sz ? static_cast<size_t>(len) : sz;
    jbyte* src = env->GetByteArrayElements(sramData, nullptr);
    if (src) {
        std::memcpy(ptr, src, copyLen);
        env->ReleaseByteArrayElements(sramData, src, JNI_ABORT);
        return JNI_TRUE;
    }
    return JNI_FALSE;
}

JNIEXPORT jlong JNICALL
Java_com_example_emulation_NativeLibretroBridge_nativeGetRenderedFrames(
    JNIEnv* /* env */,
    jobject /* thiz */
) {
    return static_cast<jlong>(g_emu.renderedFrames.load(std::memory_order_relaxed));
}

JNIEXPORT jdouble JNICALL
Java_com_example_emulation_NativeLibretroBridge_nativeGetFps(
    JNIEnv* /* env */,
    jobject /* thiz */
) {
    return g_emu.avInfo.timing.fps;
}

} // extern "C"
