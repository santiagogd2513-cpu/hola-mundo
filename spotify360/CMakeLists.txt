cmake_minimum_required(VERSION 3.25)
project(spotify360 C)

add_executable(spotify360 src/main.c)
set_target_properties(spotify360 PROPERTIES C_STANDARD 17 C_EXTENSIONS ON)
target_compile_options(spotify360 PRIVATE -Wall -Wextra -Werror)

xsdk_add_xex(
    spotify360
    TITLE_ID 0x53505459
    NAME "Spotify 360 Prototype"
    VERSION 0.1.0.0
)
