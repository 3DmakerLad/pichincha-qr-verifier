package com.pichincha.qr

import com.pichincha.qr.model.ScanResult
import com.pichincha.qr.scanner.QrParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class QrParserTest {

    @Test
    fun qrDeunaCobro() {
        val texto = "PCH:1234567890123456789:017:COBRO:200.00:Ref:Mesada:TEL:0991234567"
        val result = QrParser.parse(texto)

        assertTrue(result is ScanResult.Success)
        val t = (result as ScanResult.Success).transferencia
        assertEquals("1234567890123456789", t.numeroCuenta)
        assertEquals("017", t.codigoBanco)
        assertEquals("COBRO", t.tipoTransferencia)
        assertEquals("200.00", t.montoSugerido)
        assertEquals("Mesada", t.descripcion)
        assertEquals("0991234567", t.telefono)
        assertTrue(t.esParaCobrar)
    }

    @Test
    fun qrTransferenciaNacional() {
        val texto = "TRANSFER:9876543210987654321:017:NATIONAL:50.00:Factura123"
        val result = QrParser.parse(texto)

        assertTrue(result is ScanResult.Success)
        val t = (result as ScanResult.Success).transferencia
        assertEquals("9876543210987654321", t.numeroCuenta)
        assertEquals("017", t.codigoBanco)
        assertEquals("NATIONAL", t.tipoTransferencia)
        assertEquals("50.00", t.montoSugerido)
        assertEquals("Factura123", t.descripcion)
        assertEquals(null, t.telefono)
        assertTrue(!t.esParaCobrar)
    }

    @Test
    fun qrDesconocidoNoDaError() {
        val texto = "CONTENIDO ALEATORIO DEL QR"
        val result = QrParser.parse(texto)

        assertTrue(result is ScanResult.Raw)
        assertEquals(texto, (result as ScanResult.Raw).contenido)
    }

    @Test
    fun qrVacioDevuelveError() {
        val result = QrParser.parse("   ")
        assertTrue(result is ScanResult.Error)
    }

    @Test
    fun qrMontoVacioEsMontoLibre() {
        val texto = "PCH:1234567890123456789:017:COBRO::Ref:Mesada"
        val result = QrParser.parse(texto)

        assertTrue(result is ScanResult.Success)
        val t = (result as ScanResult.Success).transferencia
        assertEquals(null, t.montoSugerido)
        assertEquals("Mesada", t.descripcion)
    }

    @Test
    fun qrClaveValor() {
        val texto = "cuenta=1234567890123456789&banco=017&monto=25.50&concepto=Servicio"
        val result = QrParser.parse(texto)

        assertTrue(result is ScanResult.Success)
        val t = (result as ScanResult.Success).transferencia
        assertEquals("1234567890123456789", t.numeroCuenta)
        assertEquals("017", t.codigoBanco)
        assertEquals("25.50", t.montoSugerido)
        assertEquals("Servicio", t.descripcion)
    }

    @Test
    fun qrJson() {
        val texto = """{"cuenta":"1234567890123456789","banco":"017","monto":"100.00","concepto":"Almuerzo","telefono":"0991234567","nombre":"Juan Perez"}"""
        val result = QrParser.parse(texto)

        assertTrue(result is ScanResult.Success)
        val t = (result as ScanResult.Success).transferencia
        assertEquals("1234567890123456789", t.numeroCuenta)
        assertEquals("017", t.codigoBanco)
        assertEquals("100.00", t.montoSugerido)
        assertEquals("Almuerzo", t.descripcion)
        assertEquals("0991234567", t.telefono)
        assertEquals("Juan Perez", t.nombreBeneficiario)
    }

    @Test
    fun qrUrlConParametros() {
        val texto = "https://www.pichincha.com/pagar?cuenta=1234567890123456789&monto=10.00&referencia=Cafe"
        val result = QrParser.parse(texto)

        assertTrue(result is ScanResult.Success)
        val t = (result as ScanResult.Success).transferencia
        assertEquals("1234567890123456789", t.numeroCuenta)
        assertEquals("10.00", t.montoSugerido)
        assertEquals("Cafe", t.descripcion)
    }

    @Test
    fun qrEmvco() {
        val texto = "000201" +
            "010212" +
            "26400013com.pichincha01191234567890123456789" +
            "5303840" +
            "540512.50" +
            "5802EC" +
            "5906TIENDA" +
            "62110507Factura"
        val result = QrParser.parse(texto)

        assertTrue(result is ScanResult.Success)
        val t = (result as ScanResult.Success).transferencia
        assertEquals("1234567890123456789", t.numeroCuenta)
        assertEquals("12.50", t.montoSugerido)
        assertEquals("Factura", t.descripcion)
        assertEquals("TIENDA", t.nombreBeneficiario)
    }

    @Test
    fun qrBase64ConJson() {
        val json = """{"cuenta":"1234567890123456789","monto":"5.00","concepto":"Prueba"}"""
        val texto = Base64.getEncoder().encodeToString(json.toByteArray(Charsets.UTF_8))
        val result = QrParser.parse(texto)

        assertTrue(result is ScanResult.Success)
        val t = (result as ScanResult.Success).transferencia
        assertEquals("1234567890123456789", t.numeroCuenta)
        assertEquals("5.00", t.montoSugerido)
        assertEquals("Prueba", t.descripcion)
        assertEquals(texto, (result as ScanResult.Success).contenidoBruto)
    }

    @Test
    fun qrOnlinePichinchaDeuna() {
        val texto = "ONLINE: BP_TO_DEUNA:Banco Pichincha:Alember Elias Andrade Jimenez" +
            ":2214501720:DeUna:Maykel Antonio Lopez Mora:******9095:100.00:1798434000" +
            ":51432f26-27fe-4de7-ad4c-d43b0e062fbf:226187371" +
            ":8c1b904a9d44006599b7860fa88b2ae0e25fa02fbedd382a704ae036a1b" +
            "2162e32282b25013880f69c14589546ccfdf08eab355331a68237abbc60fc135aea0a"
        val result = QrParser.parse(texto)

        assertTrue(result is ScanResult.Success)
        val t = (result as ScanResult.Success).transferencia
        assertEquals("BP_TO_DEUNA", t.tipoTransferencia)
        assertEquals("Banco Pichincha → DeUna", t.tipoLegible)
        assertEquals("Alember Elias Andrade Jimenez", t.nombreOrdenante)
        assertEquals("2214501720", t.cuentaOrdenante)
        assertEquals("Banco Pichincha", t.bancoOrdenante)
        assertEquals("Maykel Antonio Lopez Mora", t.nombreBeneficiario)
        assertEquals("******9095", t.numeroCuenta)
        assertEquals("DeUna", t.codigoBanco)
        assertEquals("100.00", t.montoSugerido)
        assertEquals("226187371", t.numeroOperacion)
        assertTrue(t.fechaEmision != null)
        // La firma/hash largo no debe mostrarse como dato adicional.
        assertTrue(t.datosExtra.isEmpty())
    }

    @Test
    fun qrTextoPlanoConDatosSueltos() {
        val texto = "Pago 150.00 al 0991234567 cuenta 1234567890123456789"
        val result = QrParser.parse(texto)

        assertTrue(result is ScanResult.Raw)
        val raw = result as ScanResult.Raw
        assertEquals(texto, raw.contenido)
        assertTrue(raw.campos.any { it.valor == "150.00" })
        assertTrue(raw.campos.any { it.valor == "0991234567" })
        assertTrue(raw.campos.any { it.valor == "1234567890123456789" })
    }
}
