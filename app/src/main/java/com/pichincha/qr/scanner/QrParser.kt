package com.pichincha.qr.scanner

import com.pichincha.qr.model.ScanResult
import com.pichincha.qr.model.TransferenciaQr

/**
 * Decodifica el texto plano de un QR de transferencia Pichincha/Deuna.
 *
 * Formatos soportados (campos separados por ":"):
 *  - PCH:cuenta:banco:COBRO:monto:Ref:descripcion:TEL:telefono
 *  - TRANSFER:cuenta:banco:tipo:monto:descripcion[:TEL:telefono]
 */
object QrParser {

    fun parse(textoQr: String): ScanResult {
        val texto = textoQr.trim()
        if (texto.isEmpty()) return ScanResult.Error("El QR está vacío")

        val partes = texto.split(":")
        return when (partes[0].trim().uppercase()) {
            "PCH", "COBRO" -> parseCobro(partes)
            "TRANSFER" -> parseTransferencia(partes)
            else -> ScanResult.NotTransferencia(texto)
        }
    }

    private fun parseCobro(partes: List<String>): ScanResult {
        if (partes.size < 5) return ScanResult.Error("Formato QR incompleto")

        val cuenta = partes.getOrNull(1).orEmpty().trim()
        val banco = partes.getOrNull(2).orEmpty().trim()
        val tipo = partes.getOrNull(3).orEmpty().trim().ifEmpty { "COBRO" }
        val monto = partes.getOrNull(4).orEmpty().trim().ifEmpty { null }

        if (cuenta.isEmpty() || banco.isEmpty()) {
            return ScanResult.Error("Faltan datos de cuenta o banco")
        }

        var descripcion: String? = null
        var telefono: String? = null

        var i = 5
        while (i < partes.size) {
            val valor = partes[i].trim()
            when (valor.uppercase()) {
                "", "REF", "REFERENCIA", "CONCEPTO", "DETALLE" -> {
                    if (valor.isNotEmpty() && i + 1 < partes.size) {
                        descripcion = partes[i + 1].trim().ifEmpty { null }
                        i += 2
                    } else {
                        i += 1
                    }
                }
                "TEL", "TELEFONO", "TELÉFONO", "CELULAR" -> {
                    if (i + 1 < partes.size) {
                        telefono = partes[i + 1].trim().ifEmpty { null }
                        i += 2
                    } else {
                        i += 1
                    }
                }
                else -> {
                    if (descripcion == null) descripcion = valor.ifEmpty { null }
                    else if (telefono == null) telefono = valor.ifEmpty { null }
                    i += 1
                }
            }
        }

        return ScanResult.Success(
            TransferenciaQr(
                numeroCuenta = cuenta,
                codigoBanco = banco,
                tipoTransferencia = tipo,
                montoSugerido = monto,
                descripcion = descripcion,
                telefono = telefono
            )
        )
    }

    private fun parseTransferencia(partes: List<String>): ScanResult {
        if (partes.size < 5) return ScanResult.Error("Formato QR incompleto")

        val cuenta = partes.getOrNull(1).orEmpty().trim()
        val banco = partes.getOrNull(2).orEmpty().trim()
        val tipo = partes.getOrNull(3).orEmpty().trim().ifEmpty { "NATIONAL" }
        val monto = partes.getOrNull(4).orEmpty().trim().ifEmpty { null }

        if (cuenta.isEmpty() || banco.isEmpty()) {
            return ScanResult.Error("Faltan datos de cuenta o banco")
        }

        var descripcion: String? = null
        var telefono: String? = null

        var i = 5
        while (i < partes.size) {
            val valor = partes[i].trim()
            when (valor.uppercase()) {
                "REF", "REFERENCIA", "CONCEPTO", "DETALLE" -> {
                    if (i + 1 < partes.size) {
                        descripcion = partes[i + 1].trim().ifEmpty { null }
                        i += 2
                    } else {
                        i += 1
                    }
                }
                "TEL", "TELEFONO", "TELÉFONO", "CELULAR" -> {
                    if (i + 1 < partes.size) {
                        telefono = partes[i + 1].trim().ifEmpty { null }
                        i += 2
                    } else {
                        i += 1
                    }
                }
                else -> {
                    if (descripcion == null) descripcion = valor.ifEmpty { null }
                    else if (telefono == null) telefono = valor.ifEmpty { null }
                    i += 1
                }
            }
        }

        return ScanResult.Success(
            TransferenciaQr(
                numeroCuenta = cuenta,
                codigoBanco = banco,
                tipoTransferencia = tipo,
                montoSugerido = monto,
                descripcion = descripcion,
                telefono = telefono
            )
        )
    }
}
