# SplitLedger — 개인정보 처리방침

**최종 업데이트:** 2026-12-02 · **패키지 ID:** `io.appfactory.splitledger`

> **언어:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | **한국어** | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 로컬 우선 장부 저장
지출 그룹, 멤버별 잔액, 정산 내역, 월간 카테고리 예산 및 사용자 지정 환율 재정의 설정은 기기 내 데이터베이스에 **100% 로컬로** 저장됩니다. SplitLedger는 강제 회원가입이나 계정 생성 없이 즉시 작동합니다.

## 2. 온디바이스 영수증 스캔 (`카메라`, `갤러리`, `PDF`)
SplitLedger로 촬영하거나 공유한 영수증 이미지와 PDF는 품목, 세금, 봉사료 및 팁을 추출하기 위해 **100% 기기 내에서** 처리됩니다. 영수증 사진은 OCR 처리를 위해 휴대폰 외부로 전송되지 않으며, 임시 공유 가져오기 또는 내보내기 캐시 파일은 **설정**에서 언제든지 삭제할 수 있습니다.

## 3. 광고 없음 및 추적 없음
SplitLedger는 두 에디션 모두에 **광고 SDK**, **행동 분석 도구**, **제3자 추적 라이브러리**를 일절 포함하지 않습니다.

## 4. 오픈소스 오프라인 모드 (`foss` 플레이버)
오픈소스 `foss` 빌드(F-Droid, IzzyOnDroid, GitHub Releases 배포)는 **`INTERNET` 권한을 전혀 선언하지 않습니다**. 모든 장부, 영수증 첨부 파일 및 JSON/CSV 백업은 로컬 기기 저장소에만 보관됩니다.

## 5. 선택적 클라우드 백업 및 계정 삭제 (`play` 플레이버)
계정 로그인은 전적으로 선택 사항입니다. Google Play 빌드에서 Google 또는 이메일/비밀번호로 로그인하기로 선택하면, SplitLedger는 회원님의 계정을 위해서만 전용 Firebase 테넌트(`split-ledger-ewli6`) 및 Firestore 데이터베이스(`split-ledger`)에 격리된 JSON 백업 스냅샷을 저장합니다. **설정**에서 언제든지 원탭으로 로그아웃하거나 로컬 오프라인 장부를 유지한 채 클라우드 계정과 백업을 영구 삭제할 수 있습니다.

## 6. 데이터 이동성 및 정보성 면책 고지
회원님은 항상 본인의 기록을 완전히 통제할 수 있습니다:
- **설정** 또는 **월간 예산 & 보관함**에서 전체 JSON 백업이나 CSV/PDF 지출 보고서를 직접 내보내세요.
- 휴대 가능한 JSON 백업 파일에서 언제든지 복원할 수 있습니다.
- 오프라인 환율은 여행별로 로컬에서 재정의할 수 있는 내장 추정치입니다. 내보낸 PDF 및 CSV 패킷은 정리용 기록이며 공식 세무 자문이 아닙니다. 결제 정산 전에 스캔된 영수증 합계를 항상 확인하시기 바랍니다.
