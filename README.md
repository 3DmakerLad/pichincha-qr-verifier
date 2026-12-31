# Verificador de QR de Transferencias Pichincha

App Android (Kotlin + Jetpack Compose) para escanear y verificar códigos QR de transferencias de Banco Pichincha (Ecuador) / Deuna.

## Vista previa

![Vista previa de la app](docs/vista-previa.png)

## Descargar APK

Última versión publicada en **[Releases](https://github.com/3DmakerLad/pichincha-qr-verifier/releases/latest)** (Android 8.0+).

Post promocional listo para redes: [`docs/POST_PROMOCIONAL.md`](docs/POST_PROMOCIONAL.md) · [`docs/post-promocional.png`](docs/post-promocional.png)

## Qué hace

1. **Splash de inicio** (~2 segundos): anillo dorado girando, monograma "QR" y nombre de la app.
2. **Escáner con cámara** en tiempo real usando **CameraX + ML Kit Barcode Scanning** (funciona sin internet).
3. **Decodifica** el contenido del QR a datos estructurados (`TransferenciaQr`).
4. **Muestra** al usuario: número de cuenta, banco, tipo, monto, referencia y teléfono.
5. **Confirma** con un aviso que los datos del QR son válidos (la app solo verifica; la transferencia se hace en la banca móvil).

## Formatos de QR soportados

Campos separados por `:`.

**QR Deuna / cobro:**
```
PCH:1234567890123456789:017:COBRO:200.00:Ref:Mesada:TEL:0991234567
```
- `PCH`: prefijo Pichincha
- `1234567890123456789`: número de cuenta
- `017`: código bancario (017 = Banco Pichincha)
- `COBRO`: tipo de operación
- `200.00`: monto sugerido (vacío = monto libre)
- `Ref:Mesada`: descripción/referencia
- `TEL:0991234567`: teléfono asociado

**QR Transferencia nacional / interbancaria:**
```
TRANSFER:9876543210987654321:017:NATIONAL:50.00:Factura123
```
- `TRANSFER`: prefijo de transferencia
- `9876543210987654321`: cuenta destino
- `017`: banco
- `NATIONAL`: tipo (NATIONAL, INTERBANCARIA, EXTERIOR)
- `50.00`: monto
- `Factura123`: referencia

## Estructura del proyecto

```
pichincha-qr-verifier/
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/pichincha/qr/
│       │   │   ├── MainActivity.kt          # Splash + escáner Compose + cámara
│       │   │   ├── model/TransferenciaQr.kt # Modelo de datos y ScanResult
│       │   │   ├── scanner/QrParser.kt      # Parser de los formatos QR
│       │   │   └── ui/SplashScreen.kt       # Animación de inicio
│       │   └── res/                         # Strings, tema, icono
│       └── test/java/com/pichincha/qr/
│           └── QrParserTest.kt              # Tests unitarios del parser
├── .github/workflows/build.yml              # CI: tests + APK + release
├── build.gradle.kts
├── settings.gradle.kts
└── gradle/wrapper/                          # Gradle 8.9
```

## Compilar

Requisitos: JDK 17 y Android SDK (compileSdk 35).

```bash
./gradlew assembleDebug
```

El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

También se publica automáticamente en los **Releases** de GitHub al hacer push a `main` (workflow `.github/workflows/build.yml`).

## Tecnologías

- Kotlin 2.0.21 · AGP 8.7.3 · Gradle 8.9
- Jetpack Compose (Material 3)
- CameraX 1.4.1
- ML Kit Barcode Scanning 17.3.0
- minSdk 26 (Android 8.0) · targetSdk 35

## Aviso

Proyecto de ejemplo para verificación de QR de transferencias Pichincha. No está afiliado a Banco Pichincha ni a Deuna.
