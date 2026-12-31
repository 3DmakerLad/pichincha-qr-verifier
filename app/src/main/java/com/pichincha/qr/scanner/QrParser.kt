package com.pichincha.qr.scanner

import com.pichincha.qr.model.CampoQr
import com.pichincha.qr.model.ScanResult
import com.pichincha.qr.model.TransferenciaQr
import java.net.URLDecoder

/**
 * Decodifica el texto de un QR de transferencia Pichincha/Deuna.
 *
 * No rechaza contenidos desconocidos: si no reconoce un formato estructurado,
 * devuelve [ScanResult.Raw] con el texto completo leído y los datos que haya podido detectar.
 *
 * Formatos soportados:
 *  - JSON con campos de cuenta/banco/monto/concepto...
 *  - Pares clave=valor (&, ;, |, saltos de línea) o "Etiqueta: valor"
 *  - URL con parámetros (?cuenta=...&monto=...)
 *  - QR estándar EMVCo (empieza con 000201)
 *  - Formato posicional: PCH:cuenta:banco:COBRO:monto:Ref:desc:TEL:tel
 *  - Formato posicional: TRANSFER:cuenta:banco:tipo:monto:referencia
 */
object QrParser {

    fun parse(textoQr: String): ScanResult {
        val texto = textoQr.trim()
        if (texto.isEmpty()) return ScanResult.Error("El QR está vacío")

        // 1) JSON
        if (texto.startsWith("{")) {
            val mapa = extraerJson(texto)
            if (mapa.isNotEmpty()) return construir(mapa, texto, "JSON")
        }

        // 2) QR estándar EMVCo
        if (texto.startsWith("000201")) {
            val mapa = parseEmvco(texto)
            if (mapa.isNotEmpty()) return construir(mapa, texto, "EMVCo")
        }

        // 3) URL con parámetros
        if (texto.startsWith("http://", ignoreCase = true) ||
            texto.startsWith("https://", ignoreCase = true)
        ) {
            val mapa = LinkedHashMap<String, String>()
            val consulta = texto.substringAfter('?', "")
            if (consulta.isNotEmpty()) {
                mapa.putAll(parsePares(consulta.substringBefore('#'), "&", "=", decodificar = true))
            }
            val fragmento = texto.substringAfter('#', "")
            if (fragmento.contains('?')) {
                mapa.putAll(parsePares(fragmento.substringAfter('?'), "&", "=", decodificar = true))
            }
            if (mapa.isNotEmpty()) {
                if (mapa.size == 1) {
                    val unico = mapa.values.first()
                    if (unico.length >= 12 && unico != texto) {
                        val interno = parse(unico)
                        if (interno is ScanResult.Success) return interno.copy(contenidoBruto = texto)
                    }
                }
                return construir(mapa, texto, "URL")
            }
            return ScanResult.Raw(texto, listOf(CampoQr("Enlace", texto)))
        }

        // 4) Formato posicional PCH / TRANSFER
        val partes = texto.split(":")
        val prefijo = partes[0].trim().uppercase()
        if (prefijo == "PCH" || prefijo == "COBRO") return parseCobro(partes, texto)
        if (prefijo == "TRANSFER") return parseTransferencia(partes, texto)

        // 5) Pares clave=valor o "Etiqueta: valor"
        val pares = parseClaveValor(texto)
        if (pares.isNotEmpty()) return construir(pares, texto, "clave-valor")

        // 6) Contenido codificado en Base64 (posible payload de la app bancaria)
        val decodificado = intentarBase64(texto)
        if (decodificado != null) {
            val interno = parse(decodificado)
            if (interno is ScanResult.Success) return interno.copy(contenidoBruto = texto)
            if (interno is ScanResult.Raw) {
                return ScanResult.Raw(
                    contenido = texto,
                    campos = listOf(CampoQr("Contenido decodificado", decodificado)) + interno.campos
                )
            }
        }

        // 7) Texto libre: mostrar el contenido y lo que se pueda detectar
        return ScanResult.Raw(texto, heuristicas(texto))
    }

    // ---------------------------------------------------------------------
    // Base64
    // ---------------------------------------------------------------------

    private fun intentarBase64(texto: String): String? {
        val limpio = texto.trim()
        if (limpio.length < 16) return null
        if (!Regex("^[A-Za-z0-9+/_\\-]+={0,2}$").matches(limpio)) return null
        val variantes = listOf(
            java.util.Base64.getDecoder(),
            java.util.Base64.getUrlDecoder()
        )
        val conRelleno = if (limpio.length % 4 == 0) limpio else limpio + "=".repeat(4 - limpio.length % 4)
        for (decoder in variantes) {
            try {
                val bytes = decoder.decode(conRelleno)
                if (bytes.size < 8) continue
                val cadena = String(bytes, Charsets.UTF_8)
                val imprimibles = cadena.count { it.isLetterOrDigit() || it.isWhitespace() || it in "{}[]:,\".=_/|;&?@-+()$%" }
                if (imprimibles.toDouble() / cadena.length < 0.85) continue
                if (cadena.any { it == '{' || it == ':' || it == '=' || it == '|' || it == ';' || it == '?' }) {
                    return cadena
                }
            } catch (_: Exception) {
                // No es Base64 válido; se intenta la siguiente variante.
            }
        }
        return null
    }

    // ---------------------------------------------------------------------
    // Construcción de TransferenciaQr a partir de un mapa de campos
    // ---------------------------------------------------------------------

    private fun construir(mapa: Map<String, String>, textoOriginal: String, origen: String): ScanResult {
        var cuenta = ""
        var banco = ""
        var tipo = ""
        var monto: String? = null
        var descripcion: String? = null
        var telefono: String? = null
        var nombre: String? = null
        var documento: String? = null
        var fecha: String? = null
        val extras = ArrayList<CampoQr>()
        val vistos = HashSet<String>()

        for ((claveOriginal, valorOriginal) in mapa) {
            val valor = valorOriginal.trim()
            if (valor.isEmpty()) continue
            val clave = normalizar(claveOriginal)
            if (!vistos.add(clave)) continue
            when (clave) {
                "cuenta", "numerocuenta", "numerodecuenta", "cuentadestino", "cuentadestinatario",
                "cuentabeneficiaria", "cuentabancaria", "cta", "destino", "account", "accountnumber",
                "cuentahabiente", "numerocuentadestino", "nrocuenta" -> if (cuenta.isEmpty()) cuenta = valor

                "banco", "codigobanco", "codbanco", "bancodestino", "entidad", "fi", "institucion",
                "bank", "codigofi", "bancoemisor", "bancobeneficiario" -> if (banco.isEmpty()) banco = valor

                "tipo", "tipotransferencia", "tipooperacion", "operacion", "tipopago", "type" ->
                    if (tipo.isEmpty()) tipo = valor

                "monto", "importe", "valor", "amount", "montosugerido", "montofijo", "total", "precio" ->
                    if (monto == null) monto = valor

                "concepto", "referencia", "descripcion", "detalle", "motivo", "ref", "glosa",
                "observacion", "desc", "reference", "label", "mensaje", "asunto" ->
                    if (descripcion == null) descripcion = valor

                "nombre", "nombredestinatario", "nombredestino", "titular", "beneficiario",
                "nombredelbeneficiario", "nombredelcomercio", "comercio", "merchant", "merchantname",
                "nombrecomercio", "razonsocial", "nombrecliente", "nombrebeneficiario", "nombredebeneficiario" ->
                    if (nombre == null) nombre = valor

                "telefono", "tel", "celular", "movil", "phone", "telefonodestino", "telefonobeneficiario" ->
                    if (telefono == null) telefono = valor

                "documento", "cedula", "ruc", "identificacion", "dni", "documentoidentidad", "ci" ->
                    if (documento == null) documento = valor

                "fecha", "fechaemision", "fechaexpiracion", "fechavencimiento", "expiration", "date" ->
                    if (fecha == null) fecha = valor

                "moneda", "currency" -> extras.add(CampoQr("Moneda", nombreMoneda(valor)))

                else -> extras.add(CampoQr(etiquetaBonita(claveOriginal), valor))
            }
        }

        val hayDatos = cuenta.isNotEmpty() ||
            (monto != null && (nombre != null || descripcion != null))

        if (hayDatos) {
            val tipoFinal = tipo.ifEmpty { if (origen == "EMVCo") "QR" else "QR" }
            return ScanResult.Success(
                transferencia = TransferenciaQr(
                    numeroCuenta = cuenta,
                    codigoBanco = banco,
                    tipoTransferencia = tipoFinal,
                    montoSugerido = monto,
                    descripcion = descripcion,
                    telefono = telefono,
                    documentoIdentidad = documento,
                    fechaEmision = fecha,
                    nombreBeneficiario = nombre,
                    datosExtra = extras
                ),
                contenidoBruto = textoOriginal
            )
        }

        // Sin datos suficientes: mostrar como contenido leído con los campos detectados
        val campos = ArrayList<CampoQr>()
        if (cuenta.isNotEmpty()) campos.add(CampoQr("Cuenta", cuenta))
        if (banco.isNotEmpty()) campos.add(CampoQr("Banco", banco))
        if (monto != null) campos.add(CampoQr("Monto", monto))
        if (nombre != null) campos.add(CampoQr("Nombre", nombre))
        if (descripcion != null) campos.add(CampoQr("Referencia", descripcion))
        if (telefono != null) campos.add(CampoQr("Teléfono", telefono))
        if (documento != null) campos.add(CampoQr("Documento", documento))
        if (fecha != null) campos.add(CampoQr("Fecha", fecha))
        if (tipo.isNotEmpty()) campos.add(CampoQr("Tipo", tipo))
        campos.addAll(extras)

        if (campos.isEmpty()) {
            return ScanResult.Raw(textoOriginal, heuristicas(textoOriginal))
        }
        return ScanResult.Raw(textoOriginal, campos)
    }

    // ---------------------------------------------------------------------
    // Formatos posicionales PCH / TRANSFER
    // ---------------------------------------------------------------------

    private fun parseCobro(partes: List<String>, texto: String): ScanResult {
        if (partes.size < 5) return ScanResult.Raw(texto, heuristicas(texto))

        val cuenta = partes.getOrNull(1).orEmpty().trim()
        val banco = partes.getOrNull(2).orEmpty().trim()
        val tipo = partes.getOrNull(3).orEmpty().trim().ifEmpty { "COBRO" }
        val monto = partes.getOrNull(4).orEmpty().trim().ifEmpty { null }

        if (cuenta.isEmpty() && banco.isEmpty()) return ScanResult.Raw(texto, heuristicas(texto))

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
            transferencia = TransferenciaQr(
                numeroCuenta = cuenta,
                codigoBanco = banco,
                tipoTransferencia = tipo,
                montoSugerido = monto,
                descripcion = descripcion,
                telefono = telefono
            ),
            contenidoBruto = texto
        )
    }

    private fun parseTransferencia(partes: List<String>, texto: String): ScanResult {
        if (partes.size < 5) return ScanResult.Raw(texto, heuristicas(texto))

        val cuenta = partes.getOrNull(1).orEmpty().trim()
        val banco = partes.getOrNull(2).orEmpty().trim()
        val tipo = partes.getOrNull(3).orEmpty().trim().ifEmpty { "NATIONAL" }
        val monto = partes.getOrNull(4).orEmpty().trim().ifEmpty { null }

        if (cuenta.isEmpty() && banco.isEmpty()) return ScanResult.Raw(texto, heuristicas(texto))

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
            transferencia = TransferenciaQr(
                numeroCuenta = cuenta,
                codigoBanco = banco,
                tipoTransferencia = tipo,
                montoSugerido = monto,
                descripcion = descripcion,
                telefono = telefono
            ),
            contenidoBruto = texto
        )
    }

    // ---------------------------------------------------------------------
    // JSON (extractor simple sin dependencias externas)
    // ---------------------------------------------------------------------

    private val patronJson = Regex(
        "\"([^\"]+)\"\\s*:\\s*(?:\"((?:[^\"\\\\]|\\\\.)*)\"|(-?\\d+(?:\\.\\d+)?))"
    )

    private fun extraerJson(texto: String): Map<String, String> {
        val mapa = LinkedHashMap<String, String>()
        for (m in patronJson.findAll(texto)) {
            val clave = m.groupValues[1]
            val valor = if (m.groupValues[2].isNotEmpty()) {
                m.groupValues[2].replace("\\\"", "\"").replace("\\\\", "\\")
            } else {
                m.groupValues[3]
            }
            if (valor.isNotBlank() && !mapa.containsKey(clave)) mapa[clave] = valor
        }
        return mapa
    }

    // ---------------------------------------------------------------------
    // Pares clave=valor / Etiqueta: valor
    // ---------------------------------------------------------------------

    private fun parsePares(
        texto: String,
        separadorPar: String,
        separadorValor: String,
        decodificar: Boolean
    ): Map<String, String> {
        val mapa = LinkedHashMap<String, String>()
        for (trozo in texto.split(separadorPar)) {
            val t = trozo.trim().removePrefix("?").trim()
            if (t.isEmpty()) continue
            val idx = t.indexOf(separadorValor)
            if (idx <= 0) continue
            val clave = t.substring(0, idx).trim()
            var valor = t.substring(idx + separadorValor.length).trim()
            if (decodificar) {
                valor = decodificarUrl(valor)
            }
            if (clave.isNotEmpty() && valor.isNotEmpty()) mapa[clave] = valor
        }
        return mapa
    }

    private fun parseClaveValor(texto: String): Map<String, String> {
        // Pares k=v separados por &, ;, | o saltos de línea
        for (sep in listOf("&", ";", "|", "\n")) {
            if (!texto.contains(sep)) continue
            val detectados = parsePares(texto, sep, "=", decodificar = false)
            if (detectados.size >= 2) return detectados
        }

        // Líneas "Etiqueta: valor"
        val lineas = texto.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
        if (lineas.size >= 2) {
            val etiquetados = LinkedHashMap<String, String>()
            for (linea in lineas) {
                val idx = linea.indexOf(':')
                if (idx > 0 && idx < linea.length - 1) {
                    etiquetados[linea.substring(0, idx).trim()] = linea.substring(idx + 1).trim()
                } else {
                    etiquetados.clear()
                    break
                }
            }
            if (etiquetados.size >= 2) return etiquetados
        }
        return emptyMap()
    }

    private fun decodificarUrl(valor: String): String = try {
        URLDecoder.decode(valor, "UTF-8")
    } catch (_: Exception) {
        valor
    }

    // ---------------------------------------------------------------------
    // EMVCo (QR de pagos estándar)
    // ---------------------------------------------------------------------

    private fun parseTlv(texto: String): List<Pair<String, String>>? {
        var i = 0
        val resultado = ArrayList<Pair<String, String>>()
        while (i < texto.length) {
            if (i + 4 > texto.length) return null
            val tag = texto.substring(i, i + 2)
            if (!tag.all { it.isDigit() }) return null
            val largo = texto.substring(i + 2, i + 4).toIntOrNull() ?: return null
            i += 4
            if (i + largo > texto.length) return null
            resultado.add(tag to texto.substring(i, i + largo))
            i += largo
        }
        return resultado.ifEmpty { null }
    }

    private fun parseEmvco(texto: String): Map<String, String> {
        val nivel1 = parseTlv(texto) ?: return emptyMap()
        val dirs = LinkedHashMap<String, String>()
        for ((tag, valor) in nivel1) if (!dirs.containsKey(tag)) dirs[tag] = valor
        if (!dirs.containsKey("00")) return emptyMap()

        val out = LinkedHashMap<String, String>()

        // Información de cuenta del comercio/beneficiario (tags 26 a 51)
        for (n in 26..51) {
            val tag = n.toString().padStart(2, '0')
            val valor = dirs[tag] ?: continue
            val sub = parseTlv(valor) ?: continue
            for ((subTag, subValor) in sub) {
                val v = subValor.trim()
                if (v.isEmpty()) continue
                when {
                    subTag == "00" -> out.putIfAbsent("Entidad", v)
                    v.all { it.isDigit() } && v.length in 6..24 -> out.putIfAbsent("Cuenta", v)
                    v.contains('@') -> out.putIfAbsent("Correo", v)
                    v.startsWith("http", ignoreCase = true) -> out.putIfAbsent("Enlace", v)
                    else -> out.putIfAbsent("Dato $tag-$subTag", v)
                }
            }
        }

        dirs["53"]?.toIntOrNull()?.let { out["Moneda"] = codigoMoneda(it) }
        dirs["54"]?.let { out.putIfAbsent("Monto", it) }
        dirs["58"]?.let { out.putIfAbsent("País", it) }
        dirs["59"]?.let { out.putIfAbsent("Nombre", it) }
        dirs["60"]?.let { out.putIfAbsent("Ciudad", it) }

        // Datos adicionales (tag 62)
        dirs["62"]?.let { adicionales ->
            parseTlv(adicionales)?.forEach { (subTag, subValor) ->
                val etiqueta = when (subTag) {
                    "01", "05" -> "Referencia"
                    "07" -> "Etiqueta"
                    "08" -> "Concepto"
                    else -> "Dato 62-$subTag"
                }
                out.putIfAbsent(etiqueta, subValor)
            }
        }

        return out
    }

    private fun codigoMoneda(codigo: Int): String = when (codigo) {
        840 -> "USD"
        218 -> "ECS"
        else -> codigo.toString()
    }

    private fun nombreMoneda(valor: String): String = when (valor.trim().uppercase()) {
        "840" -> "USD"
        "218" -> "ECS"
        else -> valor.trim()
    }

    // ---------------------------------------------------------------------
    // Heurísticas para texto libre
    // ---------------------------------------------------------------------

    private fun heuristicas(texto: String): List<CampoQr> {
        val campos = ArrayList<CampoQr>()

        Regex("(?<!\\d)(09\\d{8}|\\+?5939\\d{8})(?!\\d)").find(texto)?.let {
            campos.add(CampoQr("Posible teléfono", it.value))
        }
        Regex("(?<![\\d.,])\\$?\\s?(\\d{1,6}[.,]\\d{2})(?![\\d.,])").find(texto)?.let {
            campos.add(CampoQr("Posible monto", it.groupValues[1]))
        }
        Regex("(?<!\\d)(\\d{8,24})(?!\\d)").findAll(texto)
            .map { it.value }
            .firstOrNull { !it.startsWith("09") || it.length > 10 }
            ?.let { campos.add(CampoQr("Posible cuenta", it)) }

        // Si el texto viene separado por |, ; o saltos de línea, listar cada parte.
        if (campos.isEmpty()) {
            val separador = listOf("|", ";", "\n").firstOrNull { texto.contains(it) }
            if (separador != null) {
                texto.split(separador)
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .forEachIndexed { i, parte ->
                        campos.add(CampoQr("Dato ${i + 1}", parte))
                    }
            }
        }

        return campos
    }

    // ---------------------------------------------------------------------
    // Utilidades de texto
    // ---------------------------------------------------------------------

    private fun normalizar(clave: String): String =
        clave.trim().lowercase()
            .replace("á", "a").replace("é", "e").replace("í", "i")
            .replace("ó", "o").replace("ú", "u").replace("ü", "u")
            .replace("_", "").replace("-", "").replace(" ", "").replace(".", "")

    private fun etiquetaBonita(clave: String): String =
        clave.trim().replace('_', ' ').replace('-', ' ')
            .split(" ").filter { it.isNotEmpty() }
            .joinToString(" ") { palabra ->
                palabra.replaceFirstChar { it.uppercase() }
            }
}
