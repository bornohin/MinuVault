cmake_minimum_required(VERSION 3.22.1)

project("minuvault")

set(llama_dir ${CMAKE_CURRENT_SOURCE_DIR}/llama.cpp)

# Options for llama.cpp
set(LLAMA_BUILD_EXAMPLES OFF CACHE BOOL "llama.cpp: build examples" FORCE)
set(LLAMA_BUILD_TESTS OFF CACHE BOOL "llama.cpp: build tests" FORCE)
set(LLAMA_BUILD_SERVER OFF CACHE BOOL "llama.cpp: build server" FORCE)

# Optimization flags
# Note: -ffast-math is disabled because llama.cpp requires NaN/Inf support
if(ANDROID_ABI STREQUAL "arm64-v8a")
    add_compile_options(-march=armv8.2-a+dotprod+i8mm)
endif()

add_compile_options(-O3 -DNDEBUG -fno-finite-math-only)

# Add llama.cpp as a subdirectory
add_subdirectory(${llama_dir})

# Create our JNI library
add_library(minuvault SHARED minuvault-jni.cpp)

# Include directories
target_include_directories(minuvault PRIVATE
    ${llama_dir}/include
    ${llama_dir}/src
    ${llama_dir}/common
    ${llama_dir}/vendor # For nlohmann json
)

# Link against llama.cpp libraries
target_link_libraries(minuvault
    llama
    log
)
