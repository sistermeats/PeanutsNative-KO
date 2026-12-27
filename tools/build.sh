#!/usr/bin/env bash
# Prepare the pinned 0.2.3 source and official payload, then build the Korean UI.
set -euo pipefail
repo=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)
work=${1:-"$repo/work"}
mkdir -p "$work/inputs" "$work/tooling"
work=$(cd "$work" && pwd)
official="$work/inputs/PeanutsNative-0.2.3.apk"
curl -fL --retry 3 https://github.com/igawa6/peanuts-native/releases/download/v0.2.3-1/PeanutsNative-0.2.3.apk -o "$official"
echo "c4155d4eff2910bfb1953eab5c0eb49ae7a78eca31fba0151b5e867199eb64bd  $official" | sha256sum -c -
archive="$work/inputs/source.zip"
curl -fL --retry 3 https://github.com/sistermeats/PeanutsNative-KO/releases/download/v0.2.3.2/PeanutsNative_0.2.3_KO2_v2_source.zip -o "$archive"
echo "03a5d39b2e9e408d65c7668b28d9366576fac4a3d4efaafc9aa39d0bb7c3f350  $archive" | sha256sum -c -
test ! -e "$work/PeanutsNative-KO-0.2.3"
unzip -q "$archive" -d "$work/inputs"
mv "$work/inputs/source" "$work/PeanutsNative-KO-0.2.3"
cp "$repo/localization/korean-ui.json" "$work/PeanutsNative-KO-0.2.3/app/src/main/assets/"
chmod +x "$work/PeanutsNative-KO-0.2.3/app/gradlew"
bash "$repo/tools/host.sh" "$work/PeanutsNative-KO-0.2.3" "$work/host-build"
app="$work/PeanutsNative-KO-0.2.3/app"
if [[ -n ${ANDROID_HOME:-} ]]; then printf 'sdk.dir=%s\n' "$ANDROID_HOME" > "$app/local.properties"; fi
cd "$app"
./gradlew --no-daemon assembleRelease testReleaseUnitTest --console=plain
mkdir -p "$repo/dist"
cp build/outputs/apk/release/nxnative-release-unsigned.apk "$repo/dist/PeanutsNative_0.2.3_KO2_v2_unsigned.apk"
python3 "$repo/tools/verify.py" --official "$official" --candidate "$repo/dist/PeanutsNative_0.2.3_KO2_v2_unsigned.apk" --source "$work/PeanutsNative-KO-0.2.3" --output "$repo/dist/verification.json"
python3 "$repo/tools/archive.py" "$work/PeanutsNative-KO-0.2.3" "$repo/dist/PeanutsNative_0.2.3_KO2_v2_source.zip"
cd "$repo/dist"
cp "$repo/tools/Sign-KO2.ps1" "$repo/KOREAN-BUILD.md" .
sha256sum *.apk *.zip verification.json Sign-KO2.ps1 KOREAN-BUILD.md > SHA256.txt
