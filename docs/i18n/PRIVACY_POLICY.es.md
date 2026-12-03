# SplitLedger — Política de Privacidad

**Última actualización:** 2026-12-02 · **ID de paquete:** `io.appfactory.splitledger`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | **Español** | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Almacenamiento Local Primero
Tus grupos de gastos, saldos de miembros, historial de liquidaciones, presupuestos mensuales por categoría y tasas de cambio personalizadas se almacenan **100 % localmente** en la base de datos de tu dispositivo. SplitLedger funciona de inmediato sin registro ni creación de cuenta obligatorios.

## 2. Escaneo de Recibos en el Dispositivo (`Cámara`, `Galería`, `PDF`)
Las imágenes de recibos y archivos PDF que capturas o compartes en SplitLedger se procesan **100 % en tu dispositivo** para extraer líneas de artículos, impuestos, cargos de servicio y propinas. Las fotos de recibos nunca salen de tu teléfono para el procesamiento OCR, y los archivos temporales de importación compartida o caché de exportación pueden borrarse en cualquier momento desde **Ajustes**.

## 3. Cero Anuncios y Cero Rastreadores
SplitLedger no contiene **ningún SDK publicitario**, **ninguna analítica de comportamiento** ni **ninguna biblioteca de rastreo de terceros** en ninguna de sus ediciones.

## 4. Modo Sin Conexión de Código Abierto (Variante `foss`)
La compilación de código abierto `foss` (distribuida en F-Droid, IzzyOnDroid y GitHub Releases) declara **cero permiso `INTERNET`**. Todos los libros, recibos adjuntos y respaldos JSON/CSV permanecen exclusivamente en el almacenamiento local del dispositivo.

## 5. Respaldo Opcional en la Nube y Eliminación de Cuenta (Variante `play`)
El inicio de sesión es estrictamente opcional. Si eliges iniciar sesión con Google o Correo/Contraseña en la versión de Google Play, SplitLedger almacena una copia de seguridad JSON aislada en tu tenant dedicado de Firebase (`split-ledger-ewli6`) y base de datos Firestore (`split-ledger`) únicamente para tu cuenta. Puedes cerrar sesión con un toque o eliminar permanentemente tu cuenta en la nube y su copia de seguridad en cualquier momento desde **Ajustes** (manteniendo intacto tu libro local sin conexión).

## 6. Portabilidad de Datos y Aviso Informativo
Conservas el control total sobre tus registros en todo momento:
- Exporta copias JSON completas o informes de gastos CSV/PDF directamente desde **Ajustes** o **Presupuestos y Bóveda**.
- Restaura desde respaldos JSON portátiles en cualquier momento.
- Las tasas de cambio sin conexión son estimaciones integradas que puedes ajustar localmente por viaje; los paquetes PDF y CSV exportados son registros organizativos y no constituyen asesoramiento fiscal formal. Revisa siempre los totales escaneados antes de saldar pagos.
