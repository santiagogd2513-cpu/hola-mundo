#!/bin/bash
# Descarga (con versiones y sumas fijas) y compila las librerias externas
# para la Xbox 360 con el compilador de xsdk. Resultado en
# deps/out/{include,lib,src,data}.
#
# XSDK_TOOLCHAIN = donde esta instalado el compilador de xsdk
# (por defecto ~/xsdk-gcc, igual que en la guia de xsdk).
# XSDK_ROOT = el repositorio de xsdk ya compilado (build/libxsdk.a),
# por defecto ~/xsdk. FFmpeg lo necesita para sus pruebas de configure.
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
FFMPEG_VER=7.1.2
FFMPEG_SHA=089bc60fb59d6aecc5d994ff530fd0dcb3ee39aa55867849a2bbc4e555f9c304
QR_COMMIT=9a217d443937f60cc56c1458c39a211d7f2d3af5
QR_C_SHA=6a2b9cc65176f2345dde260c74b6d352627e8a0a6385d086ae0e9c5d0913c70c
QR_H_SHA=9eb73b8ba0037c86a25979385fd6d21fbfbb89e56853d05ccdcb2d2bb8e00da3
ZLIB_VER=1.3.1
ZLIB_SHA=9a93b2b7dfdac77ceba5a558a580e74667dd6fede4585b91eefb60f03b72df23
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
fetch "https://ffmpeg.org/releases/ffmpeg-$FFMPEG_VER.tar.xz" "ffmpeg-$FFMPEG_VER.tar.xz" "$FFMPEG_SHA"
fetch "https://raw.githubusercontent.com/nayuki/QR-Code-generator/$QR_COMMIT/c/qrcodegen.c" "qrcodegen.c" "$QR_C_SHA"
fetch "https://raw.githubusercontent.com/nayuki/QR-Code-generator/$QR_COMMIT/c/qrcodegen.h" "qrcodegen.h" "$QR_H_SHA"
fetch "https://zlib.net/fossils/zlib-$ZLIB_VER.tar.gz" "zlib-$ZLIB_VER.tar.gz" "$ZLIB_SHA"
fetch "https://curl.se/ca/cacert-$CACERT_DATE.pem" "cacert.pem" "$CACERT_SHA"

XSDK_TOOLCHAIN="${XSDK_TOOLCHAIN:-$HOME/xsdk-gcc}"
CC="$XSDK_TOOLCHAIN/bin/powerpc-xsdk-elf-gcc"
AR="$XSDK_TOOLCHAIN/bin/powerpc-xsdk-elf-ar"
[ -x "$CC" ] || { echo "[deps] no encuentro el compilador de xsdk en $CC"; exit 1; }
XSDK_ROOT="${XSDK_ROOT:-$HOME/xsdk}"
[ -f "$XSDK_ROOT/build/libxsdk.a" ] || { echo "[deps] falta $XSDK_ROOT/build/libxsdk.a (compila xsdk primero)"; exit 1; }

# --- mbedTLS -----------------------------------------------------------
if [ ! -f "$OUT/lib/libmbedtls.a" ]; then
	rm -rf "$DL/mbedtls-$MBEDTLS_VER"
	tar -xjf "$DL/mbedtls-$MBEDTLS_VER.tar.bz2" -C "$DL"
	cp "$HERE/mbedtls_user_config.h" "$DL/mbedtls-$MBEDTLS_VER/include/"
	echo "[deps] compilando mbedTLS $MBEDTLS_VER"
	make -C "$DL/mbedtls-$MBEDTLS_VER/library" -j"$(nproc)" \
		CC="$CC" AR="$AR" \
		CFLAGS="-mcpu=cell -fno-pic -O2 -I../include -DMBEDTLS_USER_CONFIG_FILE='\"mbedtls_user_config.h\"'" \
		libmbedcrypto.a libmbedx509.a libmbedtls.a > "$DL/mbedtls-build.log" 2>&1 \
		|| { tail -40 "$DL/mbedtls-build.log"; exit 1; }
	cp "$DL/mbedtls-$MBEDTLS_VER"/library/lib*.a "$OUT/lib/"
	cp -r "$DL/mbedtls-$MBEDTLS_VER/include/mbedtls" "$DL/mbedtls-$MBEDTLS_VER/include/psa" "$OUT/include/"
	cp "$HERE/mbedtls_user_config.h" "$OUT/include/"
fi

# --- FFmpeg: solo H.264 + AAC dentro de MP4 -----------------------------
if [ ! -f "$OUT/lib/libavcodec.a" ]; then
	rm -rf "$DL/ffmpeg-$FFMPEG_VER"
	tar -xJf "$DL/ffmpeg-$FFMPEG_VER.tar.xz" -C "$DL"
	echo "[deps] compilando FFmpeg $FFMPEG_VER (H.264, AAC, MP4)"
	(
		cd "$DL/ffmpeg-$FFMPEG_VER"
		PATH="$XSDK_TOOLCHAIN/bin:$PATH" ./configure --prefix="$OUT/ffmpeg" \
			--enable-cross-compile --cross-prefix=powerpc-xsdk-elf- --arch=ppc --target-os=none \
			--disable-asm --disable-altivec --disable-vsx --disable-power8 \
			--disable-everything --disable-programs --disable-doc --disable-network \
			--disable-avdevice --disable-avfilter --disable-swscale \
			--enable-avcodec --enable-avformat --enable-swresample \
			--enable-decoder=h264,aac --enable-demuxer=mov --enable-parser=h264,aac \
			--enable-pthreads --disable-w32threads --disable-os2threads --disable-iconv \
			--disable-zlib --disable-bzlib --disable-lzma --disable-debug --pkg-config=false \
			--extra-cflags="-mcpu=cell -fno-pic -O2 -isystem $XSDK_ROOT/include" \
			--extra-ldflags="-static -nostdlib -T $XSDK_ROOT/src/xsdk.ld" \
			--extra-libs="-Wl,--start-group $XSDK_ROOT/build/libxsdk.a -lc -lm -lgcc -Wl,--end-group"
		PATH="$XSDK_TOOLCHAIN/bin:$PATH" make -j"$(nproc)"
		PATH="$XSDK_TOOLCHAIN/bin:$PATH" make install
	) > "$DL/ffmpeg-build.log" 2>&1 || { tail -60 "$DL/ffmpeg-build.log"; exit 1; }
	cp "$OUT"/ffmpeg/lib/*.a "$OUT/lib/"
	cp -r "$OUT"/ffmpeg/include/* "$OUT/include/"
fi

# --- cJSON y stb_image (se compilan junto con la app) -------------------
cp "$DL/cJSON.c" "$OUT/src/"
cp "$DL/cJSON.h" "$OUT/include/"
cp "$DL/stb_image.h" "$OUT/include/"
cp "$DL/qrcodegen.c" "$OUT/src/"
cp "$DL/qrcodegen.h" "$OUT/include/"

# --- zlib (solo lo necesario para descomprimir gzip) --------------------
rm -rf "$DL/zlib-$ZLIB_VER" "$OUT/src/zlib"
tar -xzf "$DL/zlib-$ZLIB_VER.tar.gz" -C "$DL"
mkdir -p "$OUT/src/zlib"
for f in adler32.c crc32.c inflate.c inftrees.c inffast.c zutil.c \
	 crc32.h inflate.h inftrees.h inffast.h inffixed.h zutil.h gzguts.h; do
	cp "$DL/zlib-$ZLIB_VER/$f" "$OUT/src/zlib/"
done
cp "$DL/zlib-$ZLIB_VER/zlib.h" "$DL/zlib-$ZLIB_VER/zconf.h" "$OUT/include/"

# --- Certificados raiz (Mozilla, via curl.se) ---------------------------
cp "$DL/cacert.pem" "$OUT/data/cacert.pem"

echo "[deps] listo"
