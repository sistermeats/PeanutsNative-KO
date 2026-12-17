#!/usr/bin/env bash
# Prepare the pinned 0.2.2.1 source and official payload, then build the Korean UI.
set -euo pipefail
repo=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)
work=${1:-"$repo/work"}
mkdir -p "$work/inputs" "$work/tooling"
work=$(cd "$work" && pwd)
official="$work/inputs/PeanutsNative-0.2.2.1.apk"
curl -fL --retry 3 https://github.com/igawa6/peanuts-native/releases/download/v0.2.2.1-1/PeanutsNative-0.2.2.1.apk -o "$official"
echo "5ec4a38b2d1317318d00667762d9d70888897072b5a1ef4da35ae5714b8e0de5  $official" | sha256sum -c -
git clone --depth 1 --branch v0.2.2.1-1 https://github.com/igawa6/peanuts-native.git "$work/upstream"
test "$(git -C "$work/upstream" rev-parse HEAD)" = b208b0cc8ca47ddb38acfe956aa6e7a6a07847d2
curl -fL --retry 3 https://github.com/skylot/jadx/releases/download/v1.5.7/jadx-1.5.7.zip -o "$work/tooling/jadx.zip"
echo "1755e4242ade71a077438723689f404079592ec7764a3a0572f98fef94ebcbf3  $work/tooling/jadx.zip" | sha256sum -c -
unzip -q "$work/tooling/jadx.zip" -d "$work/tooling/jadx"
chmod +x "$work/tooling/jadx/bin/jadx"
"$work/tooling/jadx/bin/jadx" --single-class dev.nxnative.android.BuildConfig --single-class-output "$work/inputs/BuildConfig.java" "$official"
python3 -m pip install -r "$repo/tools/requirements.txt"
python3 "$repo/tools/prepare_korean.py" --upstream "$work/upstream" --official-apk "$official" --official-config "$work/inputs/BuildConfig.java" --dest "$work/PeanutsNative-KO-0.2.2.1"
bash "$repo/tools/host.sh" "$work/PeanutsNative-KO-0.2.2.1" "$work/host-build"
app="$work/PeanutsNative-KO-0.2.2.1/android/app"
if [[ -n ${ANDROID_HOME:-} ]]; then printf 'sdk.dir=%s\n' "$ANDROID_HOME" > "$app/local.properties"; fi
cd "$app"
./gradlew --no-daemon assembleRelease testReleaseUnitTest --console=plain
mkdir -p "$repo/dist"
cp build/outputs/apk/release/nxnative-release-unsigned.apk "$repo/dist/PeanutsNative_0.2.2.1_KO2_v2_unsigned.apk"
python3 "$repo/tools/verify.py" --official "$official" --candidate "$repo/dist/PeanutsNative_0.2.2.1_KO2_v2_unsigned.apk" --source "$work/PeanutsNative-KO-0.2.2.1" --output "$repo/dist/verification.json"
python3 "$repo/tools/archive.py" "$work/PeanutsNative-KO-0.2.2.1" "$repo/dist/PeanutsNative_0.2.2.1_KO2_v2_source.zip"
cd "$repo/dist"
cp "$repo/tools/Sign-KO2.ps1" "$repo/KOREAN-BUILD.md" .
sha256sum *.apk *.zip verification.json Sign-KO2.ps1 KOREAN-BUILD.md > SHA256.txt
