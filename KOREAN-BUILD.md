# Peanuts Native 0.2.0 한글 2 별도 설치판 빌드

- 공식 기반: `v0.2.0-1`, 커밋 `24f42e1b109dde7fd6c86c4fa5b66fec12379739`
- Android 버전 이름 / 코드: `0.2.0` / `20002`
- 한글판 수정 번호 / 태그: `0.2.0.2` / `v0.2.0.2`
- 앱 ID: `dev.nxnative.android.peanutsko2`
- 앱 이름: `Peanuts Native 한글 2`
- 업데이트: `sistermeats/PeanutsNative-KO`의 `PeanutsNative_<version>_KO2_v<revision>.apk`만 선택

기존 `.peanutsko` 앱과 다른 앱입니다. 이전 서명키 유실 후 사용자 요청에 따라 별도 설치판을 만들었습니다. 기존 앱과 데이터를 대체하지 않습니다. 이전 APK의 비밀키를 복원한 것이 아닙니다.

## 재현

Linux, JDK 17, Python 3.12, Android SDK 36과 Build Tools 36.0.0, Git, curl 및 unzip이 필요합니다. `ANDROID_HOME`을 지정하고 `bash tools/build.sh`를 실행하세요. 공식 APK·JADX의 다운로드 SHA-256과 소스 커밋을 검사합니다.

대응 소스 ZIP에서는 `android/app/`에서 SDK 경로를 `local.properties`에 지정한 다음 `./gradlew assembleRelease testReleaseUnitTest --console=plain`을 실행합니다. Windows에서는 `gradlew.bat`을 사용합니다. `dist/` APK는 서명 전에는 설치할 수 없습니다.

소스 ZIP에는 전체 공식 소스, 수정 Android 소스, 공식 APK에서 추출한 자산과 네이티브 페이로드가 포함됩니다. 원본 Gradle 설정은 `android/app/build.upstream.gradle`에 보관했습니다. APK의 공식 `assets/`와 `lib/`는 한국어 사전을 추가하는 것 외에 변경하지 않습니다. 게임 지원 목록과 키트·셰이더·호스트 호환성 값도 공식 BuildConfig에서 유지합니다. 버전 이름은 키트와 같은 `0.2.0`입니다.

## 서명

한글 2 공개 인증서 SHA-256:

```text
bd4fe96ecfd47926d79fe5adad33b012c297ea8e68190fc8a62b842a02f5d528
```

향후 업데이트는 이 인증서에 대응하는 **한글 2 비밀키**로 서명해야 합니다. 새 키로 다시 서명하면 한글 2에도 업데이트 설치할 수 없습니다. 비밀키와 비밀번호는 공개 저장소·소스 ZIP·APK에 넣지 않습니다.

```sh
zipalign -P 16 -f 4 dist/PeanutsNative_0.2.0_KO2_v2_unsigned.apk dist/aligned.apk
apksigner sign --ks /private/peanuts-ko2-release.p12 --ks-key-alias peanuts-ko2 --out dist/PeanutsNative_0.2.0_KO2_v2.apk dist/aligned.apk
apksigner verify --verbose --print-certs dist/PeanutsNative_0.2.0_KO2_v2.apk
```

서명 도구의 비공개 입력으로 비밀번호를 입력하세요. 공개 릴리스에는 정식 이름의 서명 APK와 대응 소스·새 해시만 올립니다. CI는 미서명 후보를 Actions 아티팩트로만 보관하며 공개 릴리스를 자동으로 덮어쓰지 않습니다.

## 번역과 검사

한국어 사전 8,069개와 표시 단계의 번역을 사용합니다. 입력창, 저장된 설정 키와 내부 파일 형식은 유지합니다. 번역된 제목의 원문 정보를 보존해 메뉴 이동을 처리합니다. 게임 내용은 번역하지 않습니다.

UI·업데이트 자동 검사, 공식 페이로드 비교, 앱 ID·버전·앱 이름, 서명 및 16KB ZIP 정렬을 검사합니다. 기존 앱의 업데이트 검사기가 KO2 APK를 선택하지 않는지도 검사합니다. PC 검사는 실제 기기 검사를 대체하지 않습니다. 실제 설치·데이터 이전·컨트롤러·게임 플레이는 `NOT_RUN`입니다.
