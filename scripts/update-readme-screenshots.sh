#!/bin/sh
# README·GALLERY 스크린샷 갱신(공개 문서 전용 가상 데이터로 렌더링한 실제 Compose 화면).
# DocsScreenshotTest 가 가로 720px WebP 를 만들고, 이 스크립트가 docs/screenshots/ 로 복사한다.
set -e
cd "$(dirname "$0")/.."
./gradlew :app:testDebugUnitTest --tests '*DocsScreenshotTest*'
cp app/build/docs-screenshots/*.webp docs/screenshots/
ls -l docs/screenshots
