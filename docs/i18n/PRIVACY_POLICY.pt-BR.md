# AxleLog — Política de Privacidade

**Última atualização:** 2026-12-03 · **ID do pacote:** `io.appfactory.axlelog`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | **Português (Brasil)** | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Armazenamento e Diagnóstico no Dispositivo Primeiro
Seus veículos, abastecimentos, registros de revisão, regras de intervalo e leituras do hodômetro são armazenados privativamente no seu dispositivo dentro do banco de dados local Room/SQLite do AxleLog. A decodificação VIN ISO-3779, consulta de luzes de alerta, códigos OBD-II e OCR local de hodômetro/bomba rodam **100% localmente** — imagens da câmera e números de chassi (VIN) nunca saem do seu celular.

## 2. Zero Anúncios e Zero Rastreadores
O AxleLog não contém **nenhum SDK de publicidade**, **nenhuma análise comportamental** e **nenhuma biblioteca de rastreamento de terceiros**.

## 3. Modo Offline de Código Aberto (Variante `foss`)
A compilação de código aberto `foss` (distribuída no F-Droid, IzzyOnDroid e GitHub Releases) declara **zero permissão `INTERNET`** e remove todos os SDKs do Google Play Services e Firebase. Os dados da sua garagem permanecem exclusivamente no seu dispositivo, a menos que você exporte manualmente um arquivo CSV, JSON ou PDF.

## 4. Backup em Nuvem Opcional (Variante `play`)
O login é estritamente opcional. Se você optar por entrar com Google ou E-mail na versão do Google Play, apenas os resumos dos seus veículos, registros de combustível e revisões são sincronizados com seu espaço isolado na nuvem do AxleLog (locatário Auth `axlelog-ywrox`, banco Firestore `axlelog`). **Números VIN nunca são enviados.** Você pode sair com um toque ou excluir permanentemente sua conta na nuvem e backups sincronizados a qualquer momento em **Garagem e Configurações**.

Você também pode consultar a [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#axlelog) ou solicitar a exclusão da conta e dos dados na nuvem on-line pelo [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#axlelog).

## 5. Controle de Armazenamento Local e Portabilidade de Dados
Você mantém total propriedade dos seus dados o tempo todo:
- Exporte e importe arquivos CSV do Fuelio, Car Report e LubeLogger ou backups JSON completos diretamente em **Garagem e Configurações**.
- Limpe exportações PDF temporárias e cache de captura da câmera com um toque.
- Exclua permanentemente sua conta na nuvem e dados sincronizados diretamente dentro do app.

## 6. Aviso Informativo e de Segurança no Trânsito
As descrições de luzes de alerta, códigos P OBD-II, decodificação VIN e contagens regressivas de manutenção são apenas ferramentas informativas — **não** substituem diagnósticos mecânicos certificados. Nunca opere o AxleLog enquanto dirige.
