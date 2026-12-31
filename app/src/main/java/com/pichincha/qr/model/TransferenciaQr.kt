package com.pichincha.qr.model

/** Datos esenciales que un QR de transferencia Pichincha puede contener. */
data class TransferenciaQr(
    /** Número de cuenta beneficiaria (ej. 1234567890123456789). */
    val numeroCuenta: String,
    /** Código bancario / identificación del banco (ej. "017" para Pichincha Ecuador). */
    val codigoBanco: String,
    /** Tipo de transferencia: "NATIONAL", "INTERBANCARIA", "EXTERIOR", "COBRO". */
    val tipoTransferencia: String,
    /** Monto sugerido o fijo (solo para QR dinámicos); null si el monto es libre. */
    val montoSugerido: String? = null,
    /** Descripción o referencia del pago. */
    val descripcion: String? = null,
    /** Número de teléfono asociado (para QR Deuna / pagos por celular). */
    val telefono: String? = null,
    /** Documento de identidad del beneficiario (opcional). */
    val documentoIdentidad: String? = null,
    /** Fecha de emisión del QR (opcional). */
    val fechaEmision: String? = null
) {
    /** Indica si este QR es para recibir dinero (cobro). */
    val esParaCobrar: Boolean
        get() = tipoTransferencia.contains("COBRO", ignoreCase = true)

    /** Nombre legible del tipo de transferencia. */
    val tipoLegible: String
        get() = when (tipoTransferencia.uppercase()) {
            "NATIONAL", "NACIONAL" -> "Nacional (Pichincha)"
            "INTERBANCARIA" -> "Interbancaria"
            "EXTERIOR" -> "Al exterior"
            "COBRO" -> "QR Deuna (cobro)"
            else -> tipoTransferencia
        }

    /** Nombre legible del banco según su código. */
    val nombreBanco: String
        get() = when (codigoBanco.trim()) {
            "017" -> "Banco Pichincha"
            else -> "Código $codigoBanco"
        }

    /** Texto resumido para mostrar al usuario. */
    fun resumido(): String = buildString {
        appendLine("Cuenta: $numeroCuenta")
        appendLine("Banco: $codigoBanco ($nombreBanco)")
        appendLine("Tipo: $tipoLegible")
        appendLine("Monto: ${montoSugerido ?: "No indicado (lo ingresa quien paga)"}")
        descripcion?.let { appendLine("Referencia: $it") }
        telefono?.let { appendLine("Teléfono: $it") }
    }.trim()
}

/** Resultado del escaneo de un QR de transferencia. */
sealed class ScanResult {
    /** Éxito: los datos del QR fueron decodificados correctamente. */
    data class Success(val transferencia: TransferenciaQr) : ScanResult()

    /** Error: el QR no fue reconocido o los datos son inválidos. */
    data class Error(val mensaje: String) : ScanResult()

    /** El QR fue escaneado pero no corresponde a una transferencia Pichincha válida. */
    data class NotTransferencia(val contenidoBruto: String) : ScanResult()
}
