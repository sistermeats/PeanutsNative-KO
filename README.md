# Peanuts Native 한글판

Peanuts Native의 비공식 한국어 UI 빌드입니다. 공식 실행 라이브러리와 게임 지원 정보를 유지합니다.

## Peanuts Native 한글 2 — 별도 설치판

공식 `v0.2.0-1` 기반, 한글판 수정 번호 `0.2.0.3`입니다. 기존 한글판의 서명키가 유실되어 새 앱 ID와 새 서명을 사용합니다. **기존 앱을 삭제하지 않고 함께 설치합니다.** 기존 한글판에 덮어 설치하는 업데이트가 아닙니다.

- [별도 설치판 APK](https://github.com/sistermeats/PeanutsNative-KO/releases/download/v0.2.0.3/PeanutsNative_0.2.0_KO2_v3.apk)
- [배포 파일·대응 소스·검사 결과](https://github.com/sistermeats/PeanutsNative-KO/releases/tag/v0.2.0.3)
- [세이브·빌드 이전 안내](MIGRATION-KO.md)
- [빌드 및 서명 방법](KOREAN-BUILD.md)

앱 이름은 **Peanuts Native 한글 2**, 앱 ID는 `dev.nxnative.android.peanutsko2`입니다. 기존 **Peanuts Native 한글** 및 공식 영문판과 함께 설치할 수 있습니다. 별도 앱이므로 기존 세이브·설정·접근 권한은 자동으로 이전되지 않습니다.

새 컨트롤러 초기 설정, 터치 배치 편집, 테마, 게임 검색 및 빌드 키트 안내를 포함한 한국어 사전 8,070개를 제공합니다. 외부 콘텐츠·일부 동적 진단 문구는 영어로 표시될 수 있습니다.

## 세이브·빌드 통합 이전

**설정 → 라이브러리 → 세이브·빌드 한 번에 옮기기**에서 다음을 사용할 수 있습니다.

- **전체 내보내기**: 앱의 세이브·빌드 팩을 ZIP 하나로 저장합니다. 등록 게임의 별도 저장 위치도 함께 확인합니다.
- **묶음 파일 한 번에 불러오기**: 파일별 SHA-256 검증과 빌드 구조 검사 후 복원합니다. 같은 대상 폴더가 이미 있으면 덮어쓰지 않고 건너뜁니다.
- 기존 한글판은 Android의 앱 폴더 접근 제한 때문에 PC USB 도구로 한 번 묶어야 합니다. [Windows 도구](https://github.com/sistermeats/PeanutsNative-KO/releases/download/v0.2.0.3/Peanuts-Legacy-Backup-Windows.zip) · [이전 순서](MIGRATION-KO.md)

게임 원본·NSP/XCI/NUP·키·펌웨어·드라이버·앱 설정은 포함하지 않습니다. 게임 폴더 접근 권한은 새 앱에서 지정해야 합니다. 빌드의 버전 호환 검사는 그대로 유지합니다. 개인 세이브와 게임에서 생성된 빌드가 든 이전 ZIP을 공개 배포하지 마세요.

## 설치와 이후 업데이트

처음에는 위 APK를 직접 설치하세요. 다음 별도 설치판 업데이트는 **설정 → 앱 → 한글판 업데이트 확인**에서 받을 수 있습니다. 앱은 `KO2` 이름의 APK만 선택하고 SHA-256, 앱 ID와 서명을 검사한 뒤 Android 설치 확인을 표시합니다.

기존 한글판은 이 별도 설치판을 자동 업데이트로 선택하지 않습니다. 예전 한글판이 필요하면 [0.1.11 배포](https://github.com/sistermeats/PeanutsNative-KO/releases/tag/v0.1.11.1)를 이용하세요. 서명 대기 상태였던 `v0.2.0.1` 후보는 별도 기록으로 남기며 배포하지 않습니다.

빌드 자료를 처음 받을 때는 **설정 → 앱 → 빌드 키트 → 빌드 키트 다운로드**를 허용하세요. Android 버전 이름은 공식 키트와 같은 `0.2.0`이고 한글판 수정 번호만 `0.2.0.3`로 구분합니다.

## 검사와 소스

각 릴리스에 APK, 해당 전체 수정 소스 ZIP, SHA-256과 검사 결과를 제공합니다. UI·업데이트 자동 검사 34개를 통과했고, 공식 자산·라이브러리 434개의 일치와 이전 앱의 KO2 업데이트 제외를 확인했습니다. AYN Odin3에서 한글 2의 업데이트 설치·데이터 보존·앱 화면의 통합 복원을 확인했습니다. 세이브 4개와 빌드 2개, 96개 파일이 백업·이전 앱과 일치했습니다. 컨트롤러·게임 플레이는 `NOT_RUN`입니다.

[공식 Peanuts Native](https://github.com/igawa6/peanuts-native) · [공식 0.2.0](https://github.com/igawa6/peanuts-native/releases/tag/v0.2.0-1)

코드와 각 구성요소의 라이선스는 소스 ZIP의 `LICENSE`, `android/NOTICE.md` 및 구성요소별 고지를 따릅니다. GPL-3.0-or-later 구성요소가 포함된 APK의 대응 소스를 함께 제공합니다. 게임·펌웨어·사용자 키·서명 비밀키는 배포하지 않습니다.
