# The pack-key native library (D-196). Pure C, no STL or OpenSSL; stripped,
# with hidden symbols except JNI_OnLoad, so the Java_ entry points and the
# recombination are not exported names.
cmake_minimum_required(VERSION 3.22.1)
project(kukipackkey C)

add_library(kukipackkey SHARED kuki_packkey.c kuki_sha256.c)
target_include_directories(kukipackkey PRIVATE ${CMAKE_CURRENT_BINARY_DIR} ${KUKI_MASKED_DIR})

target_compile_options(kukipackkey PRIVATE -O2 -Wall -Wextra -fvisibility=hidden -fno-exceptions -ffunction-sections -fdata-sections)
target_link_options(kukipackkey PRIVATE -Wl,--gc-sections -Wl,--exclude-libs,ALL -Wl,-z,noexecstack)
