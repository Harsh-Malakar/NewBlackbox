cmake_minimum_required(VERSION 3.18.1)
project(blackbox LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

add_library(dobby STATIC IMPORTED)
set_target_properties(dobby PROPERTIES
    IMPORTED_LOCATION "${CMAKE_CURRENT_SOURCE_DIR}/Dobby/${ANDROID_ABI}/libdobby.a"
)

add_library(xdl STATIC
    xdl/xdl.c
    xdl/xdl_iterate.c
    xdl/xdl_linker.c
    xdl/xdl_lzma.c
    xdl/xdl_util.c
)
target_include_directories(xdl PUBLIC "${CMAKE_CURRENT_SOURCE_DIR}")
target_compile_options(xdl PRIVATE -std=c11 -ffunction-sections -fdata-sections -w)

add_library(blackbox SHARED
    BoxCore.cpp
    hidden_api.cpp
    IO.cpp
    Utils/elf_util.cpp
    Utils/NativeIOEngine.cpp
    Hook/DexFileHook.cpp
    Hook/FileSystemHook.cpp
    Utils/VirtualSpoof.cpp
    Utils/HexDump.cpp
    Utils/AntiDetection.cpp
    Hook/VMClassLoaderHook.cpp
    Hook/UnixFileSystemHook.cpp
    Hook/BinderHook.cpp
    Hook/BaseHook.cpp
    JniHook/JniHook.cpp
)
target_include_directories(blackbox PRIVATE "${CMAKE_CURRENT_SOURCE_DIR}")
target_compile_options(blackbox PRIVATE
    -Wno-error=format-security
    -fvisibility=hidden
    -ffunction-sections
    -fdata-sections
    -w
    $<$<COMPILE_LANGUAGE:CXX>:-fexceptions -fms-extensions>
)
target_link_options(blackbox PRIVATE -Wl,--gc-sections,--strip-all,-z,max-page-size=16384)
target_link_libraries(blackbox PRIVATE dobby xdl log android z)

add_library(bcore_preload SHARED
    Utils/NativeIOEngine.cpp
    Preload/bcore_preload.cpp
)
target_include_directories(bcore_preload PRIVATE "${CMAKE_CURRENT_SOURCE_DIR}")
target_compile_options(bcore_preload PRIVATE
    -Wno-error=format-security
    -fvisibility=hidden
    -ffunction-sections
    -fdata-sections
    -w
)
target_link_options(bcore_preload PRIVATE -Wl,--gc-sections,--strip-all,-z,max-page-size=16384)
target_link_libraries(bcore_preload PRIVATE dobby xdl log)
