#!/usr/bin/env bash
# Builds Zyphra's ZONOS3-Mini voice engine (servers/ggml of github.com/Zyphra/ZONOS3-Mini) for Android phones
# (arm64-v8a) and copies the two programs Xavier needs into your app's jniLibs folder.
#
# Run it on your own PC (Linux, macOS, or Windows with WSL). You need:
#   - Android NDK r27 or newer (Android Studio > SDK Manager > SDK Tools > NDK), path in ANDROID_NDK_HOME
#   - CMake 3.18+, Ninja, git
#   - Rust (https://rustup.rs) with:  rustup target add aarch64-linux-android
#
# Usage:
#   ANDROID_NDK_HOME=/path/to/ndk ./build-android.sh /path/to/Xavier-os/app [--vulkan]
#
# It writes, inside <app>/src/main/jniLibs/arm64-v8a/:
#   libzonos3server.so   the zonos3-server program (Android only runs programs shipped this way)
#   libzonos3spk.so      spk-encoder-cli, which turns a voice clip into Xavier's voice embedding
# Nothing is uploaded or pushed. The model files (about 1 GB) are downloaded by the app on the phone, not here.
set -euo pipefail

APP_DIR="${1:?Give the path of your app module, for example ~/Xavier-os/app}"
VULKAN=OFF
[[ "${2:-}" == "--vulkan" ]] && VULKAN=ON
: "${ANDROID_NDK_HOME:?Set ANDROID_NDK_HOME to your Android NDK folder}"
API=29                      # Android 10+. Xavier targets newer, this is only the minimum the engine needs.
ABI=arm64-v8a
HERE="$(cd "$(dirname "$0")" && pwd)"
WORK="${WORK:-$HOME/zonos3-android-build}"

command -v cargo >/dev/null || { echo "Install Rust first: https://rustup.rs"; exit 1; }
rustup target list --installed | grep -q aarch64-linux-android || rustup target add aarch64-linux-android

# 1. Source, with its pinned submodules (ggml v0.27.0 and zyphra-textnorm). The ggml patches are applied by CMake.
if [[ ! -d "$WORK/ZONOS3-Mini" ]]; then
  git clone https://github.com/Zyphra/ZONOS3-Mini.git "$WORK/ZONOS3-Mini"
fi
cd "$WORK/ZONOS3-Mini"
git submodule update --init servers/ggml/ggml third_party/zyphra-textnorm

# 2. Let CMake build the Rust text normalizer for the phone instead of the PC (small CMake change, see the patch).
if ! grep -q ZONOS3_RUST_TARGET servers/ggml/CMakeLists.txt; then
  git apply "$HERE/android-textnorm-target.patch"
fi

# 3. Cross-compile. CPU by default; --vulkan also builds ggml's Vulkan backend for the phone's GPU (needs the
#    Vulkan SDK's glslc on your PC; try CPU first).
export CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/$(uname -s | tr A-Z a-z)-x86_64/bin/aarch64-linux-android$API-clang"
BUILD="$WORK/build-android-$ABI"
cmake -S servers/ggml -B "$BUILD" -G Ninja \
  -DCMAKE_TOOLCHAIN_FILE="$ANDROID_NDK_HOME/build/cmake/android.toolchain.cmake" \
  -DANDROID_ABI=$ABI -DANDROID_PLATFORM=android-$API -DANDROID_STL=c++_static \
  -DCMAKE_BUILD_TYPE=Release \
  -DZONOS3_RUST_TARGET=aarch64-linux-android \
  -DGGML_OPENMP=OFF -DGGML_NATIVE=OFF -DGGML_CPU_ARM_ARCH=armv8.2-a+dotprod+fp16 \
  -DGGML_VULKAN=$VULKAN \
  -DCMAKE_EXE_LINKER_FLAGS="-Wl,-z,max-page-size=16384"   # Google Play needs 16 KB-aligned native code
cmake --build "$BUILD" -j --target zonos3-server spk-encoder-cli

# 4. Copy into the app. The lib*.so names are what make Android install them as runnable files.
OUT="$APP_DIR/src/main/jniLibs/$ABI"
mkdir -p "$OUT"
cp "$BUILD/zonos3-server"    "$OUT/libzonos3server.so"
cp "$BUILD/spk-encoder-cli"  "$OUT/libzonos3spk.so"
"$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/$(uname -s | tr A-Z a-z)-x86_64/bin/llvm-strip" "$OUT"/libzonos3*.so
ls -la "$OUT"/libzonos3*.so
echo
echo "Done. Now set useLegacyPackaging = true for jniLibs in app/build.gradle(.kts), see README step 2."
