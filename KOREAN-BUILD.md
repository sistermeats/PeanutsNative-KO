# Peanuts Native 한글 2 · 0.2.2.1 v4 빌드 안내

공식 v0.2.2.1-1 (b208b0cc8ca47ddb38acfe956aa6e7a6a07847d2) 기반입니다. 앱 ID는 dev.nxnative.android.peanutsko2, 버전 코드는 20204, 업데이트 태그는 v0.2.2.4입니다.
공식 소스에 이미 포함된 보더랜드 3 멈춤 수정은 중복 적용하지 않습니다. 한글 2 전용 셰이더 보충과 세이브·빌드 이전을 유지합니다. 기존 사전에 localization/added-0.2.2.1.json을 합칩니다. 실기 설치 및 플레이는 미확인입니다.

## 재현


Linux, JDK 17, Python 3.12, Android SDK 36과 Build Tools 36.0.0, NDK 27.2.12479018, CMake 3.22.1, Git, curl 및 unzip이 필요합니다. `ANDROID_HOME`을 지정하고 `bash tools/build.sh`를 실행하세요. 공식 APK·JADX의 다운로드 SHA-256과 소스 커밋을 검사합니다.

대응 소스 ZIP에서는 `android/app/`에서 SDK 경로를 `local.properties`에 지정한 다음 `./gradlew assembleRelease testReleaseUnitTest --console=plain`을 실행합니다. Windows에서는 `gradlew.bat`을 사용합니다. `dist/` APK는 서명 전에는 설치할 수 없습니다.

소스 ZIP에는 전체 공식 소스, 수정 Android 소스, 공식 APK에서 추출한 자산과 네이티브 페이로드가 포함됩니다. 원본 Gradle 설정은 `android/app/build.upstream.gradle`에 보관했습니다. 한국어 사전과 셰이더 복구 스크립트를 추가합니다. libnxhost.so는 수정한 소스로 다시 빌드합니다. 저장소의 tools/host.sh는 공식 소스에 패치를 적용한 뒤 네이티브 라이브러리를 빌드합니다. 전체 대응 소스 ZIP에는 패치가 이미 적용되어 있습니다. 게임 지원 목록과 키트·셰이더·호스트 호환성 값도 공식 BuildConfig에서 유지합니다. 버전 이름은 키트와 같은 `0.2.2.1`입니다.

## 서명

한글 2 공개 인증서 SHA-256:

```text
bd4fe96ecfd47926d79fe5adad33b012c297ea8e68190fc8a62b842a02f5d528
```

향후 업데이트는 이 인증서에 대응하는 **한글 2 비밀키**로 서명해야 합니다. 새 키로 다시 서명하면 한글 2에도 업데이트 설치할 수 없습니다. 비밀키와 비밀번호는 공개 저장소·소스 ZIP·APK에 넣지 않습니다.

```sh
zipalign -P 16 -f 4 dist/PeanutsNative_0.2.2.1_KO2_v4_unsigned.apk dist/aligned.apk
apksigner sign --ks /private/peanuts-ko2-release.p12 --ks-key-alias peanuts-ko2 --out dist/PeanutsNative_0.2.2.1_KO2_v4.apk dist/aligned.apk
apksigner verify --verbose --print-certs dist/PeanutsNative_0.2.2.1_KO2_v4.apk
```

서명 도구의 비공개 입력으로 비밀번호를 입력하세요. 공개 릴리스에는 정식 이름의 서명 APK와 대응 소스·새 해시만 올립니다. CI는 미서명 후보를 Actions 아티팩트로만 보관하며 공개 릴리스를 자동으로 덮어쓰지 않습니다.


## Windows에서 기존 키로 서명하기

Actions의 unsigned 압축을 풀고 PowerShell에서 다음 명령을 실행합니다. 경로를 실제 키 파일 위치로 바꾸세요. 비밀번호는 서명 도구에서 입력합니다.

```powershell
.\Sign-KO2.ps1 -Keystore 'I:\키폴더\peanuts-ko2-release.p12'
```

Android SDK 설치 경로가 다르면 -BuildTools 인수로 36.0.0 폴더를 지정하세요. 인증서와 정렬 검사가 통과하면 같은 폴더에 서명된 APK가 생성됩니다. 배포 전 서명된 APK의 SHA-256으로 체크섬을 갱신하세요.

## 자체 보간

[FI 0.16 소스와 셰이더 생성 안내](tools/dualfg/fi016/INTEGRATION.md)를 참고하세요. 빌드 준비 단계에서 tools/dualfg의 파일을 적용합니다.
