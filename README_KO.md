<p align="center"><img src="docs/images/banner.svg" alt="SignalKit — 허용한 문자와 앱 알림을 정리된 기록으로" width="100%"></p>

<p align="center"><a href="README.md">English</a> · <b>한국어</b></p>

<p align="center">
  <a href="https://github.com/codeByWooChan/signalkit-app/actions/workflows/ci.yml"><img alt="CI" src="https://github.com/codeByWooChan/signalkit-app/actions/workflows/ci.yml/badge.svg?branch=main"></a>
  <img alt="Kotlin 2.4" src="https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white">
  <img alt="Android 8.0+ (minSdk 26)" src="https://img.shields.io/badge/Android-8.0%2B%20(minSdk%2026)-3DDC84?logo=android&logoColor=white">
  <img alt="Jetpack Compose Material 3" src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white">
  <img alt="Gradle 9.6" src="https://img.shields.io/badge/Gradle-9.6-02303A?logo=gradle&logoColor=white">
  <img alt="Version 0.6.2" src="https://img.shields.io/badge/version-0.6.2-2563EB">
</p>

**SignalKit** 은 **내가 고른** 문자와 앱 알림을 정리된 기록으로 바꿔 주는 Android 앱입니다.
- 카드 승인, 은행 입출금, 간편결제, 택배, 정기결제 알림을 다룹니다.
- 어떤 번호와 앱을 볼지는 직접 정하고, 간단한 규칙으로 금액·잔액·운송장 번호를 뽑아 휴대폰 안에만 저장합니다.

[SignalKit SDK](https://github.com/codeByWooChan/signalkit-sdk) 의 **참조 애플리케이션**이기도 합니다. 수집·개인정보 보호·규칙 기능은 모두 SDK 에서 옵니다.

> 상태: 개인 프로젝트, 버전 0.6.2, 한국어 UI. Google Play 에는 없고 소스에서 빌드합니다. Apache-2.0 라이선스입니다.

<table><tr><td align="center" width="33%"><img src="docs/screenshots/dashboard.webp" width="240" alt="대시보드: 수집 상태, 오늘 건수, 최근 이벤트"><br><sub>대시보드 — 수집 상태와 오늘 건수</sub></td><td align="center" width="33%"><img src="docs/screenshots/events.webp" width="240" alt="종류별 아이콘과 추출 금액이 보이는 카드·은행·간편결제·택배 이벤트 목록"><br><sub>이벤트 — 수집된 내용과 추출값</sub></td><td align="center" width="33%"><img src="docs/screenshots/rule-tester-result.webp" width="240" alt="규칙 테스트: 개인정보 검사, 일치한 조건, 추출값"><br><sub>규칙 테스트 — 왜 일치하는지</sub></td></tr></table>
<p align="center"><sub>실제 Compose 화면을 가상 데이터로 렌더링했습니다. 더 많은 화면은 <a href="docs/GALLERY.md">갤러리</a>에 있습니다.</sub></p>

## 주요 기능
- **허용한 것만 수집**
  - 등록한 번호의 문자와 고른 앱의 알림만 받습니다.
  - 채팅(RCS) 문자도 메시지 앱 알림으로 받을 수 있습니다.
- **코드 없는 규칙**
  - 간편 편집기에서 키워드로 만들거나, 고급 모드에서 AND/OR/NOT 조건과 정규식을 씁니다.
  - 카드·은행·간편결제·택배·증권·구독 템플릿 8종이 있습니다.
- **규칙 테스트:** 문장을 붙여 넣으면 저장하기 전에 개인정보 검사 단계, 일치한 규칙, 추출값을 보여 줍니다.
- **과거 문자:** 기존 SMS·MMS 를 미리보기한 뒤 가져옵니다. 중복은 자동으로 건너뜁니다.
- **검색과 통계:** 기간·출처·규칙·앱·번호·금액 범위로 찾고, 일별 추이를 봅니다.
- **진단:** 메시지가 왜 저장됐는지 또는 안 됐는지, 리스너 연결 이력, 플랫폼 제약을 확인합니다.
- **개인정보 우선**
  - 인터넷 권한과 분석 SDK 가 없습니다.
  - OTP·비밀번호는 제외하고, 본문은 기본적으로 저장하지 않습니다.
  - 화면 캡처는 기본 차단입니다.

## 화면별 기능
| 화면 | 할 수 있는 일 |
|---|---|
| **홈** | 수집 상태 배지, 수신·저장 건수(실패 강조), 최근 이벤트, 7/30일 추이, 시작하기 체크리스트 |
| **이벤트** | 종류별 아이콘(카드·취소·입금·출금·결제·택배·구독), 가맹점·금액·앱·번호 검색, 기간 칩, 필터(출처·규칙·필드 범위) |
| **이벤트 상세** | 추출값, 출처, 시각, 수집 경로, 일치한 규칙 버전, 삭제 |
| **규칙** | 켜기/끄기, 복제, 테스트, 삭제, 템플릿, 간편·고급 편집기와 버전 기록, 앱은 이름·아이콘으로 표시 |
| **규칙 테스트** | 임의 문장을 규칙에 적용해 검사 단계와 추출값 확인(저장 안 함) |
| **가져오기** | 문자함에서 금융 발신번호 찾기(건수만), 5단계 과거 문자 가져오기(미리보기 포함) |
| **설정** | 수집 스위치, 허용 번호·앱, 권한, 백그라운드 상태, 개인정보, 데이터 관리 |
| **진단** | 결과별 건수, 기능별 지원 상태, 리스너 이력, 최근 처리 로그(내용 없음) |

<table><tr>
<td align="center" width="33%"><img src="docs/screenshots/event-detail.webp" width="240" alt="금액·할부·누적금액이 추출된 이벤트 상세"><br><sub>이벤트 상세</sub></td>
<td align="center" width="33%"><img src="docs/screenshots/rule-editor.webp" width="240" alt="간편 모드 규칙 편집: 앱 이름·아이콘으로 보이는 수집 대상과 키워드"><br><sub>규칙 편집</sub></td>
<td align="center" width="33%"><img src="docs/screenshots/diagnostics.webp" width="240" alt="결과별 건수와 기능 지원 상태를 보여 주는 진단"><br><sub>진단</sub></td>
</tr></table>

## 라이트 · 다크 모드
두 테마는 같은 배치와 같은 종류별 색을 쓰며, 대비를 테마별로 맞췄습니다.

<table>
  <tr><th></th><th>라이트</th><th>다크</th></tr>
  <tr><td><b>대시보드</b></td><td><img src="docs/screenshots/dashboard.webp" width="200" alt="라이트 테마 대시보드"></td><td><img src="docs/screenshots/dashboard-dark.webp" width="200" alt="다크 테마 대시보드"></td></tr>
  <tr><td><b>이벤트</b></td><td><img src="docs/screenshots/events.webp" width="200" alt="라이트 테마 이벤트 목록"></td><td><img src="docs/screenshots/events-dark.webp" width="200" alt="다크 테마 이벤트 목록"></td></tr>
</table>

## 설치 및 빌드
요구사항: JDK 17, Android SDK Platform 37.1, Android 8.0 이상 단말.

SignalKit SDK(`io.github.codebywoochan:signalkit:0.1.0`)는 다른 의존성과 마찬가지로 Maven Central 에서 내려받습니다.

```bash
git clone https://github.com/codeByWooChan/signalkit-app.git
cd signalkit-app
./gradlew :app:assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:installDebug           # USB-connected device
./gradlew :app:testDebugUnitTest      # unit tests + screenshot rendering
```

로컬 디버그 키로 서명됩니다. 같은 키로 업데이트하면 데이터가 유지되고, 앱을 삭제하면 데이터도 삭제됩니다.

## 초기 설정
홈 화면의 **시작하기** 체크리스트가 순서대로 안내합니다.
1. **알림 접근:** 설정 → 알림 접근 → SignalKit 허용. 막혀 있으면 *앱 정보 → ⋮ → 제한된 설정 허용* 을 먼저 합니다(사이드로드 앱, Android 13+).
2. **문자 권한:** 문자 수신 허용. 없어도 앱 알림 수집은 됩니다.
3. **수집 대상:** 문자 발신번호를 추가하고(은행·카드 프리셋 제공), 알림을 받을 앱을 고릅니다.
4. **규칙:** 템플릿을 추가하거나 키워드로 만들고, 규칙 테스트로 확인합니다.
5. **백그라운드:** 배터리 최적화 예외를 허용합니다. 삼성은 절전 예외 앱에도 추가합니다.
6. **수집**을 켭니다.

## SMS 및 PUSH 수집
- 일반 SMS 는 허용한 번호에서 실시간으로 받습니다.
- 알림은 허용한 앱에서 받습니다. 리스너가 다시 연결되면 알림창에 남은 알림을 복구합니다.
- 채팅(RCS) 문자는 앱에 SMS 로 오지 않습니다. *설정 → 수집 → 메시지 앱 알림 수집* 을 켜면 메시지 앱 알림에서 받습니다.

## 규칙 생성 및 관리
규칙은 세 부분으로 이뤄집니다.
- **수집 대상:** 문자·앱. 특정 번호·앱으로 좁힐 수 있습니다.
- **조건:** 포함·제외 키워드, 또는 고급 모드의 AND/OR/NOT 트리와 정규식
- **추출 필드:** 금액·잔액·할부·운송장 번호 등

규칙을 고치면 새 버전이 되고, 이벤트는 어떤 버전에 일치했는지 기억합니다. 조건도 없고 대상도 지정하지 않은 규칙은 저장할 수 없습니다.

## 규칙 테스트
**규칙 → 규칙 테스트**에서 문장을 문자 또는 알림으로 넣고 테스트합니다. 다음을 보여 줍니다.
- 검사 단계: 수집 켜짐, 허용 출처, 민감정보 없음
- 일치한 규칙과 추출값

아무것도 저장하지 않습니다.

## 과거 문자 가져오기
- **발신번호 찾기:** 번호별 건수를 세어 거래 알림처럼 보이는 번호를 추천합니다. 개인 휴대전화 번호의 본문은 읽지 않습니다.
- **가져오기**
  - 대상 번호·규칙 → 기간 → 미리보기 → 가져오기 순서로 진행합니다.
  - 마지막으로 완료한 지점부터 이어 가고, 중복은 건너뜁니다.
  - 데이터 관리의 "저장한 날짜" 기준 삭제로 가져오기를 되돌릴 수 있습니다.

## 통계 및 진단
홈에서 오늘 건수와 7/30일 추이를 봅니다. **상세 상태**에서는 다음을 확인합니다.
- 저장·중복·규칙 불일치·민감정보·실패 건수
- 기능별 지원 상태(SMS·MMS·RCS·알림 복구·백그라운드)
- 리스너 연결 이력

## 개인정보 보호 정책
- **기기 안에서만:** 인터넷 권한·분석·광고 SDK·계정이 없습니다.
- **허용한 출처만** 처리하고, 나머지는 규칙 실행 전에 무시합니다.
- 키워드로 알아본 **민감 문자**(OTP·인증번호·비밀번호·직접 추가한 키워드)는 저장하지 않습니다. 키워드 방식이라 모든 형식을 잡지는 못하므로 규칙 테스트로 확인하세요.
- **본문은 기본적으로 저장하지 않고** 메타데이터와 규칙이 추출한 값(금액·가맹점 이름 등 본문의 일부)만 남깁니다. 선택 시 숫자를 가린 본문만 저장합니다.
- **화면 캡처는 기본 차단**입니다. 설정 → 개인정보에서 허용할 수 있고, 켜도 최근 앱 미리보기는 가려집니다.
- 앱 데이터는 Android 클라우드 백업과 기기 간 이전에서 제외됩니다(`data_extraction_rules.xml`). DB 자체는 암호화하지 않고 Android 앱 격리(샌드박스)에 의존합니다.
- 보안 문제는 비공개로 알려 주세요: [SECURITY.md](SECURITY.md)

## 기술 스택
Kotlin 2.4 · Jetpack Compose(Material 3) · Coroutines/Flow · Room·Paging(SDK 경유) · SignalKit SDK · AGP 9.5 · Gradle 9.6 · Robolectric(단위 테스트·스크린샷 렌더링). DI 프레임워크와 네트워크 라이브러리는 없습니다.

## 아키텍처
```mermaid
flowchart LR
  subgraph App["SignalKit 앱 (이 저장소)"]
    UI["Compose 화면<br/>홈 · 이벤트 · 규칙 · 가져오기 · 설정"]
    P["앱 프리셋<br/>발신번호 · 규칙 템플릿"]
  end
  subgraph SDK["SignalKit SDK"]
    C["collector<br/>SMS · 알림 · 과거 문자"]
    G["개인정보 검사"]
    R["규칙 엔진"]
    S["저장소 (Room)"]
  end
  C --> G --> S
  R --> S
  UI <--> S
  P --> UI
```
앱은 화면, 프리셋, 도메인 힌트(어떤 번호가 은행 알림처럼 보이는지 등)만 담당합니다. 수집·검사·규칙·저장은 SDK 코드입니다.

## SignalKit SDK
[SignalKit SDK](https://github.com/codeByWooChan/signalkit-sdk) 는 이 앱의 기반인 재사용 가능한 Android 라이브러리입니다.
- 모든 출처에 같은 개인정보 검사
- 형식 있는 필드 추출이 되는 사용자 정의 규칙
- 자체 DB 를 쓰는 앱을 위한 `MatchedSignalSink`
- Keystore HMAC 중복 키를 쓰는 선택적 Room 저장소
- 라이브러리가 권한을 추가하지 않음

| 저장소 | 역할 |
|---|---|
| [signalkit-sdk](https://github.com/codeByWooChan/signalkit-sdk) | 재사용 가능한 Android 라이브러리(collector·rules·storage) |
| signalkit-app (이 저장소) | 실사용 애플리케이션이자 SDK 참조 앱 |

## 지원 환경 및 제약사항
- Android 8.0(API 26) 이상. 삼성 갤럭시 Android 17 / One UI 9 에서 확인했습니다. UI 는 한국어입니다.
- 채팅(RCS)·장문 MMS 는 SMS 로 오지 않습니다. 메시지 앱 알림 수집으로는 알림에 보이는 만큼만 받습니다(문구가 줄어들 수 있고, 알림을 끈 대화방은 받을 수 없음).
- Android 15+ 는 일회용 코드가 든 알림을 알림 리스너에 가려서 전달합니다. Android 17 은 API 37 이상을 대상으로 하는 앱에 일회용 코드 문자를 3시간 동안 주지 않습니다(이 앱은 36 대상이며, WebOTP 형식 문자는 모든 앱에 적용). OTP 는 어차피 저장하지 않습니다.
- 리스너가 끊겨 있는 동안 지워진 알림은 복구할 수 없고, 강제 종료 후에는 앱을 다시 열 때까지 수집이 멈춥니다.
- 은행·카드사마다 문구가 다르므로 템플릿은 출발점입니다. 규칙 테스트로 확인하세요.

## 로드맵
- 영어 UI
- 추출값 내보내기(CSV)
- 실제 사용에서 필요가 확인된 기능

## 기여
[CONTRIBUTING.md](CONTRIBUTING.md) 를 보세요. 실제 문자·전화번호·계좌·카드 번호를 이슈·코드·스크린샷에 넣지 마세요. `DocsScreenshotTest` 의 가상 데이터를 사용합니다.

## 라이선스
Copyright 2026 codebywoochan. [Apache License 2.0](LICENSE) 으로 배포합니다.
