#!/usr/bin/env bash
set -eu
tools=$(cd "$(dirname "$0")" && pwd)
src=$(cd "$1" && pwd)
build=$2
ndk=${ANDROID_NDK_ROOT:-$ANDROID_HOME/ndk/27.2.12479018}
bin=$ANDROID_HOME/cmake/3.22.1/bin
cd "$src"
git apply --ignore-space-change "$tools/ko4.patch"
mkdir -p android/app/src/main/java/dev/peanuts/bl3
cp "$tools/../localization/Repair.java" android/app/src/main/java/dev/peanuts/bl3/
cp "$tools/bl3_repair.py" android/app/src/main/assets/
"$bin/cmake" -S android/host -B "$build" -G Ninja -DCMAKE_MAKE_PROGRAM="$bin/ninja" \
  -DCMAKE_TOOLCHAIN_FILE="$ndk/build/cmake/android.toolchain.cmake" -DANDROID_ABI=arm64-v8a \
  -DANDROID_PLATFORM=android-33 -DNX_GENERIC_HOST=ON -DNX_LSFG=ON -DCMAKE_BUILD_TYPE=Release \
  -DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON -DPython3_EXECUTABLE="$(command -v python3)"
"$bin/ninja" -C "$build" -j 4 nxhost
"$ndk/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-strip" --strip-unneeded -o android/app/src/main/jniLibs/arm64-v8a/libnxhost.so "$build/libnxhost.so"
