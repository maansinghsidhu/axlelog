# AxleLog（车轴日志）

> **语言:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | **简体中文** | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License: Apache-2.0](https://img.shields.io/badge/License-Apache--2.0-F59E0B.svg)](../../LICENSE)
[![Platform: Android](https://img.shields.io/badge/Android-API%2026%E2%80%9335-2563EB.svg)](../../app/build.gradle.kts)
[![Stack: Kotlin & Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-10B981.svg)](../../gradle/libs.versions.toml)
[![FOSS: Zero Internet](https://img.shields.io/badge/FOSS-100%25%20Offline-047857.svg)](../../app/src/foss/AndroidManifest.xml)

**AxleLog**（`io.appfactory.axlelog`）是一款开源、离线优先的 Android **汽车保养追踪器、油耗记录本与车辆保养周期引擎**，以**模拟指针仪表盘与触感车库日志本**为视觉核心打造（[`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)）。

无广告、无分析追踪器、无强制注册墙——冷启动直接进入车库仪表台，数秒内即可记录加油、保养周期与里程读数。

---

## 功能划分（免费核心 vs. Pro 工具箱）

> 每个构建版本都在「设置」中内置了**免费核心 ↔ Pro 预览**切换开关，可在本地完整体验所有 Pro 功能。

| 能力 | 免费版 | Pro 预览 |
| :--- | :---: | :---: |
| **多车库管理**（燃油、混动、纯电 EV、摩托车） | 无限制 | 无限制 |
| **油耗与电耗计算**（满箱法 MPG、L/100km、km/L、Wh/km、kWh/100km、单位距离成本） | 包含 | 包含 |
| **保养周期引擎**（时间 + 里程规则、转速表风格磨损弧形仪表、本地提醒） | 包含 | 包含 |
| **离线 ISO-3779 VIN 车架号解码**（WMI 制造商、年款、工厂、校验位验证） | 包含 | 包含 |
| **离线仪表盘警示灯与 SAE OBD-II P 故障码指南** | 包含 | 包含 |
| **备份与数据迁移**（Fuelio、Car Report、LubeLogger CSV 导入导出 + JSON） | 包含 | 包含 |
| **端侧里程表与油机屏幕 OCR**（相机或相册识别数字） | — | 包含 |
| **预测性保养与油耗异常引擎**（基于日均行驶速度预测 + 能耗突降警报） | — | 包含 |
| **品牌多页 PDF 车辆转售档案**（已验证里程时间线与完整维保包） | — | 包含 |

---

## Android 原生特性与工艺

- **Jetpack Glance 桌面小组件（`AxleLogGlanceWidget`）**：实时展示当前车辆、等宽里程读数、最紧迫的下次保养倒计时以及一键 `+ 加油` / `+ 保养` 深层链接。
- **快捷设置磁贴（`QuickFuelTileService`）**：从 Android 下拉快捷设置面板直接启动「记录加油」。
- **启动器应用快捷方式（`shortcuts.xml`）**：长按桌面图标直达 **记录加油**、**记录保养** 或 **警示灯查询**。
- **触感仪表界面**：
  - `Canvas` 绘制的 240° 转速表风格保养磨损弧线与油耗异常趋势图。
  - 带机械刻度震动反馈的滚轮式里程调节器。
  - **座舱碳黑**深色模式（`#111317`）、**维修手册纸**浅色模式（`#F6F4EE`）、内置 **Space Grotesk + IBM Plex Sans + 等宽 JetBrains Mono** 字体排版，以及可选的 Material You 动态取色。

---

## 隐私保障（`foss` vs. `play`）

| 构建变体 | 网络与权限 | 云端同步与遥测 |
| :--- | :--- | :--- |
| **`foss`**（F-Droid / IzzyOnDroid / GitHub Releases） | 通过 [`app/src/foss/AndroidManifest.xml`](../../app/src/foss/AndroidManifest.xml) 显式移除 `android.permission.INTERNET` 与 `android.permission.ACCESS_NETWORK_STATE`。零 Play Services、零 Firebase。 | **100% 仅保存在设备本地。** |
| **`play`**（Google Play） | 核心应用保持 100% 离线优先，无任何强制登录门槛。 | 可在设置中自愿开启 Google 登录或邮箱/密码备份，数据严格隔离于 Auth 租户 `axlelog-ywrox` 与命名 Firestore 数据库 `axlelog` 下的 `tenants/axlelog/users/{uid}/...`（[`TenantConfig.kt`](../../app/src/main/java/io/appfactory/axlelog/platform/TenantConfig.kt)），支持两步永久删除账号及未配置时自动回退至本地预览。 |

---

## 从源码构建

环境要求：**JDK 17** 与 **Android SDK (API 35)**。

```bash
# 构建 100% 离线 FOSS 调试版 APK
./gradlew assembleFossDebug

# 运行 FOSS JVM 与 Robolectric/Compose 单元测试
./gradlew testFossDebugUnitTest
```

运行完整 CI 质量门禁（代码格式化检查、静态分析、Lint、单元测试及 FOSS APK）：

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## 开源协议

AxleLog 是基于 **Apache License 2.0** 许可的开源软件。完整协议内容请参阅 [`LICENSE`](../../LICENSE)。
