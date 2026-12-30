# Verificador de QR de Transferencias Pichincha

Aplicación/Clase Kotlin para escanear y decodificar códigos QR de transferencias del Banco Pichincha (Ecuador).

## Objetivo

Permite a la app móvil:
1. **Escaneador de QR** usando la cámara (ML Kit Barcode Scanning o ZXing).
2. **Decodificar** el contenido del QR a datos estructurados (`TransferenciaQr`).
3. **Mostrar información** al usuario: número de cuenta, banco, tipo de transferencia, monto, referencia, teléfono (para QR Deuna).
4. **Validar** si el QR es para cobrar (Deuna) o para transferencia nacional/interbancaria/extranjera.

## Formatos de QR compatibles

Los QR de Pichincha suelen tener el siguiente formato (separado por `:`):

**QR Deuna / Cobro:**
```
PCH:1234567890123456789:017:COBRO:200.00:Ref:Mesada:TEL:0991234567
```
- `PCH`: prefijo Pichincha
- `1234567890123456789`: número de cuenta
- `017`: código bancario Pichincha Ecuador
- `COBRO`: tipo de operación
- `200.00`: monto sugerido
- `Ref:Mesada`: descripción/referencia
- `TEL:0991234567`: teléfono asociado

**QR Transferencia Nacional/Interbancaria:**
```
TRANSFER:9876543210987654321:017:NATIONAL:50.00:Factura123
```
- `TRANSFER`: prefijo de transferencia
- `9876543210987654321`: cuenta destino
- `017`: banco Pichincha
- `NATIONAL`: tipo nacional
- `50.00`: monto
- `Factura123`: referencia

## Estructura de datos

El modelo `TransferenciaQr` contiene:
- `numeroCuenta`: número de cuenta beneficiaria
- `codigoBanco`: código bancario (017 = Pichincha Ecuador)
- `tipoTransferencia`: "NATIONAL", "INTERBANCARIA", "EXTERIOR", "COBRO"
- `montoSugerido`: monto (puede ser null para QR sin monto fijo)
- `descripcion`: referencia o descripción del pago
- `telefono`: teléfono (solo para QR Deuna/cobro)
- `documentoIdentidad`: CUIT/Cédula (opcional)
- `fechaEmision`: fecha de emisión (opcional)

## Flujo de trabajo

1. La app inicia el escáner de cámara.
2. El usuario enfoca un QR de Pichincha.
3. El contenido se decodifica y se pasa a `QrScannerInteractor`.
4. El resultado se clasifica en `ScanResult.Success`, `ScanResult.Error` o `ScanResult.NotTransferencia`.
5. Los datos se muestran en la UI: cuenta, banco, monto, tipo, etc.

## Próximos pasos

- Integrar con la cámara real usando **ML Kit Barcode Scanning** (igual que la app `ms-saldos-liquidaciones`).
- Soportar QR dinámicos donde el cobrador fija el monto exacto.
- Agregar validación de formato y errores amigables.
- Publicar en GitHub como repositorio independiente.

## Licencia

Proyecto de ejemplo para verificación de QR de transferencias Pichincha.