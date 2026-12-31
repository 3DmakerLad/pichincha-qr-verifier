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
3. **Lee** el contenido del QR y lo muestra siempre en pantalla (nunca lo rechaza por formato).
4. **Extrae** los datos que reconozca: cuenta, banco, tipo, monto, referencia, nombre y teléfono.
5. Si el formato es desconocido, muestra el **contenido completo del QR** y los datos que haya podido detectar.
6. En QR reconocidos permite **Confirmar transferencia** con un aviso (la app solo verifica; la transferencia se hace en la banca móvil).

## Formatos de QR soportados

El parser es tolerante: intenta interpretar el texto y, si no coincide con ningún formato conocido, lo muestra tal cual sin marcar error.

- **JSON**: `{"cuenta":"1234567890123456789","banco":"017","monto":"100.00","concepto":"Almuerzo"}`
- **Clave = valor**: `cuenta=1234567890123456789&banco=017&monto=25.50&concepto=Servicio`
- **URL con parámetros**: `https://...?cuenta=...&monto=...&referencia=...`
- **EMVCo** (QR de pagos estándar que empieza con `000201`)
- **Base64** que al decodificar contenga JSON, URL o clave-valor
- **Formato ONLINE real de Pichincha / Deuna**:
  ```
  ONLINE: BP_TO_DEUNA:<banco origen>:<nombre origen>:<cuenta origen>:<banco destino>:<nombre destino>:<cuenta destino>:<monto>:<timestamp>:<uuid>:<n.º operación>:<firma>
  ```
  Se muestran tipo, monto, quién envía/recibe, bancos, cuentas, fecha y n.º de operación. El UUID y la firma larga se ocultan.
- **Formato posicional**:
  - `PCH:1234567890123456789:017:COBRO:200.00:Ref:Mesada:TEL:0991234567`
  - `TRANSFER:9876543210987654321:017:NATIONAL:50.00:Factura123`
- **Texto libre**: se muestran los campos detectados (posible cuenta, monto, teléfono) y el contenido literal.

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
