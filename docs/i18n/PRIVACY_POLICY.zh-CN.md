# AxleLog — 隐私政策

**最后更新：** 2026-12-03 · **软件包 ID：** `io.appfactory.axlelog`

> **语言:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | **简体中文** | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 本地存储与端侧诊断优先
您的车辆、加油记录、保养记录、周期规则与里程读数均私密存储在您设备上的 AxleLog 本地 Room/SQLite 数据库中。ISO-3779 VIN 解码、警示灯查询、OBD-II 故障码查询以及端侧里程表/油机 OCR 均 **100% 在本地运行**——相机画面与 VIN 车架号绝不会离开您的手机。

## 2. 零广告与零追踪器
AxleLog 不包含 **任何广告 SDK**、**任何行为分析工具** 或 **任何第三方追踪库**。

## 3. 开源离线模式（`foss` 变体）
开源 `foss` 构建版本（在 F-Droid、IzzyOnDroid 和 GitHub Releases 分发）声明 **零 `INTERNET` 网络权限**，并移除所有 Google Play Services 与 Firebase SDK。除非您手动导出 CSV、JSON 或 PDF 文件，否则您的车库数据将完全保留在设备本地。

## 4. 可选云端备份（`play` 变体）
登录账号完全自愿。如果您选择在 Google Play 版本中使用 Google 或邮箱登录，仅车辆摘要、加油日志与保养日志会同步至您隔离的 AxleLog 云端工作区（Auth 租户 `axlelog-ywrox`，Firestore 数据库 `axlelog`）。**VIN 车架号绝不会被上传。** 您可以随时在 **车库与设置** 中一键退出登录，或永久删除云端账号与所有已同步备份。

您也可以在线查看 [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#axlelog)，或通过 [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#axlelog) 在线申请删除账号与云端数据。

## 5. 本地存储控制与数据可迁移性
您始终对个人数据拥有完整控制权：
- 直接在 **车库与设置** 中导入或导出 Fuelio、Car Report、LubeLogger 格式 CSV 或完整 JSON 备份。
- 一键清理临时 PDF 导出文件与相机拍摄缓存。
- 直接在应用内永久删除云端账号与已同步数据。

## 6. 信息参考与驾驶安全免责声明
AxleLog 提供的警示灯说明、OBD-II P 代码、VIN 解码及保养倒计时仅供参考——**不能**替代经认证的机械师诊断。切勿在驾驶过程中操作 AxleLog。
