# Peanuts Native 0.2.0 한국어 UI 빌드

- 공식 기반: `v0.2.0-1`, 커밋 `24f42e1b109dde7fd6c86c4fa5b66fec12379739`
- Android 버전: `0.2.0` / `20001` (기존 한글판 `11101`보다 높음)
- 한글판 수정 번호: `0.2.0.1`
- 앱 ID: `dev.nxnative.android.peanutsko`
- 업데이트 저장소: `sistermeats/PeanutsNative-KO`

## 재현

Linux, JDK 17, Python 3.12, Android SDK 36과 Build Tools 36.0.0, Git, curl 및 unzip이 필요합니다. `ANDROID_HOME`을 SDK 경로로 지정하고 다음을 실행합니다.

```sh
bash tools/build.sh
```

공식 APK와 JADX 다운로드는 고정 SHA-256으로 검사합니다. 공식 소스 커밋도 검사합니다. 배포판의 BuildConfig를 추출해 게임 지원 목록, 키트 검증 공개키, 호스트·셰이더 호환성 값과 공식 버전 이름을 보존합니다. 패키지 ID, Android 버전 코드와 한글판 수정 번호만 바꿉니다.

GitHub 빌드에서 Maven Central의 요청 제한에 걸리지 않도록 Google이 운영하는 Central 미러를 우선 사용합니다. 의존성 버전과 공식 APK 페이로드는 동일하게 유지합니다.

`dist/`에 미서명 APK, 대응 소스 ZIP, 검증 결과와 해시 목록이 생성됩니다. ZIP에는 전체 공식 소스와 수정된 Android 소스가 포함됩니다. 원본 Gradle 설정은 `android/app/build.upstream.gradle`에 보관합니다. APK에 포함된 공식 네이티브 라이브러리와 키트 자료는 `tools/verify.py`에서 파일 목록과 내용이 모두 같은지 검사합니다. 게임 데이터, 키, 펌웨어와 서명 비밀키는 포함하지 않습니다.

이미 준비된 대응 소스 ZIP에서 다시 빌드할 때는 `android/app/`에서 `./gradlew assembleRelease testReleaseUnitTest`를 실행합니다. APK에 쓰인 네이티브 페이로드와 추출된 BuildConfig가 이미 들어 있습니다. `local.properties`에 자신의 SDK 경로를 지정할 수 있습니다.

## 번역 범위

기존 한국어 사전 7,542개를 계승하고 0.2.0의 컨트롤러 초기 설정, 터치 배치 편집, 테마, 새 설정, 게임 목록 및 키트 안내를 추가했습니다. Android 대화상자와 Canvas 글자도 표시 단계에서 번역합니다. 입력창, 저장된 설정 키 및 내부 파일 형식은 유지합니다. 번역된 설정 제목에는 원문 정보를 보존해 메뉴 이동을 처리합니다. 게임 내용은 번역하지 않습니다.

## 기존 한글판과 같은 키로 서명

기존 인증서 SHA-256:

```text
12455e16b47c4e53b81e6462a034b6a3375e4f3faa8d70da62bc75f0043372a2
```

이 인증서에 대응하는 이전 비밀키가 필요합니다. 공개 소스나 기존 APK에서 비밀키를 복원할 수 없습니다. 새 키로 서명한 APK는 기존 한글판에 업데이트 설치할 수 없습니다. 비밀키와 비밀번호를 저장소에 올리지 마세요.

```sh
zipalign -P 16 -f 4 dist/PeanutsNative_0.2.0_KO_v1_unsigned.apk dist/aligned.apk
apksigner sign --ks /path/to/previous-key.jks --out dist/PeanutsNative_0.2.0_KO_v1.apk dist/aligned.apk
apksigner verify --verbose --print-certs dist/PeanutsNative_0.2.0_KO_v1.apk
```

인증서 지문이 위 값과 일치하는지 확인하세요. 비밀번호는 apksigner의 비공개 입력으로 입력합니다. 공개 릴리스에는 서명된 정식 이름의 APK와 새 해시를 사용하고 미서명 파일은 제외합니다. 기존 앱은 삭제하지 마세요.

## 검사 한계

PC의 Robolectric UI·업데이트 검사와 공식 페이로드 비교는 실제 기기 검사를 대체하지 않습니다. 실제 기기의 설치, 기존 데이터 보존, 컨트롤러 및 게임 플레이는 아직 `NOT_RUN`입니다. 서명 대기 중에는 릴리스를 초안으로 유지하며 자동 업데이트에 노출하지 않습니다.
