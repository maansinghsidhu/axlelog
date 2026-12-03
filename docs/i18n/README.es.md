# AxleLog

> **Idiomas:** [English](../../README.md) | **Español** | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License: Apache-2.0](https://img.shields.io/badge/License-Apache--2.0-F59E0B.svg)](../../LICENSE)
[![Platform: Android](https://img.shields.io/badge/Android-API%2026%E2%80%9335-2563EB.svg)](../../app/build.gradle.kts)
[![Stack: Kotlin & Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-10B981.svg)](../../gradle/libs.versions.toml)
[![FOSS: Zero Internet](https://img.shields.io/badge/FOSS-100%25%20Offline-047857.svg)](../../app/src/foss/AndroidManifest.xml)

**AxleLog** (`io.appfactory.axlelog`) es un **rastreador de mantenimiento automotriz, diario de consumo de combustible y motor de intervalos de servicio** de código abierto y enfoque *offline-first* para Android, diseñado con una estética de **Cuadro de Instrumentos Analógico y Diario Táctil de Garaje** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)).

Sin anuncios, sin rastreadores analíticos y sin registro obligatorio: abre directamente tu Cuadro de Garaje y registra repostajes, intervalos de servicio y lecturas de odómetro en segundos.

---

## Desglose de Funciones (Núcleo Gratis vs. Kit Pro)

> Cada compilación incluye un discreto interruptor **Gratis ↔ Vista Previa Pro** en Ajustes para que puedas evaluar todas las capacidades Pro localmente.

| Capacidad | Nivel Gratis | Vista Previa Pro |
| :--- | :---: | :---: |
| **Garaje Multivehículo** (Combustión, Híbrido, EV, Moto) | Ilimitado | Ilimitado |
| **Consumo de Combustible y Carga** (MPG, L/100km, Wh/km, kWh/100km, coste/distancia) | Incluido | Incluido |
| **Motor de Intervalos de Servicio** (Reglas por tiempo + distancia, arcos RPM, avisos locales) | Incluido | Incluido |
| **Decodificador VIN ISO-3779 Sin Conexión** (Fabricante WMI, año, planta, dígito de control) | Incluido | Incluido |
| **Guía de Testigos y Códigos SAE OBD-II Sin Conexión** | Incluido | Incluido |
| **Respaldo y Migración** (Importar/exportar CSV de Fuelio, Car Report, LubeLogger + JSON) | Incluido | Incluido |
| **OCR de Odómetro y Surtidor en el Dispositivo** (extracción por cámara o galería) | — | Incluido |
| **Motor Predictivo de Servicio y Anomalías de Consumo** (ritmo diario + alertas de caída) | — | Incluido |
| **Dossier PDF de Reventa Multipágina con Marca** (historial verificado y paquete de servicio) | — | Incluido |

---

## Superpoderes Nativos de Android y Artesanía

- **Widget de Inicio Jetpack Glance (`AxleLogGlanceWidget`)**: Muestra tu vehículo activo, lectura tabular del odómetro, próxima cuenta atrás de servicio y accesos directos de 1 toque `+ Repostaje` / `+ Servicio`.
- **Ajuste Rápido (Tile) (`QuickFuelTileService`)**: Abre directamente `"Registrar repostaje"` desde el panel de ajustes rápidos de Android.
- **Accesos Directos del Lanzador (`shortcuts.xml`)**: Mantén pulsado el icono para **Registrar Repostaje**, **Registrar Servicio** o **Guía de Testigos**.
- **Interfaz Táctil de Instrumentos**:
  - Arcos de desgaste de servicio estilo RPM de 240 grados y gráficos de anomalías de consumo dibujados en `Canvas`.
  - Selector mecánico de tambor para el odómetro con háptica de clic.
  - Modo oscuro **Carbono de Cabina** (`#111317`), modo claro **Papel de Manual Técnico** (`#F6F4EE`), tipografía **Space Grotesk + IBM Plex Sans + JetBrains Mono tabular**, y color dinámico Material You opcional.

---

## Garantía de Privacidad (`foss` vs. `play`)

| Variante | Red y Permisos | Sincronización en la Nube y Telemetría |
| :--- | :--- | :--- |
| **`foss`** (F-Droid / IzzyOnDroid / GitHub Releases) | Elimina explícitamente `android.permission.INTERNET` y `android.permission.ACCESS_NETWORK_STATE` mediante [`app/src/foss/AndroidManifest.xml`](../../app/src/foss/AndroidManifest.xml). Cero Play Services, cero Firebase. | **100 % local únicamente en el dispositivo.** |
| **`play`** (Google Play) | La app principal sigue siendo 100 % *offline-first* sin muro de inicio de sesión obligatorio. | Respaldo opcional con Google Sign-In o Correo/Contraseña limitado estrictamente al inquilino Auth `axlelog-ywrox` y base Firestore `axlelog` bajo `tenants/axlelog/users/{uid}/...` ([`TenantConfig.kt`](../../app/src/main/java/io/appfactory/axlelog/platform/TenantConfig.kt)), con eliminación de cuenta en dos pasos y respaldo automático en Vista Previa Local si no está aprovisionado. |

---

## Compilar Desde el Código Fuente

Requisitos previos: **JDK 17** y **Android SDK (API 35)**.

```bash
# Compilar el APK de depuración FOSS 100 % sin conexión
./gradlew assembleFossDebug

# Ejecutar pruebas unitarias JVM y Robolectric/Compose FOSS
./gradlew testFossDebugUnitTest
```

Ejecuta la puerta de calidad completa de CI (formato, análisis estático, lint, pruebas unitarias y APK FOSS):

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## Licencia

AxleLog es software de código abierto bajo la licencia **Apache License 2.0**. Consulta [`LICENSE`](../../LICENSE) para ver el texto completo.
