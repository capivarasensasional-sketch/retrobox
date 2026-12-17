cmake_minimum_required(VERSION 3.22.1)
project("retrobox_libretro" LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

add_library(
    retrobox_libretro
    SHARED
    retrobox_libretro_jni.cpp
)

find_library(log-lib log)
find_library(android-lib android)
find_library(egl-lib EGL)
find_library(gles2-lib GLESv2)
find_library(opensles-lib OpenSLES)

target_include_directories(
    retrobox_libretro
    PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}
)

target_link_options(
    retrobox_libretro
    PRIVATE
    "-Wl,-z,max-page-size=16384"
)

target_link_libraries(
    retrobox_libretro
    ${log-lib}
    ${android-lib}
    ${egl-lib}
    ${gles2-lib}
    ${opensles-lib}
)
