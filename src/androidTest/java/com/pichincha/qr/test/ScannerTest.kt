package com.pichincha.qr.test

import com.pichincha.qr.model.ScanResult
import com.pichincha.qr.model.TransferenciaQr
import com.pichincha.qr.scanner.QrScannerInteractor
import org.junit.Assert.assertEquals
import org.junit.Test

class ScannerTest {

    private val interactor = QrScannerInteractor()

    @Test
    fun test_qr_deuna_cobro() {
        val texto = "PCH:1234567890123456789:017:COBRO:200.00:Ref:Mesada:TEL:0991234567"
        val result = interactor.simularEscaneo(texto)

        assert(result is ScanResult.Success)
        val t = (result as ScanResult.Success).transferencia
        assert(t.numeroCuenta == "1234567890123456789")
        assert(t.codigoBanco == "017")
        assert(t.tipoTransferencia == "COBRO")
        assert(t.montoSugerido == "200.00")
        assert(t.descripcion == "Mesada")
        assert(t.telefono == "0991234567")
        assert(t.esParaCobrar)
    }

    @Test
    fun test_qr_transferencia_nacional() {
        val texto = "TRANSFER:9876543210987654321:017:NATIONAL:50.00:Factura123"
        val result = interactor.simularEscaneo(texto)

        assert(result is ScanResult.Success)
        val t = (result as ScanResult.Success).transferencia
        assert(t.numeroCuenta == "9876543210987654321")
        assert(t.codigoBanco == "017")
        assert(t.tipoTransferencia == "NATIONAL")
        assert(t.montoSugerido == "50.00")
        assert(t.descripcion == "Factura123")
        !t.esParaCobrar
    }

    @Test
    fun test_qr_desconocido() {
        val texto = "CONTENIDO ALEATORIO DEL QR"
        val result = interactor.simularEscaneo(texto)

        assert(result is ScanResult.NotTransferencia)
        assert((result as ScanResult.NotTransferencia).contenidoBruto == texto)
    }
}