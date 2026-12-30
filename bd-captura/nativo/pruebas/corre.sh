#!/bin/bash
# Las pruebas en el computador. JPEG y OBRA como en arma.sh (OBRA/pc tiene libturbojpeg.a para el computador).
A=$(cd "$(dirname "$0")/.." && pwd)
gcc -std=gnu11 -O1 -g -Wall -Wextra -DPRUEBA -D_GNU_SOURCE ${REVISA:--fsanitize=address,undefined} -I"$JPEG" "$A"/{uvc,sonido,pinta,captura,usb}.c "$A/pruebas/prueba.c" "$OBRA/pc/libturbojpeg.a" -lEGL -lGLESv2 -lm -lpthread -o "$OBRA/${SALE:-prueba}" || exit 1
export EGL_PLATFORM=surfaceless LIBGL_ALWAYS_SOFTWARE=1 LP_NUM_THREADS=2 ASAN_OPTIONS=detect_leaks=0
"$OBRA/${SALE:-prueba}" "$@"
