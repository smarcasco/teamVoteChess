#!/bin/bash
set -e
NDK="/tmp/android-ndk-r27c/toolchains/llvm/prebuilt/linux-x86_64"
CXX="$NDK/bin/aarch64-linux-android28-clang++"
CC="$NDK/bin/aarch64-linux-android28-clang"
AR="$NDK/bin/llvm-ar"
SYSROOT_LIB="$NDK/sysroot/usr/lib/aarch64-linux-android"
OUTPUT="/mnt/c/workspaces/projects/VoteChess/app/src/main/jniLibs/arm64-v8a"

echo "=== Verifying tools ==="
"$CXX" --version
make --version

echo "=== Creating libpthread stub (pthread is in libc on Android) ==="
if [ ! -f "$SYSROOT_LIB/libpthread.a" ]; then
    echo "" > /tmp/empty.c
    "$CC" -c -o /tmp/empty.o /tmp/empty.c 2>/dev/null || true
    "$AR" rcs "$SYSROOT_LIB/libpthread.a" /tmp/empty.o
    echo "Created libpthread stub at $SYSROOT_LIB/libpthread.a"
else
    echo "libpthread stub already exists"
fi

echo "=== Also check for latomic ==="
if [ ! -f "$SYSROOT_LIB/libatomic.a" ]; then
    "$AR" rcs "$SYSROOT_LIB/libatomic.a" /tmp/empty.o
    echo "Created libatomic stub"
fi
ls -la "$SYSROOT_LIB/libpthread.a" "$SYSROOT_LIB/libatomic.a" 2>/dev/null || true

cd /tmp/stockfish-sf_17/src

echo "=== Cleaning previous build ==="
make clean 2>/dev/null || true

echo "=== Building Stockfish with 16KB page alignment ==="
NCPUS=$(nproc)
echo "CPUs: $NCPUS"

make -j$NCPUS \
    ARCH=armv8 \
    COMP=clang
    CXX="$CXX" \
    CC="$CC" \
    EXTRALDFLAGS="-static -z max-page-size=16384" \
    build

echo "=== Build finished ==="
ls -lh stockfish

echo "=== Verifying 16KB alignment ==="
readelf -l stockfish | grep -E "Type|LOAD|Align"

echo "=== Deploying to project ==="
OUTPUT_ASSETS="/mnt/c/workspaces/projects/VoteChess/app/src/main/assets/bin"
cp stockfish "${OUTPUT}/libstockfish.so"
# NOTE: libstockfish_bin.so is intentionally NOT copied. StockfishEngine falls back to
# libstockfish.so, and including the duplicate would push the AAB over the 200 MB Play Store limit.
cp stockfish "${OUTPUT_ASSETS}/stockfish-arm64-v8a"
echo "=== DONE. Files deployed ==="
ls -lh "${OUTPUT}/libstockfish.so" "${OUTPUT_ASSETS}/stockfish-arm64-v8a"
