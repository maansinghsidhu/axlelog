# AxleLog — 개인정보 처리방침

**최종 업데이트:** 2026-12-03 · **패키지 ID:** `io.appfactory.axlelog`

> **언어:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | **한국어** | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 온디바이스 저장 및 진단 우선
차량, 주유 기록, 정비 내역, 주기 규칙 및 주행거리계 수치는 AxleLog의 로컬 Room/SQLite 데이터베이스 내부에 기기 내 비공개로 저장됩니다. ISO-3779 VIN 디코딩, 경고등 조회, OBD-II 코드 조회, 온디바이스 주행거리계/주유기 OCR은 **100% 로컬에서 실행**되며 카메라 프레임과 VIN 번호는 절대 휴대폰 밖으로 나가지 않습니다.

## 2. 광고 제로 & 추적기 제로
AxleLog에는 **광고 SDK**, **행동 분석 도구**, **제3자 추적 라이브러리**가 전혀 포함되어 있지 않습니다.

## 3. 오픈소스 오프라인 모드 (`foss` 플레이버)
오픈소스 `foss` 빌드(F-Droid, IzzyOnDroid, GitHub Releases 배포)는 **`INTERNET` 권한을 전혀 선언하지 않으며** 모든 Google Play Services 및 Firebase SDK를 제거합니다. CSV, JSON 또는 PDF 파일을 수동으로 내보내지 않는 한 차고 데이터는 오직 기기에만 남습니다.

## 4. 선택적 클라우드 백업 (`play` 플레이버)
계정 로그인은 전적으로 선택 사항입니다. Google Play 버전에서 Google 또는 이메일로 로그인하기로 선택한 경우에만 차량 요약, 주유 로그 및 정비 로그가 격리된 AxleLog 클라우드 작업 공간(Auth 테넌트 `axlelog-ywrox`, Firestore 데이터베이스 `axlelog`)에 동기화됩니다. **VIN 번호는 절대 업로드되지 않습니다.** **차고 및 설정**에서 언제든지 원터치로 로그아웃하거나 클라우드 계정 및 동기화된 백업을 영구 삭제할 수 있습니다.

또한 [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#axlelog)를 확인하거나 [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#axlelog)을 통해 온라인으로 계정 및 클라우드 데이터 삭제를 요청할 수 있습니다.

## 5. 로컬 저장소 제어 및 데이터 이동성
귀하는 언제나 자신의 데이터에 대한 완전한 소유권을 가집니다:
- **차고 및 설정**에서 직접 Fuelio, Car Report, LubeLogger CSV 또는 전체 JSON 백업을 내보내고 가져올 수 있습니다.
- 원터치로 임시 PDF 내보내기 파일 및 카메라 캡처 캐시를 지울 수 있습니다.
- 앱 내부에서 직접 클라우드 계정 및 동기화된 데이터를 영구 삭제할 수 있습니다.

## 6. 정보 제공 및 운전자 안전 고지
AxleLog의 경고등 설명, OBD-II P-코드, VIN 디코딩 및 정비 카운트다운은 정보 제공 목적일 뿐이며 공인 정비사의 진단을 대체하지 **않습니다**. 운전 중에는 절대 AxleLog를 조작하지 마세요.
