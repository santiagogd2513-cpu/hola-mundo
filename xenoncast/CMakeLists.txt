# XenonCast: un .xex hecho con xsdk (https://github.com/xenosworks/xsdk).
#
#   deps/build-deps.sh
#   cmake -S . -B build -G Ninja -DCMAKE_TOOLCHAIN_FILE=<xsdk>/cmake/xsdk.cmake \
#         -DXSDK_TOOLCHAIN=<compilador de xsdk>
#   cmake --build build        ->  build/xenoncast.xex
cmake_minimum_required(VERSION 3.25)
project(xenoncast C ASM)

set(DEPS ${CMAKE_CURRENT_SOURCE_DIR}/deps/out)
if(NOT EXISTS ${DEPS}/lib/libmbedtls.a OR NOT EXISTS ${DEPS}/lib/libavcodec.a)
	message(FATAL_ERROR "Faltan las dependencias: corre deps/build-deps.sh primero")
endif()

add_executable(xenoncast
	source/main.c
	source/ui.c
	source/gfx.c
	source/keyboard.c
	source/config.c
	source/http.c
	source/tls.c
	source/yt.c
	source/thumbs.c
	source/history.c
	source/watched.c
	source/subs.c
	${DEPS}/src/qrcodegen.c
	source/stream.c
	source/player.c
	source/vid.c
	source/cacert.S
	source/remote_html.S
	source/remote.c
	source/xsdk/platform_xsdk.c
	source/xsdk/net_xsdk.c
	${DEPS}/src/cJSON.c
	${DEPS}/src/zlib/adler32.c
	${DEPS}/src/zlib/crc32.c
	${DEPS}/src/zlib/inflate.c
	${DEPS}/src/zlib/inftrees.c
	${DEPS}/src/zlib/inffast.c
	${DEPS}/src/zlib/zutil.c
)
set_target_properties(xenoncast PROPERTIES C_STANDARD 17 C_EXTENSIONS ON)
target_include_directories(xenoncast PRIVATE source ${DEPS}/include)
target_compile_definitions(xenoncast PRIVATE
	MBEDTLS_USER_CONFIG_FILE="mbedtls_user_config.h")
target_compile_options(xenoncast PRIVATE $<$<COMPILE_LANGUAGE:C>:-O2 -Wall>)
# cacert.S incluye el archivo de certificados con .incbin
target_compile_options(xenoncast PRIVATE $<$<COMPILE_LANGUAGE:ASM>:-Wa,-I${DEPS}/data -Wa,-I${CMAKE_CURRENT_SOURCE_DIR}/web>)
set_source_files_properties(${DEPS}/src/qrcodegen.c ${DEPS}/src/cJSON.c ${DEPS}/src/zlib/adler32.c ${DEPS}/src/zlib/crc32.c
	${DEPS}/src/zlib/inflate.c ${DEPS}/src/zlib/inftrees.c ${DEPS}/src/zlib/inffast.c
	${DEPS}/src/zlib/zutil.c PROPERTIES COMPILE_OPTIONS "-w")
# Para repartir los hilos de FFmpeg por los nucleos (source/xsdk/platform_xsdk.c)
target_link_options(xenoncast PRIVATE -Wl,--wrap=pthread_create)
target_link_libraries(xenoncast PRIVATE
	${DEPS}/lib/libavformat.a ${DEPS}/lib/libavcodec.a ${DEPS}/lib/libswresample.a ${DEPS}/lib/libavutil.a
	${DEPS}/lib/libmbedtls.a ${DEPS}/lib/libmbedx509.a ${DEPS}/lib/libmbedcrypto.a)

# Si cambia la pagina del control, volver a armar el .xex
set_source_files_properties(source/remote_html.S PROPERTIES OBJECT_DEPENDS ${CMAKE_CURRENT_SOURCE_DIR}/web/remote.html)

xsdk_add_xex(xenoncast TITLE_ID 584E4331 NAME "XenonCast" VERSION 0.13.0.0)
