# AxleLog

> **Idiomas:** [English](../../README.md) | [Español](README.es.md) | **Português (Brasil)** | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License: Apache-2.0](https://img.shields.io/badge/License-Apache--2.0-F59E0B.svg)](../../LICENSE)
[![Platform: Android](https://img.shields.io/badge/Android-API%2026%E2%80%9335-2563EB.svg)](../../app/build.gradle.kts)
[![Stack: Kotlin & Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-10B981.svg)](../../gradle/libs.versions.toml)
[![FOSS: Zero Internet](https://img.shields.io/badge/FOSS-100%25%20Offline-047857.svg)](../../app/src/foss/AndroidManifest.xml)

**AxleLog** (`io.appfactory.axlelog`) é um aplicativo Android de código aberto e *offline-first* para **controle de manutenção automotiva, diário de combustível e motor de intervalos de revisão**, criado com identidade visual de **Painel de Instrumentos Analógico e Diário Tátil de Garagem** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)).

Sem anúncios, sem rastreadores de análise e sem barreira obrigatória de cadastro — abra direto no Painel da Garagem e registre abastecimentos, revisões e leituras de hodômetro em segundos.

---

## Recursos (Núcleo Gratuito vs. Kit Pro)

> Toda compilação inclui um seletor discreto **Grátis ↔ Prévia Pro** nas Configurações para você avaliar todos os recursos Pro localmente.

| Recurso | Plano Gratuito | Prévia Pro |
| :--- | :---: | :---: |
| **Garagem Multiveículo** (Combustão, Híbrido, EV, Moto) | Ilimitado | Ilimitado |
| **Consumo de Combustível e Carga** (km/L, L/100km, MPG, Wh/km, kWh/100km, custo/distância) | Incluído | Incluído |
| **Motor de Intervalos de Revisão** (Regras de tempo + distância, arcos RPM, lembretes locais) | Incluído | Incluído |
| **Decodificador VIN ISO-3779 Offline** (Fabricante WMI, ano, fábrica, dígito verificador) | Incluído | Incluído |
| **Guia Offline de Luzes do Painel e Códigos SAE OBD-II** | Incluído | Incluído |
| **Backup e Migração** (Importar/exportar CSV do Fuelio, Car Report, LubeLogger + JSON) | Incluído | Incluído |
| **OCR de Hodômetro e Bomba no Dispositivo** (extração por câmera ou galeria) | — | Incluído |
| **Motor Preditivo de Revisões e Anomalias de Consumo** (ritmo diário + alertas de queda) | — | Incluído |
| **Dossiê PDF de Revenda Multipágina** (linha do tempo verificada e pacote de revisões) | — | Incluído |

---

## Superpoderes Nativos do Android e Acabamento

- **Widget da Tela Inicial Jetpack Glance (`AxleLogGlanceWidget`)**: Exibe seu veículo ativo, leitura tabular do hodômetro, próxima contagem regressiva de revisão e atalhos de 1 toque `+ Abastecer` / `+ Revisão`.
- **Bloco de Configurações Rápidas (`QuickFuelTileService`)**: Abra diretamente `"Registrar Abastecimento"` pela barra de notificações do Android.
- **Atalhos do Ícone (`shortcuts.xml`)**: Pressione e segure o ícone para abrir **Registrar Abastecimento**, **Registrar Revisão** ou **Luzes de Alerta**.
- **Interface Tátil de Instrumentos**:
  - Arcos de desgaste de 240 graus estilo RPM e gráficos de anomalia de consumo desenhados em `Canvas`.
  - Seletor mecânico de tambor para hodômetro com feedback tátil.
  - Modo escuro **Carbono de Cockpit** (`#111317`), modo claro **Papel de Manual Técnico** (`#F6F4EE`), tipografia **Space Grotesk + IBM Plex Sans + JetBrains Mono tabular** e cor dinâmica Material You opcional.

---

## Garantia de Privacidade (`foss` vs. `play`)

| Variante | Rede e Permissões | Sincronização em Nuvem e Telemetria |
| :--- | :--- | :--- |
| **`foss`** (F-Droid / IzzyOnDroid / GitHub Releases) | Remove explicitamente `android.permission.INTERNET` e `android.permission.ACCESS_NETWORK_STATE` via [`app/src/foss/AndroidManifest.xml`](../../app/src/foss/AndroidManifest.xml). Zero Play Services, zero Firebase. | **100% local apenas no dispositivo.** |
| **`play`** (Google Play) | O aplicativo principal permanece 100% offline-first sem tela de login obrigatória. | Backup opcional com Google Sign-In ou E-mail/Senha restrito ao locatário Auth `axlelog-ywrox` e banco Firestore `axlelog` em `tenants/axlelog/users/{uid}/...` ([`TenantConfig.kt`](../../app/src/main/java/io/appfactory/axlelog/platform/TenantConfig.kt)), com exclusão de conta em duas etapas e fallback automático para Prévia Local quando não provisionado. |

---

## Compilar a Partir do Código-Fonte

Pré-requisitos: **JDK 17** e **Android SDK (API 35)**.

```bash
# Compilar o APK de depuração FOSS 100% offline
./gradlew assembleFossDebug

# Executar testes unitários JVM e Robolectric/Compose FOSS
./gradlew testFossDebugUnitTest
```

Execute o portão completo de qualidade CI (formatação, análise estática, lint, testes unitários e APK FOSS):

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## Licença

O AxleLog é um software de código aberto licenciado sob a **Apache License 2.0**. Consulte [`LICENSE`](../../LICENSE) para o texto completo.
