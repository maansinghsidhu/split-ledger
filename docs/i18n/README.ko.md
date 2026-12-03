# SplitLedger (스플릿레저)

> **영수증을 찍고, 항목을 탭해 나누고, 예산을 관리하세요 — 광고도 계정도 없이 100% 오프라인으로.**

> **언어:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | **한국어** | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-SplitLedger_(Play_Flavor)-0052FF?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.splitledger)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-0E7C5B?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.splitledger/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-121417?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.splitledger)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-4E5560?logo=github&logoColor=white)](../../../../releases)
[![License: Apache-2.0](https://img.shields.io/badge/License-Apache_2.0-B45309)](../../LICENSE)

**패키지 ID:** `io.appfactory.splitledger` · **버전:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **기술 스택:** Kotlin, Jetpack Compose, Material 3, Room, DataStore, CameraX, Glance Widgets

---

## 스위스 유틸리티 시각 정체성

SplitLedger는 **Swiss Utility & Receipt-Tape Precision** 디자인 시스템([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md))과 높은 가독성의 표 형식을 결합했습니다.

| 라이트 모드 — 감열 영수증 아이보리 | 다크 모드 — 그래파이트 장부 테이프 | 탭하여 선택 영수증 캔버스 |
| :--- | :--- | :--- |
| 표백하지 않은 따뜻한 영수증 종이(`#FAF9F5`)에 선명한 흰색 장부 카드(`#FFFFFF`), `1dp` 구분선(`#DDD9CE`), 카본 잉크(`#121417`). | 깊은 카본 그래파이트(`#121417`) 배경에 슬레이트 장부 표면(`#1A1D22`)과 따뜻한 아이보리 잉크(`#F5F4EE`). | 커스텀 Compose `Canvas` `8dp` 톱니 모양 영수증 테이프 테두리, 정규화된 OCR 바운딩 박스, 일렉트릭 코발트(`#0052FF` / `#6B9EFF`) 선택 링 및 방향성 시맨틱 배지(`+` / `→` / `✓` / `!`). |

- **타이포그래피 페어링**: 제목과 장부 라벨에는 **IBM Plex Sans**를, 모든 금액, 세금/팁 항목, 환율 및 잔액 변동에는 고정폭 숫자(`tnum`) **JetBrains Mono**를 적용했습니다.
- **Material You 다이나믹 팔레트**: 기본적으로 SplitLedger의 Swiss Utility 팔레트를 사용하며, 설정에서 Android 12+ 배경화면 기반 색상을 선택적으로 켤 수 있습니다.
- **촉각 마이크로 인터랙션**: 품목을 선택할 때 정교한 `TextHandleMove` 햅틱을 제공하고, 잔액을 정산하거나 PNG 분할 카드를 내보낼 때 `LongPress` 기계식 스탬프 진동을 전달합니다.

---

## 네이티브 Android 슈퍼파워

- **Android 공유 시트 대상 (`ACTION_SEND`)**: 카메라 롤, 채팅 앱 또는 파일 관리자에서 영수증 이미지(`image/*`)나 PDF 영수증(`application/pdf`)을 SplitLedger의 분할 화면으로 직접 공유할 수 있습니다.
- **크기 조절 가능한 Jetpack Glance 홈 화면 위젯 (`SplitLedgerWidget`)**: 현재 그룹의 순 잔액, 미정산 이체 건수, 월간 예산 추이를 표시하며 원탭 **영수증 스캔** 및 **+ 지출 추가** 실행 버튼을 제공합니다.
- **정적 앱 바로가기 (`shortcuts.xml`)**: 런처 아이콘을 길게 눌러 **영수증 스캔**, **지출 추가** 또는 **정산하기**로 즉시 이동할 수 있습니다.

---

## 무료 vs. Pro Vision 기능

SplitLedger는 결제가 비활성화된 2티어 아키텍처(`EntitlementRepository`를 통한 `AppTier.FREE` / `AppTier.PRO`, `BuildConfig.BILLING_ENABLED = false`)를 제공합니다. **설정**에서 언제든지 **무료**와 **Pro 미리보기**를 전환하여 모든 워크플로를 로컬에서 테스트할 수 있습니다.

| 기능 | 무료 (무제한) | Pro Vision (기기 내 처리) |
| :--- | :---: | :---: |
| 무제한 오프라인 그룹 및 개인 지출 (일일 제한 없음, 광고 없음) | 지원 | 지원 |
| 최소 이체 부채 간소화 및 원탭 **정산** 스탬프 | 지원 | 지원 |
| 균등, 금액 지정, 비율(%) 및 지분 분할 모드 | 지원 | 지원 |
| 세금, 봉사료 및 팁 비례 배분 (최대 잔여법 반올림) | 지원 | 지원 |
| 수동 영수증 사진 첨부 + 실제 같은 데모 영수증 4종 | 지원 | 지원 |
| 월간 카테고리 예산 막대 (`외식`, `식료품`, `교통`, `여행`, `주거`, `세무 공제`) | 지원 | 지원 |
| PNG 분할 카드, Markdown 표, CSV 스프레드시트 및 로컬 JSON 백업 내보내기 | 지원 | 지원 |
| 원탭 기기 내 품목별 영수증 OCR (`play`는 ML Kit v2 / `foss`는 행 분할 분석) | — | 지원 |
| 실시간 비례 세금/팁이 반영되는 인터랙티브 **탭하여 선택** 비주얼 영수증 오버레이 | — | 지원 |
| 기기 내 가맹점명 정리 및 세금 공제 가능 항목 자동 분류 | — | 지원 |
| 다중 영수증 일괄 여행 및 세무 스캐너 대기열 | — | 지원 |
| 로컬 사용자 지정 재정의가 가능한 32개 통화 오프라인 환율표 | — | 지원 |
| 인쇄 가능한 다중 페이지 세무 및 여행 PDF + CSV 통합 번들 내보내기 | — | 지원 |

---

## 개인정보 보호 매트릭스 (`foss` vs `play`)

SplitLedger는 [`app/build.gradle.kts`](../../app/build.gradle.kts)의 `distribution` 플레이버 차원에서 배포별 종속성을 깔끔하게 분리합니다.

| 항목 | `foss` 플레이버 (F-Droid / IzzyOnDroid / GitHub) | `play` 플레이버 (Google Play) |
| :--- | :--- | :--- |
| **`INTERNET` 권한** | **없음** — 매니페스트에 `INTERNET` 권한이 없어 구조적으로 오프라인 보장 | 선택적 동기화를 위해 `app/src/play/AndroidManifest.xml`에만 선언 |
| **계정 및 로그인** | **오프라인 FOSS 모드** (`FossLocalAccountRepository`) — 로컬 표시 이름만 사용 | 설정 내 선택적 **Credential Manager + Google ID + Firebase Auth** (미구성 시 로컬 미리보기로 자동 폴백) |
| **클라우드 동기화** | 로컬 JSON 백업 및 복원만 지원 (`FossCloudLedgerSyncRepository`) | 선택적 온디맨드 **Cloud Firestore** 스냅샷 동기화 (`PlayCloudLedgerSyncRepository`) — 백그라운드 원격 측정 없음 |
| **온디바이스 OCR 엔진** | **FOSS 로컬 행 OCR** (`FossReceiptOcrEngine` — 순수 Kotlin 흑백 임계값 및 행 투영) | **Google ML Kit Text Recognition v2** (`PlayReceiptOcrEngine` — 내장 온디바이스 추론) |
| **광고 및 분석** | **광고 없음, 분석 없음, 크래시 추적 없음** | **광고 없음, 분석 없음, 크래시 추적 없음** |
| **재현 가능 빌드 플래그** | `dependenciesInfo { includeInApk = false; includeInBundle = false }` | Play App Signing 호환 AAB |

---

## 소스에서 빌드하기

**JDK 17**과 **Android SDK 35**(`compileSdk = 35`, `minSdk = 26`)가 필요합니다.

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

재현 가능한 오픈소스 릴리스 APK를 빌드하려면 다음을 실행하세요.

```bash
./gradlew assembleFossRelease
```

---

## GitHub 검색 토픽

유기적 검색 노출을 위한 권장 저장소 토픽:

`android` `kotlin` `jetpack-compose` `material-3` `fdroid` `open-source` `offline-first` `privacy` `receipt-scanner` `bill-splitter` `expense-tracker` `glance-widget`

---

## 라이선스

[Apache License, Version 2.0](../../LICENSE)에 따라 라이선스가 부여됩니다.
