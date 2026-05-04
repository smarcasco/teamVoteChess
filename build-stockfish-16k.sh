#!/bin/bash
# Build Stockfish for Android ARM64 with 16KB page size alignment
# Run this script inside WSL Ubuntu
set -e

NDK_VERSION="r27c"
NDK_DIR="/tmp/android-ndk-${NDK_VERSION}"
SF_VERSION="17"
SF_DIR="/tmp/stockfish-sf_${SF_VERSION}"
OUTPUT_DIR="/mnt/c/workspaces/projects/VoteChess/app/src/main/jniLibs/arm64-v8a"

echo "=== [1/5] Checking / Installing dependencies ==="
MISSING=""
command -v unzip >/dev/null 2>&1 || MISSING="$MISSING unzip"
command -v make  >/dev/null 2>&1 || MISSING="$MISSING make"
command -v readelf >/dev/null 2>&1 || MISSING="$MISSING binutils"

if [ -n "$MISSING" ]; then
    echo "Installing missing tools:$MISSING"
    sudo apt-get update -qq
    sudo apt-get install -y $MISSING
fi
echo "All dependencies present."

echo "=== [2/5] Downloading Android NDK ${NDK_VERSION} ==="
if [ ! -d "$NDK_DIR" ]; then
    NDK_URL="https://dl.google.com/android/repository/android-ndk-${NDK_VERSION}-linux.zip"
    echo "Downloading NDK (approx 700MB)..."
    wget --show-progress -O /tmp/ndk.zip "$NDK_URL"
    echo "Extracting NDK..."
    unzip -q /tmp/ndk.zip -d /tmp/
    rm /tmp/ndk.zip
    echo "NDK extracted to $NDK_DIR"
else
    echo "NDK already present at $NDK_DIR"
fi

TOOLCHAIN="${NDK_DIR}/toolchains/llvm/prebuilt/linux-x86_64"
CXX="${TOOLCHAIN}/bin/aarch64-linux-android28-clang++"
CC="${TOOLCHAIN}/bin/aarch64-linux-android28-clang"

echo "Using CXX: $CXX"
"$CXX" --version

echo "=== [3/5] Downloading Stockfish ${SF_VERSION} source ==="
if [ ! -d "$SF_DIR" ]; then
    SF_URL="https://github.com/official-stockfish/Stockfish/archive/refs/tags/sf_${SF_VERSION}.tar.gz"
    echo "Downloading Stockfish source..."
    wget --show-progress -O /tmp/sf.tar.gz "$SF_URL"
    echo "Extracting Stockfish source..."
    tar -xzf /tmp/sf.tar.gz -C /tmp/
    mv "/tmp/Stockfish-sf_${SF_VERSION}" "$SF_DIR"
    rm /tmp/sf.tar.gz
    echo "Stockfish extracted to $SF_DIR"
else
    echo "Stockfish source already present at $SF_DIR"
fi

echo "=== [4/5] Building Stockfish with 16KB page alignment ==="
cd "${SF_DIR}/src"

# Clean previous builds
make clean 2>/dev/null || true

# Check what LDFLAGS support the Makefile has
echo "Inspecting Makefile..."
if grep -q "EXTRALDFLAGS" Makefile; then
    echo "Makefile supports EXTRALDFLAGS"
    EXTRA_LD_VAR="EXTRALDFLAGS"
else
    echo "Makefile does not have EXTRALDFLAGS, will patch LDFLAGS directly"
    # Patch the Makefile to append our flags to the link line
    sed -i 's|-static\b|-static -z max-page-size=16384|' Makefile || true
    EXTRA_LD_VAR=""
fi

# Build for Android ARM64
# ARCH=armv8 targets aarch64 with neon support (Android ARM64)
# -static produces a self-contained executable
# -z max-page-size=16384 ensures 16KB page alignment
if [ -n "$EXTRA_LD_VAR" ]; then
    make -j$(nproc) \
        ARCH=armv8 \
        COMP=clang \
        CXX="$CXX" \
        CC="$CC" \
        EXTRALDFLAGS="-static -z max-page-size=16384" \
        build
else
    # Provide LDFLAGS via environment variable (appended by make)
    LDFLAGS="-static -z max-page-size=16384" \
    make -j$(nproc) \
        ARCH=armv8 \
        COMP=clang \
        CXX="$CXX" \
        CC="$CC" \
        build
fi

echo ""
echo "Build completed. Checking output binary..."
ls -lh stockfish

echo ""
echo "=== Verifying 16KB alignment ==="
readelf -l stockfish | grep -E "Type|LOAD|Align"

# Check if alignment is correct (should be 0x4000 = 16384)
ALIGN=$(readelf -l stockfish | grep "LOAD" | head -1 | awk '{print $NF}')
echo "LOAD alignment: $ALIGN"
if echo "$ALIGN" | grep -qE "0x4000|0x400000"; then
    echo ">>> 16KB alignment confirmed!"
else
    echo "WARNING: Alignment might not be 16KB. Check the readelf output above."
fi

echo ""
echo "=== [5/5] Deploying to project ==="
# Backup originals
mv "${OUTPUT_DIR}/libstockfish.so" "${OUTPUT_DIR}/libstockfish.so.bak" 2>/dev/null || true
mv "${OUTPUT_DIR}/libstockfish_bin.so" "${OUTPUT_DIR}/libstockfish_bin.so.bak" 2>/dev/null || true

# Copy new binary to both names
cp stockfish "${OUTPUT_DIR}/libstockfish.so"
cp stockfish "${OUTPUT_DIR}/libstockfish_bin.so"

echo ""
echo "=== BUILD COMPLETE ==="
echo "New binary: $(ls -lh ${OUTPUT_DIR}/libstockfish.so | awk '{print $5, $NF}')"
echo ""
echo "Original backups saved as .bak files."
echo "To restore originals if something goes wrong:"
echo "  mv ${OUTPUT_DIR}/libstockfish.so.bak ${OUTPUT_DIR}/libstockfish.so"
echo "  mv ${OUTPUT_DIR}/libstockfish_bin.so.bak ${OUTPUT_DIR}/libstockfish_bin.so"

