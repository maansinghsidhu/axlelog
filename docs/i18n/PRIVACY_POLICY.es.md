# AxleLog — Política de Privacidad

**Última actualización:** 2026-12-03 · **ID de paquete:** `io.appfactory.axlelog`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | **Español** | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Almacenamiento Local y Diagnóstico Primero
Tus vehículos, repostajes, registros de servicio, reglas de intervalos y lecturas de odómetro se almacenan de forma privada en tu dispositivo dentro de la base de datos local Room/SQLite de AxleLog. La decodificación VIN ISO-3779, consulta de testigos, consulta de códigos OBD-II y el OCR local de odómetro/surtidor se ejecutan **100 % en el dispositivo**: las imágenes de cámara y números VIN nunca salen de tu teléfono.

## 2. Cero Anuncios y Cero Rastreadores
AxleLog no contiene **ningún SDK publicitario**, **ninguna analítica de comportamiento** ni **ninguna biblioteca de seguimiento de terceros**.

## 3. Modo Sin Conexión de Código Abierto (Variante `foss`)
La compilación de código abierto `foss` (distribuida en F-Droid, IzzyOnDroid y GitHub Releases) declara **cero permiso `INTERNET`** y elimina todos los SDK de Google Play Services y Firebase. Los datos de tu garaje permanecen exclusivamente en tu dispositivo a menos que exportes manualmente un archivo CSV, JSON o PDF.

## 4. Copia de Seguridad en la Nube Opcional (Variante `play`)
El inicio de sesión es estrictamente opcional. Si eliges iniciar sesión con Google o Correo electrónico en la versión de Google Play, solo se sincronizan los resúmenes de tus vehículos, registros de combustible y registros de servicio en tu espacio aislado en la nube de AxleLog (inquilino Auth `axlelog-ywrox`, base Firestore `axlelog`). **Los números VIN nunca se suben.** Puedes cerrar sesión con un toque o eliminar permanentemente tu cuenta en la nube y tus copias sincronizadas en cualquier momento desde **Garaje y Ajustes**.

También puedes consultar la [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#axlelog) o solicitar en línea la eliminación de tu cuenta y datos en la nube mediante el [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#axlelog).

## 5. Control de Almacenamiento Local y Portabilidad de Datos
Mantienes la propiedad total de tus datos en todo momento:
- Exporta e importa archivos CSV de Fuelio, Car Report y LubeLogger o copias de seguridad JSON completas directamente desde **Garaje y Ajustes**.
- Limpia las exportaciones PDF temporales y la caché de cámara con un toque.
- Elimina permanentemente tu cuenta en la nube y datos sincronizados directamente dentro de la app.

## 6. Aviso Informativo y de Seguridad Vial
Las descripciones de testigos de advertencia, códigos OBD-II P, decodificación VIN y cuentas atrás de mantenimiento son únicamente herramientas informativas — **no** sustituyen un diagnóstico mecánico certificado. Nunca utilices AxleLog mientras conduces.
