# SplitLedger

> **Fotografía recibos, toca artículos para dividir y controla presupuestos — 100 % sin conexión, sin anuncios ni cuentas.**

> **Idiomas:** [English](../../README.md) | **Español** | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-SplitLedger_(Play_Flavor)-0052FF?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.splitledger)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-0E7C5B?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.splitledger/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-121417?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.splitledger)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-4E5560?logo=github&logoColor=white)](../../../../releases)
[![License: Apache-2.0](https://img.shields.io/badge/License-Apache_2.0-B45309)](../../LICENSE)

**ID de paquete:** `io.appfactory.splitledger` · **Versión:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Stack:** Kotlin, Jetpack Compose, Material 3, Room, DataStore, CameraX, Glance Widgets

---

## Identidad Visual Swiss Utility

SplitLedger combina un sistema de diseño **Swiss Utility y Precisión de Cinta de Recibo** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) con legibilidad tabular de alto contraste:

| Modo Claro — Marfil de Recibo Térmico | Modo Oscuro — Cinta de Libro Grafito | Lienzo de Recibo Tocar para Reclamar |
| :--- | :--- | :--- |
| Papel de recibo cálido sin blanquear (`#FAF9F5`) con tarjetas blancas nítidas (`#FFFFFF`), líneas finas de `1dp` (`#DDD9CE`) y tinta carbón (`#121417`). | Lienzo grafito carbón profundo (`#121417`) con superficies pizarra (`#1A1D22`) y tinta marfil cálido (`#F5F4EE`). | Bordes dentados de `8dp` en Compose `Canvas`, recuadros OCR normalizados, anillos de reclamo Cobalto Eléctrico (`#0052FF` / `#6B9EFF`) e insignias direccionales (`+` / `→` / `✓` / `!`). |

- **Emparejamiento Tipográfico**: **IBM Plex Sans** para encabezados y etiquetas del libro + **JetBrains Mono** (cifras tabulares `tnum`) para cada precio, línea de impuesto/propina, tipo de cambio y delta de saldo.
- **Paleta Dinámica Material You**: Usa por defecto la paleta Swiss Utility de SplitLedger, con un selector opcional **Paleta dinámica Material You** en Ajustes para colores derivados del fondo de pantalla en Android 12+.
- **Microinteracciones Táctiles**: Háptica nítida `TextHandleMove` al reclamar artículos y respuesta mecánica `LongPress` al saldar cuentas o exportar tarjetas PNG.

---

## Superpoderes Nativos de Android

- **Destino de Compartir de Android (`ACTION_SEND`)**: Comparte cualquier imagen de recibo (`image/*`) o recibo PDF (`application/pdf`) directamente desde tu galería, app de mensajería o gestor de archivos al divisor de SplitLedger.
- **Widget Redimensionable Jetpack Glance (`SplitLedgerWidget`)**: Muestra el saldo neto de tu grupo activo, transferencias pendientes y ritmo de presupuesto mensual con acciones de 1 toque a **Escanear recibo** y **+ Gasto**.
- **Accesos Directos Estáticos (`shortcuts.xml`)**: Mantén pulsado el icono del lanzador para ir directo a **Escanear recibo**, **Añadir gasto** o **Saldar cuentas**.

---

## Funciones Gratis vs. Pro Vision

SplitLedger incluye una arquitectura de dos niveles sin facturación (`AppTier.FREE` / `AppTier.PRO` mediante `EntitlementRepository`, con `BuildConfig.BILLING_ENABLED = false`). Cambia entre **Gratis** y **Vista previa Pro** cuando quieras en **Ajustes** para probar cada flujo localmente.

| Capacidad | Gratis (Ilimitado) | Pro Vision (En el dispositivo) |
| :--- | :---: | :---: |
| Gastos grupales y personales ilimitados sin conexión (cero topes diarios, cero anuncios) | Sí | Sí |
| Simplificación de deudas con mínimo de transferencias y sello **Saldar** en 1 toque | Sí | Sí |
| Modos de división Iguales, Exacto, Porcentaje y Partes | Sí | Sí |
| Reparto proporcional de impuestos, cargo de servicio y propina (redondeo Resto Mayor) | Sí | Sí |
| Fotos de recibos manuales + 4 recibos de muestra realistas | Sí | Sí |
| Barras de presupuesto mensual (`Restaurantes`, `Supermercado`, `Transporte`, `Viajes`, `Hogar`, `Deducibles`) | Sí | Sí |
| Exportar tarjetas PNG, tablas Markdown, hojas CSV y respaldos JSON locales | Sí | Sí |
| OCR de recibos por artículo en 1 toque (`ML Kit v2` en `play` / segmentación por filas en `foss`) | — | Sí |
| Capa visual interactiva **Tocar para reclamar** con impuesto y propina proporcionales en vivo | — | Sí |
| Normalización de comercios en el dispositivo y categorización automática deducible | — | Sí |
| Cola de escáner por lotes para viajes y recibos fiscales | — | Sí |
| Tabla de cambio sin conexión de 32 divisas con anulaciones locales editables | — | Sí |
| Paquete imprimible consolidado multipágina de Viajes e Impuestos en PDF + CSV | — | Sí |

---

## Matriz de Privacidad (`foss` vs `play`)

SplitLedger aísla limpiamente las dependencias de distribución en dos product flavors de Gradle en la dimensión `distribution` dentro de [`app/build.gradle.kts`](../../app/build.gradle.kts):

| Dimensión | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
| :--- | :--- | :--- |
| **Permiso `INTERNET`** | **Ninguno** — cero permiso `INTERNET` en el manifiesto; sin conexión por diseño | Declarado estrictamente en `app/src/play/AndroidManifest.xml` para sincronización opcional |
| **Cuenta e Inicio de Sesión** | **Modo FOSS sin conexión** (`FossLocalAccountRepository`) — solo nombre visible local | **Credential Manager + Google ID + Firebase Auth** opcional en Ajustes (respaldo automático a Vista Previa Local sin configurar) |
| **Sincronización en la Nube** | Solo respaldo y restauración JSON local (`FossCloudLedgerSyncRepository`) | Sincronización de instantáneas bajo demanda en **Cloud Firestore** (`PlayCloudLedgerSyncRepository`) — cero telemetría en segundo plano |
| **Motor OCR en el Dispositivo** | **OCR Local de Filas FOSS** (`FossReceiptOcrEngine` — umbralizado en escala de grises y proyección de filas en Kotlin puro) | **Google ML Kit Text Recognition v2** (`PlayReceiptOcrEngine` — inferencia integrada en el dispositivo) |
| **Anuncios y Analíticas** | **Cero anuncios, cero analíticas, cero rastreadores de fallos** | **Cero anuncios, cero analíticas, cero rastreadores de fallos** |
| **Banderas de Compilación Reproducible** | `dependenciesInfo { includeInApk = false; includeInBundle = false }` | AAB compatible con Play App Signing |

---

## Compilar Desde el Código Fuente

Requiere **JDK 17** y **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

Para compilar el APK de lanzamiento reproducible de código abierto:

```bash
./gradlew assembleFossRelease
```

---

## Temas de Descubrimiento en GitHub

Temas recomendados para descubrimiento orgánico del repositorio:

`android` `kotlin` `jetpack-compose` `material-3` `fdroid` `open-source` `offline-first` `privacy` `receipt-scanner` `bill-splitter` `expense-tracker` `glance-widget`

---

## Licencia

Licenciado bajo [Apache License, Version 2.0](../../LICENSE).
