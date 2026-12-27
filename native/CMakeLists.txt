cmake_minimum_required(VERSION 3.22.1)
project(hyperstatusbar LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

add_library(hyperstatusbar SHARED module.cpp)

target_compile_options(hyperstatusbar PRIVATE
    -O2
    -fvisibility=hidden
    -fvisibility-inlines-hidden
    -fno-exceptions
    -fno-rtti
    -Wall
    -Wextra
)

target_link_options(hyperstatusbar PRIVATE
    -Wl,--gc-sections
    -Wl,--strip-all
)

target_link_libraries(hyperstatusbar log)
