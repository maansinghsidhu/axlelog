# AxleLog (액슬로그)

> **언어:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | **한국어** | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License: Apache-2.0](https://img.shields.io/badge/License-Apache--2.0-F59E0B.svg)](../../LICENSE)
[![Platform: Android](https://img.shields.io/badge/Android-API%2026%E2%80%9335-2563EB.svg)](../../app/build.gradle.kts)
[![Stack: Kotlin & Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-10B981.svg)](../../gradle/libs.versions.toml)
[![FOSS: Zero Internet](https://img.shields.io/badge/FOSS-100%25%20Offline-047857.svg)](../../app/src/foss/AndroidManifest.xml)

**AxleLog**(`io.appfactory.axlelog`)는 **아날로그 계기판 및 촉각적 차고 기록부** 시각 정체성([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md))으로 제작된 오픈소스 오프라인 우선 Android **차량 정비 추적기, 연비 기록부, 서비스 주기 엔진**입니다.

광고 없음, 분석 추적기 없음, 강제 가입 없음 — 차고 클러스터로 바로 열려 주유, 정비 주기, 주행거리계를 몇 초 만에 기록합니다.

---

## 기능 구성 (무료 코어 vs. Pro 툴킷)

> 모든 빌드에는 설정 화면에 **무료 ↔ Pro 미리보기** 전환 스위치가 포함되어 있어 모든 Pro 기능을 로컬에서 직접 체험할 수 있습니다.

| 기능 | 무료 등급 | Pro 미리보기 |
| :--- | :---: | :---: |
| **다중 차량 차고** (내연기관, 하이브리드, EV, 모터사이클) | 무제한 | 무제한 |
| **연비 및 충전 효율** (가득 주유 기준 km/L, L/100km, MPG, Wh/km, kWh/100km, 거리당 비용) | 포함 | 포함 |
| **정비 주기 엔진** (기간 + 거리 규칙, RPM 마모 아크, 로컬 알림) | 포함 | 포함 |
| **오프라인 ISO-3779 VIN 디코더** (WMI 제조사, 연식, 공장, 체크 디지트 검증) | 포함 | 포함 |
| **오프라인 경고등 및 SAE OBD-II P-코드 가이드** | 포함 | 포함 |
| **백업 및 마이그레이션** (Fuelio, Car Report, LubeLogger CSV 가져오기/내보내기 + JSON) | 포함 | 포함 |
| **온디바이스 주행거리계 & 주유기 OCR** (카메라/갤러리 텍스트 추출) | — | 포함 |
| **예측 정비 및 연비 이상 엔진** (일일 주행 속도 기반 예측 + 급락 경보) | — | 포함 |
| **브랜드 다중 페이지 PDF 차량 매도 리포트** (검증된 주행거리 타임라인 & 정비 패킷) | — | 포함 |

---

## 네이티브 Android 기능 및 완성도

- **Jetpack Glance 홈 화면 위젯(`AxleLogGlanceWidget`)**: 활성 차량, 고정폭 주행거리 표시, 가장 시급한 정비 카운트다운 및 원터치 `+ 주유` / `+ 정비` 딥링크를 제공합니다.
- **빠른 설정 타일(`QuickFuelTileService`)**: Android 빠른 설정 창에서 바로 `"주유 기록"`을 실행합니다.
- **런처 앱 바로가기(`shortcuts.xml`)**: 런처 아이콘을 길게 눌러 **주유 기록**, **정비 기록**, **경고등 조회**로 즉시 이동합니다.
- **촉각적 계기판 UI**:
  - `Canvas`로 그린 240도 RPM 스타일 정비 마모 아크 & 연비 이상 차트.
  - 틱 햅틱 피드백이 적용된 기계식 드럼 주행거리 스텝퍼.
  - **콕핏 카본** 다크 모드(`#111317`), **정비 매뉴얼 페이퍼** 라이트 모드(`#F6F4EE`), 번들된 **Space Grotesk + IBM Plex Sans + 고정폭 JetBrains Mono** 타이포그래피, 선택적 Material You 동적 색상.

---

## 개인정보 보호 보장 (`foss` vs. `play`)

| 빌드 플레이버 | 네트워크 및 권한 | 클라우드 동기화 및 텔레메트리 |
| :--- | :--- | :--- |
| **`foss`** (F-Droid / IzzyOnDroid / GitHub Releases) | [`app/src/foss/AndroidManifest.xml`](../../app/src/foss/AndroidManifest.xml)을 통해 `android.permission.INTERNET` 및 `android.permission.ACCESS_NETWORK_STATE`를 명시적으로 제거합니다. Play Services와 Firebase가 전혀 없습니다. | **100% 기기 내 로컬 전용.** |
| **`play`** (Google Play) | 핵심 앱은 강제 로그인 없이 100% 오프라인 우선으로 동작합니다. | 설정에서 선택적 Google 로그인 또는 이메일/비밀번호 백업 제공(Auth 테넌트 `axlelog-ywrox` 및 Firestore DB `axlelog`의 `tenants/axlelog/users/{uid}/...`로 엄격 격리, [`TenantConfig.kt`](../../app/src/main/java/io/appfactory/axlelog/platform/TenantConfig.kt)), 2단계 계정 삭제 및 미구성 시 자동 로컬 미리보기 폴백 지원. |

---

## 소스에서 빌드하기

사전 요구 사항: **JDK 17** 및 **Android SDK (API 35)**.

```bash
# 100% 오프라인 FOSS 디버그 APK 빌드
./gradlew assembleFossDebug

# FOSS JVM 및 Robolectric/Compose 단위 테스트 실행
./gradlew testFossDebugUnitTest
```

전체 CI 품질 게이트(포맷 검사, 정적 분석, 린트, 단위 테스트, FOSS APK) 실행:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## 라이선스

AxleLog는 **Apache License 2.0**에 따라 라이선스가 부여된 오픈소스 소프트웨어입니다. 전체 전문은 [`LICENSE`](../../LICENSE)를 확인하세요.
