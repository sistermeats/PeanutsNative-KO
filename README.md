# Peanuts Native 한글판

Peanuts Native의 비공식 한국어 UI 빌드입니다. 공식 실행 라이브러리와 게임 지원 정보를 유지합니다.

## Peanuts Native 한글 2 — 별도 설치판

공식 `v0.2.0-1` 기반, 한글판 수정 번호 `0.2.0.2`입니다. 기존 한글판의 서명키가 유실되어 새 앱 ID와 새 서명을 사용합니다. **기존 앱을 삭제하지 않고 함께 설치합니다.** 기존 한글판에 덮어 설치하는 업데이트가 아닙니다.

- [별도 설치판 APK](https://github.com/sistermeats/PeanutsNative-KO/releases/download/v0.2.0.2/PeanutsNative_0.2.0_KO2_v2.apk)
- [배포 파일·대응 소스·검사 결과](https://github.com/sistermeats/PeanutsNative-KO/releases/tag/v0.2.0.2)
- [세이브·빌드 이전 안내](MIGRATION-KO.md)
- [빌드 및 서명 방법](KOREAN-BUILD.md)

앱 이름은 **Peanuts Native 한글 2**, 앱 ID는 `dev.nxnative.android.peanutsko2`입니다. 기존 **Peanuts Native 한글** 및 공식 영문판과 함께 설치할 수 있습니다. 별도 앱이므로 기존 세이브·설정·접근 권한은 자동으로 이전되지 않습니다.

새 컨트롤러 초기 설정, 터치 배치 편집, 테마, 게임 검색 및 빌드 키트 안내를 포함한 한국어 사전 8,069개를 제공합니다. 외부 콘텐츠·일부 동적 진단 문구는 영어로 표시될 수 있습니다.

## 설치와 이후 업데이트

처음에는 위 APK를 직접 설치하세요. 다음 별도 설치판 업데이트는 **설정 → 앱 → 한글판 업데이트 확인**에서 받을 수 있습니다. 앱은 `KO2` 이름의 APK만 선택하고 SHA-256, 앱 ID와 서명을 검사한 뒤 Android 설치 확인을 표시합니다.

기존 한글판은 이 별도 설치판을 자동 업데이트로 선택하지 않습니다. 예전 한글판이 필요하면 [0.1.11 배포](https://github.com/sistermeats/PeanutsNative-KO/releases/tag/v0.1.11.1)를 이용하세요. 서명 대기 상태였던 `v0.2.0.1` 후보는 별도 기록으로 남기며 배포하지 않습니다.

빌드 자료를 처음 받을 때는 **설정 → 앱 → 빌드 키트 → 빌드 키트 다운로드**를 허용하세요. Android 버전 이름은 공식 키트와 같은 `0.2.0`이고 한글판 수정 번호만 `0.2.0.2`로 구분합니다.

## 검사와 소스

각 릴리스에 APK, 해당 전체 수정 소스 ZIP, SHA-256과 검사 결과를 제공합니다. UI·업데이트 자동 검사 21개를 통과했고, 공식 자산·라이브러리 432개의 일치와 이전 앱의 KO2 업데이트 제외를 확인했습니다. 실제 기기 설치·데이터 이전·컨트롤러·게임 플레이는 `NOT_RUN`입니다.

[공식 Peanuts Native](https://github.com/igawa6/peanuts-native) · [공식 0.2.0](https://github.com/igawa6/peanuts-native/releases/tag/v0.2.0-1)

코드와 각 구성요소의 라이선스는 소스 ZIP의 `LICENSE`, `android/NOTICE.md` 및 구성요소별 고지를 따릅니다. GPL-3.0-or-later 구성요소가 포함된 APK의 대응 소스를 함께 제공합니다. 게임·펌웨어·사용자 키·서명 비밀키는 배포하지 않습니다.
