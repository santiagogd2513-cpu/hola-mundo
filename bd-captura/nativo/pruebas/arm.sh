#!/bin/bash
# Corre pruebas/arm.c con el código para celular (NEON) en un procesador ARM de mentiras. NDK, JPEG y OBRA como en arma.sh, que tiene que haber corrido antes.
cd "$(dirname "$0")/.."; RES=$(ls -d "$NDK"/lib/clang/*); mkdir -p "$OBRA/arm"
una() { local abi=$1 t=$2 trip=$3 rt=$4 q=$5; shift 5; local L=$NDK/sysroot/usr/lib/$trip
    clang --target=$t --sysroot="$NDK/sysroot" -O2 "$@" -fno-emulated-tls -std=gnu11 -static -fuse-ld=lld -nostdlib -I"$JPEG" "$L/26/crtbegin_static.o" pruebas/arm.c uvc.c sonido.c pinta.c "$OBRA/$abi/libturbojpeg.a" \
        -Wl,--unresolved-symbols=ignore-all -Wl,--start-group "$RES/lib/linux/libclang_rt.builtins-$rt-android.a" "$RES/lib/linux/$rt/libunwind.a" "$L/libc.a" "$L/libm.a" -Wl,--end-group "$L/26/crtend_android.o" -o "$OBRA/arm/$abi"
    timeout 55 $q "$OBRA/arm/$abi" | sed "s/^/$abi  /"; echo "$abi sale ${PIPESTATUS[0]}"; }
una arm64-v8a aarch64-linux-android26 aarch64-linux-android aarch64 qemu-aarch64 &
una armeabi-v7a armv7a-linux-androideabi26 arm-linux-androideabi arm qemu-arm -mthumb -mfpu=neon & wait
