package com.pichincha.qr

import com.pichincha.qr.model.ScanResult
import com.pichincha.qr.scanner.QrParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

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
    fun qrDesconocido() {
        val texto = "CONTENIDO ALEATORIO DEL QR"
        val result = QrParser.parse(texto)

        assertTrue(result is ScanResult.NotTransferencia)
        assertEquals(texto, (result as ScanResult.NotTransferencia).contenidoBruto)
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
}
