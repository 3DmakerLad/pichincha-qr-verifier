package com.pichincha.qr.model

/** Datos esenciales que un QR de transferencia Pichincha puede contener. */
data class TransferenciaQr(

    /** Número de cuenta beneficiaria (ej. 1234567890123456789). */
    val numeroCuenta: String,

    /** Código bancario / identificación del banco (ej. "017" para Pichincha Ecuador). */
    val codigoBanco: String,

    /** Tipo de transferencia: "NATIONAL", "INTERBANCARIA", "EXTERIOR". */
    val tipoTransferencia: String,

    /** Monto sugerido o fijo (solo para QR dinámicos); null si el monto es libre. */
    val montoSugerido: String?,

    /** Descripción o referencia del pago (ej. "Factura N° 123", "Transferencia de mesada"). */
    val descripcion: String?,

    /** Número de teléfono asociado (para QR Deuna / pagos por celular). */
    val telefono: String?,

    /** CUIT/CUIL/Cédula del beneficiario (opcional). */
    val documentoIdentidad: String?,

    /** Fecha de emisión del QR (opcional). */
    val fechaEmision: String?

) {
    /** Indica si este QR es para recibir dinero (cobro). */
    val esParaCobrar: Boolean
        get() = !tipoTransferencia.isNullOrEmpty() && tipoTransferencia.contains("COBRO", ignoreCase = true)

    /** Devuelve un texto resumido para mostrar al usuario. */
    resumido(): String {
        val partes = mutableListOf<String>()
        partes.add("Cuenta: $numeroCuenta")
        partes.add("Banco: $codigoBanco")
        if (montoSugerido != null) partes.add("Monto: $montoSugerido")
        if (descripcion != null) partes.add("Referencia: $descripcion")
        if (telefono != null) partes.add("Teléfono: $telefono")
        partes.joinToString("\n ")
    }

    /** Nombre legible del tipo de transferencia. */
    private val tipoLegible: String
        get() = when (tipoTransferencia?.uppercase()) {
            "NATIONAL" -> "Nacional (Pichincha)"
            "INTERBANCARIA" -> "Interbancaria"
            "EXTERIOR" -> "Al exterior"
            "COBRO" -> "QR Deuna (cobro)"
            else -> tipoTransferencia
        }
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