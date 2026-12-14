cmake_minimum_required(VERSION 3.22.1)
project(nitro_runtime_probe LANGUAGES CXX)

add_library(nitro_runtime_probe SHARED runtime_probe.cpp)

target_compile_features(nitro_runtime_probe PRIVATE cxx_std_17)
target_compile_options(nitro_runtime_probe PRIVATE -Wall -Wextra -Werror)

find_library(android_log log)
target_link_libraries(nitro_runtime_probe ${android_log})
