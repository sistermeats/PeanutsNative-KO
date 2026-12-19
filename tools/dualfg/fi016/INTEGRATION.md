# Peanuts Native KO2 0.2.2.4 experimental frame generation

Based on https://github.com/qoqoqi/android-frame-interpolation commit 6b4a35081f2ae789ab61da1468b29be6f2aa4ba8 (0.16), GPLv3. See LICENSE and THIRD_PARTY.md. motion, engine and live are upstream reference files. Only the motion shaders are linked. No capture service, ADB controller, overlay or external installer is used.

The KO2 integration adapts motion/mplan.py normal packed mode to the existing Vulkan present queue in dm/gfx/vk_android/lsfg/fi.inc. Two frames are used to generate one midpoint. The previous motion estimate is discarded after gaps. Game-specific selection is in Lsfg.java and GameSettings.java. DM_LSFG_FI016=1 selects this backend at launch. The LSFG backend still requires a user-supplied DLL.

Regenerate the checked-in fi_spv.h using python fi016/compile_ko.py <NDK shader-tools directory containing glslc and spirv-val>. Build android/host via NDK CMake with ANDROID_ABI=arm64-v8a ANDROID_PLATFORM=android-33 NX_GENERIC_HOST=ON NX_LSFG=ON ANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON CMAKE_BUILD_TYPE=Release, target nxhost. Strip libnxhost.so into android/app/src/main/jniLibs/arm64-v8a. Run gradlew assembleRelease testReleaseUnitTest from android/app. Signing credentials are excluded.
