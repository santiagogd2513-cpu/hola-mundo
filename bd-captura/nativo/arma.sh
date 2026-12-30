#!/bin/bash
# Compila libcaptura.so para el celular (arm64 y arm de 32) y la deja en app/src/main/jniLibs. No hace falta Android Studio.
#   NDK=carpeta con sysroot/ y lib/clang/ del NDK r27 (toolchains/llvm/prebuilt/linux-x86_64)
#   JPEG=carpeta con el código de libjpeg-turbo 2.1.5 (libjpeg-turbo_2.1.5.orig.tar.gz de Ubuntu)
#   OBRA=carpeta para lo compilado (no se guarda en el repo)
set -e
A=$(cd "$(dirname "$0")" && pwd)
: "${NDK:?falta NDK}" "${JPEG:?falta JPEG}" "${OBRA:?falta OBRA}"
RES=$(ls -d "$NDK"/lib/clang/*)
arma() { # abi  destino  procesador  carpeta  extra
    local abi=$1 t=$2 proc=$3 trip=$4 rt=$5; shift 5
    local L="$NDK/sysroot/usr/lib/$trip" F="--target=$t --sysroot=$NDK/sysroot -fPIC -O2 -g0 $*"
    if [ ! -f "$OBRA/$abi/libturbojpeg.a" ]; then
        cmake -S "$JPEG" -B "$OBRA/$abi" -G Ninja -DCMAKE_SYSTEM_NAME=Linux -DCMAKE_SYSTEM_PROCESSOR=$proc -DCMAKE_C_COMPILER=clang -DCMAKE_ASM_COMPILER=clang \
            -DCMAKE_C_FLAGS="$F" -DCMAKE_ASM_FLAGS="$F" -DCMAKE_TRY_COMPILE_TARGET_TYPE=STATIC_LIBRARY -DCMAKE_BUILD_TYPE=Release \
            -DENABLE_SHARED=0 -DREQUIRE_SIMD=1 -DWITH_JAVA=0 >"$OBRA/$abi.txt" 2>&1
        ninja -C "$OBRA/$abi" turbojpeg-static >>"$OBRA/$abi.txt" 2>&1
    fi
    mkdir -p "$A/../app/src/main/jniLibs/$abi"
    clang $F -std=gnu11 -Wall -Wextra -Wno-unused-parameter -fvisibility=hidden -shared -fuse-ld=lld -nostdlib -Wl,-soname,libcaptura.so \
        -Wl,-z,max-page-size=16384 -Wl,--gc-sections -Wl,-z,defs -Wl,-s -I"$JPEG" -L"$L/26" -L"$L" \
        "$L/26/crtbegin_so.o" "$A"/{usb,uvc,sonido,sonido_android,pinta,captura,jni}.c "$OBRA/$abi/libturbojpeg.a" \
        "$RES/lib/linux/libclang_rt.builtins-$rt-android.a" "$RES/lib/linux/${rt/aarch64/aarch64}/libunwind.a" \
        -laaudio -landroid -lEGL -lGLESv3 -llog -lm -lc -ldl "$L/26/crtend_so.o" -o "$A/../app/src/main/jniLibs/$abi/libcaptura.so"
    ls -la "$A/../app/src/main/jniLibs/$abi/libcaptura.so"
}
arma arm64-v8a aarch64-linux-android26 aarch64 aarch64-linux-android aarch64
arma armeabi-v7a armv7a-linux-androideabi26 arm arm-linux-androideabi arm -mthumb -mfpu=neon
