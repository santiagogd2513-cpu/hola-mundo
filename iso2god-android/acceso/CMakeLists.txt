# cmake -S acceso -B SALIDA -G Ninja -DCMAKE_TOOLCHAIN_FILE=<xsdk>/cmake/xsdk.cmake -DXSDK_TOOLCHAIN=<gcc de xsdk>
cmake_minimum_required(VERSION 3.25)
project(acceso C)
add_executable(acceso main.c busca.c)
set_target_properties(acceso PROPERTIES C_STANDARD 17 C_EXTENSIONS ON)
target_compile_options(acceso PRIVATE -Os -fno-store-merging -Wall -Wextra -Wno-format-truncation)
# El Title ID lo cambia la app por uno propio de cada acceso.
xsdk_add_xex(acceso TITLE_ID 0x51440000 VERSION 1.0.0.0)
# Para verlo en Xenia, que no tiene el controlador de video de la consola: -DPRUEBA=<pantalla.c que dibuja por VdSwap>
if(PRUEBA)
	get_filename_component(XSDK_DIR "${CMAKE_TOOLCHAIN_FILE}/../.." ABSOLUTE)
	target_sources(acceso PRIVATE ${PRUEBA})
	target_include_directories(acceso PRIVATE ${XSDK_DIR}/src)
	target_compile_definitions(acceso PRIVATE PRUEBA)
endif()
