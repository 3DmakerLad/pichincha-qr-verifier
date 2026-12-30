package com.pichincha.qr.scanner

import com.pichincha.qr.model.TransferenciaQr
import com.pichincha.qr.model.ScanResult
import kotlinx.coroutines.flow.Flow

/** Contrato entre la UI y el lógico de escaneo de QR. */
interface QrScannerContract {

    /** Inicia el flujo de escaneo de cámara. */
    fun startScanning()

    /** Detiene el escaneo y libera recursos. */
    fun stopScanning()

    /** Flujo que emite resultados de escaneo (éxito, error o no es transferencia). */
    val scanResultFlow: Flow<ScanResult>

    /** Permite al usuario volver a escanear o cerrar. */
    fun onScanResult(result: ScanResult)

    /** Called when the user wants to close the scanner screen. */
    fun onClose()
}

/** Implementación sencilla (puede ser reemplazada por ML Kit, ZXing, etc.). */
class QrScannerInteractor {

    /** Simula un escaneo para pruebas; en producción esto conectaría con la cámara. */
    fun simularEscaneo(textoQr: String): ScanResult {
        // Ejemplo de QR de Pichincha Deuna/cobro:
        // "PCH:1234567890123456789:017:COBRO:200.00:Ref:Mesada:TEL:0991234567"
        // O QR de transferencia nacional:
        // "TRANSFER:1234567890123456789:017:NATIONAL:50.00:Factura123"

        val texto = textoQr.trim().uppercase()

        if (texto.startsWith("PCH") || texto.startsWith("COBRO")) {
            // QR Deuna / cobro
            val parts = texto.split(":")
            if (parts.size >= 7) {
                val cuenta = parts[1]
                val banco = parts[2]
                val monto = parts[4]
                val ref = parts[5]
                val telefono = parts[7]

                val t = TransferenciaQr(
                    numeroCuenta = cuenta,
                    codigoBanco = banco,
                    tipoTransferencia = "COBRO",
                    montoSugerido = monto,
                    descripcion = ref,
                    telefono = telefono,
                    documentoIdentidad = null,
                    fechaEmision = null
                )
                return ScanResult.Success(t)
            }
        } else if (texto.startsWith("TRANSFER")) {
            // QR de transferencia nacional/interbancaria
            val parts = texto.split(":")
            if (parts.size >= 6) {
                val cuenta = parts[1]
                val banco = parts[2]
                val tipo = parts[3]
                val monto = parts[4]
                val ref = parts[5]

                val t = TransferenciaQr(
                    numeroCuenta = cuenta,
                    codigoBanco = banco,
                    tipoTransferencia = tipo,
                    montoSugerido = monto,
                    descripcion = ref,
                    telefono = null,
                    documentoIdentidad = null,
                    fechaEmision = null
                )
                return ScanResult.Success(t)
            }
        }

        return ScanResult.NotTransferencia(textoQr)
    }
}