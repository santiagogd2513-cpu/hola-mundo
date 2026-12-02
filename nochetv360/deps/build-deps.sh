#!/bin/bash
# Descarga (con versiones y sumas fijas) y compila las librerias externas
# para la Xbox 360. Resultado en deps/out/{include,lib,src,data}.
#
# Requiere el toolchain de libxenon en el PATH (xenon-gcc, xenon-ar).
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
DL="$HERE/download"
OUT="$HERE/out"
mkdir -p "$DL" "$OUT/include" "$OUT/lib" "$OUT/src" "$OUT/data"

MBEDTLS_VER=3.6.8
MBEDTLS_SHA=bc54b818e87f49c0b3281dd85d24adaede0e63b4e822e3fbd49c005a38b9595b
CJSON_VER=1.7.19
CJSON_C_SHA=298581a04a36c0165da4b0aade235c23088cb2faa58651d720ea2f3706ed0b0d
CJSON_H_SHA=25b0145150d500498e4d209cec69c18c42cf818bffcc54690be3b895a2a16dee
STB_COMMIT=6b5799bae8a1fe3792691ef4b72ae26434c3e799
STB_SHA=dfc2aadda6295f67f677587773f25e5bf8c8ad427ed0db7c518525c91e72e020
CACERT_DATE=2025-12-02
CACERT_SHA=f1407d974c5ed87d544bd931a278232e13925177e239fca370619aba63c757b4

fetch() { # url archivo sha
	if [ ! -f "$DL/$2" ]; then
		echo "[deps] bajando $2"
		curl -fsSL -o "$DL/$2.tmp" "$1"
		mv "$DL/$2.tmp" "$DL/$2"
	fi
	echo "$3  $DL/$2" | sha256sum -c --quiet -
}

fetch "https://github.com/Mbed-TLS/mbedtls/releases/download/mbedtls-$MBEDTLS_VER/mbedtls-$MBEDTLS_VER.tar.bz2" \
	"mbedtls-$MBEDTLS_VER.tar.bz2" "$MBEDTLS_SHA"
fetch "https://raw.githubusercontent.com/DaveGamble/cJSON/v$CJSON_VER/cJSON.c" "cJSON.c" "$CJSON_C_SHA"
fetch "https://raw.githubusercontent.com/DaveGamble/cJSON/v$CJSON_VER/cJSON.h" "cJSON.h" "$CJSON_H_SHA"
fetch "https://raw.githubusercontent.com/nothings/stb/$STB_COMMIT/stb_image.h" \
	"stb_image.h" "$STB_SHA"
fetch "https://curl.se/ca/cacert-$CACERT_DATE.pem" "cacert.pem" "$CACERT_SHA"

# --- mbedTLS -----------------------------------------------------------
if [ ! -f "$OUT/lib/libmbedtls.a" ]; then
	rm -rf "$DL/mbedtls-$MBEDTLS_VER"
	tar -xjf "$DL/mbedtls-$MBEDTLS_VER.tar.bz2" -C "$DL"
	cp "$HERE/mbedtls_user_config.h" "$DL/mbedtls-$MBEDTLS_VER/include/"
	MACHDEP="-DXENON -m32 -maltivec -fno-pic -mpowerpc64 -mhard-float"
	echo "[deps] compilando mbedTLS $MBEDTLS_VER"
	make -C "$DL/mbedtls-$MBEDTLS_VER/library" -j"$(nproc)" \
		CC=xenon-gcc AR=xenon-ar \
		CFLAGS="$MACHDEP -O2 -I../include -DMBEDTLS_USER_CONFIG_FILE='\"mbedtls_user_config.h\"'" \
		libmbedcrypto.a libmbedx509.a libmbedtls.a > "$DL/mbedtls-build.log" 2>&1 \
		|| { tail -40 "$DL/mbedtls-build.log"; exit 1; }
	cp "$DL/mbedtls-$MBEDTLS_VER"/library/lib*.a "$OUT/lib/"
	cp -r "$DL/mbedtls-$MBEDTLS_VER/include/mbedtls" "$DL/mbedtls-$MBEDTLS_VER/include/psa" "$OUT/include/"
	cp "$HERE/mbedtls_user_config.h" "$OUT/include/"
fi

# --- cJSON y stb_image (se compilan junto con la app) -------------------
cp "$DL/cJSON.c" "$OUT/src/"
cp "$DL/cJSON.h" "$OUT/include/"
cp "$DL/stb_image.h" "$OUT/include/"

# --- Certificados raiz (Mozilla, via curl.se) ---------------------------
cp "$DL/cacert.pem" "$OUT/data/cacert.pem"

echo "[deps] listo"
