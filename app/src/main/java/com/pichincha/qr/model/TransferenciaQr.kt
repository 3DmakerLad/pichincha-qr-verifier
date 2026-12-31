package com.pichincha.qr.model

/** Campo genérico leído del QR (etiqueta visible + valor). */
data class CampoQr(val etiqueta: String, val valor: String)

/** Datos que un QR de transferencia Pichincha puede contener. */
data class TransferenciaQr(
    /** Número de cuenta beneficiaria (ej. 1234567890123456789). */
    val numeroCuenta: String,
    /** Código bancario o nombre del banco (ej. "017" para Pichincha Ecuador). */
    val codigoBanco: String,
    /** Tipo de transferencia: "NATIONAL", "INTERBANCARIA", "EXTERIOR", "COBRO", "QR". */
    val tipoTransferencia: String,
    /** Monto sugerido o fijo; null si el monto es libre. */
    val montoSugerido: String? = null,
    /** Descripción o referencia del pago. */
    val descripcion: String? = null,
    /** Número de teléfono asociado (QR Deuna / pagos por celular). */
    val telefono: String? = null,
    /** Documento de identidad del beneficiario (opcional). */
    val documentoIdentidad: String? = null,
    /** Fecha de emisión del QR (opcional). */
    val fechaEmision: String? = null,
    /** Nombre del beneficiario o comercio (opcional). */
    val nombreBeneficiario: String? = null,
    /** Otros datos encontrados en el QR que no tienen un campo fijo. */
    val datosExtra: List<CampoQr> = emptyList()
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
            "QR", "" -> "QR de transferencia"
            else -> tipoTransferencia
        }

    /** Nombre legible del banco según su código o texto. */
    val nombreBanco: String
        get() = when {
            codigoBanco.isBlank() -> "No indicado"
            codigoBanco.trim() == "017" -> "Banco Pichincha"
            codigoBanco.trim().all { it.isDigit() } -> "Código ${codigoBanco.trim()}"
            else -> codigoBanco.trim()
        }

    /** Texto resumido para mostrar al usuario. */
    fun resumido(): String = buildString {
        appendLine("Cuenta: ${numeroCuenta.ifBlank { "No indicada" }}")
        appendLine("Banco: ${nombreBanco}")
        appendLine("Tipo: $tipoLegible")
        appendLine("Monto: ${montoSugerido ?: "No indicado (lo ingresa quien paga)"}")
        nombreBeneficiario?.let { appendLine("Nombre: $it") }
        descripcion?.let { appendLine("Referencia: $it") }
        telefono?.let { appendLine("Teléfono: $it") }
    }.trim()
}

/** Resultado del escaneo de un QR. */
sealed class ScanResult {
    /** Se reconocieron datos de transferencia en el QR. */
    data class Success(
        val transferencia: TransferenciaQr,
        val contenidoBruto: String = ""
    ) : ScanResult()

    /** El QR estaba vacío o no se pudo leer. */
    data class Error(val mensaje: String) : ScanResult()

    /** Contenido leído del QR que no tiene un formato estructurado reconocido. */
    data class Raw(
        val contenido: String,
        val campos: List<CampoQr> = emptyList()
    ) : ScanResult()
}
