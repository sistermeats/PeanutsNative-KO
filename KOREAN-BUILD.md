# 한글 2 · 0.2.3 v2 빌드

공식 v0.2.3-1 (cd676cc6d68df43675f784ad2942ad8f6ce42a57) 기반입니다. 앱 ID는 dev.nxnative.android.peanutsko2, 버전 코드는 20302입니다. 한국어판은 UI, 업데이트, 데이터 이전, 셰이더 복구 및 프레임 보간을 수정했습니다.

릴리스 소스 ZIP의 source 폴더에 수정한 코드와 공식 패키지의 런타임 파일이 들어 있습니다. 개인 서명키는 포함하지 않습니다. Linux에서 JDK 17, Android SDK 36, Build Tools 36.0.0, NDK 27.2.12479018, CMake 3.22.1, Python 3 및 ANDROID_HOME을 준비하세요. 한국어 저장소 v0.2.3.2의 bash tools/build.sh 명령으로 대응 소스와 원본 APK를 받아 검증하고 빌드할 수 있습니다.

직접 수정하려면 한국어 저장소 루트에서 아래 명령을 사용하세요. source는 압축을 푼 폴더입니다.

~~~sh
bash tools/host.sh "$PWD/source" "$PWD/host-build"
cd source/app
bash gradlew assembleRelease testReleaseUnitTest
~~~

한국어 사전은 app/src/main/assets/korean-ui.json에 있습니다. FI의 GLSL과 생성 도구는 fi016에 있습니다. tools/prepare_korean.py와 ko4.patch는 이전 버전용입니다. 새 버전에는 적용하지 마세요. 직접 빌드한 APK는 개인 키로 서명해야 하며 배포판과 서명이 다르면 덮어 설치할 수 없습니다.
