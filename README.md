# Peanuts Native 한글판

Peanuts Native의 비공식 한국어 UI 빌드입니다. 공식 버전의 실행 라이브러리와 게임 지원 정보를 유지합니다.

## 0.2.0 배포 후보

공식 `v0.2.0-1` 기반 한글판 `0.2.0.1`을 준비했습니다. 새 컨트롤러 초기 설정, 터치 배치 편집, 유리 테마, 게임 검색 및 빌드 키트 안내를 번역했습니다.

현재 **기존 한글판 서명키 대기 중**입니다. 미서명 APK는 설치할 수 없으며, 정식 자동 업데이트로 공개하지 않습니다. 기존 앱은 삭제하지 마세요. 실제 기기 설치와 게임 플레이는 아직 확인하지 않았습니다.

번역 소스는 `localization/`, 버전 고정 빌드 및 검사는 `tools/`에 있습니다. [빌드 방법](KOREAN-BUILD.md) · [빌드 및 검사 기록](https://github.com/sistermeats/PeanutsNative-KO/actions/workflows/korean-0.2.yml)

## 설치

[최신 한글판 다운로드](https://github.com/sistermeats/PeanutsNative-KO/releases/latest)

- 기존 한글판은 삭제하지 말고 APK를 열어 업데이트 설치하세요.
- 앱 이름은 **Peanuts Native 한글**이며, 공식 영문판과 함께 설치할 수 있습니다.
- 최초에는 APK를 직접 설치하고, 이후에는 **설정 → 앱 → 한글판 업데이트 확인**을 이용하세요.
- 빌드 자료를 처음 받을 때는 **설정 → 앱 → 빌드 키트 → 빌드 키트 다운로드**를 허용하세요.

## 한글판 업데이트

앱은 이 저장소의 한글 APK만 확인합니다. SHA-256과 설치 대상 앱 ID·서명을 검사한 뒤 Android의 설치 확인을 표시합니다.

공식 빌드 키트 버전과 한글판 수정 번호는 분리합니다. 0.2.0 후보의 Android 버전 이름은 `0.2.0`, 한글판 릴리스 태그는 `v0.2.0.1`입니다.
앞으로 새 한글 APK가 이 저장소에 공개되면 앱에서 확인하고 받을 수 있습니다.

## 소스와 검사

각 릴리스에 APK, 해당 수정 소스 ZIP, SHA-256 및 검사 결과를 함께 제공합니다. 소스 ZIP의 `KOREAN-BUILD.md`에 빌드 방법과 변경 범위를 기록했습니다.

0.1.11 한글판은 UI·빌드 키트·업데이트 정책 검사 20개를 통과했습니다. 실제 기기 설치와 게임 플레이 검사는 별도로 진행해야 합니다.

## 원본과 고지

[공식 Peanuts Native](https://github.com/igawa6/peanuts-native) · [공식 0.2.0](https://github.com/igawa6/peanuts-native/releases/tag/v0.2.0-1)

공식 코드와 각 구성요소의 라이선스는 소스 ZIP의 `LICENSE`, `android/NOTICE.md` 및 구성요소별 고지를 따릅니다. GPL-3.0-or-later 구성요소가 포함된 APK의 대응 소스를 함께 제공합니다.
