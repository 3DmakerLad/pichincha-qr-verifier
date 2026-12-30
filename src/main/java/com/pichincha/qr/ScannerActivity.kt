package com.pichincha.qr

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import java.util.concurrentExecutor

/**
 * Activity para escanear códigos QR de transferencias Pichincha.
 * Usa la cámara del dispositivo y ML Kit para decodificar los QR.
 */
class ScannerActivity : AppCompatActivity() {

    private lateinit var previewView: PreviewView
    private lateinit var resultTextView: android.widget.TextView
    private lateinit var retryButton: android.widget.Button

    // Contract para el resultado
    private val scannerLauncher = registerForActivityResult(
        ActivityResultContracts.ActivityResult()
    ) { result ->
        // Manejar resultado si es necesario
    }

    /** Permiso de cámara */
    private val REQUEST_CAMERA_PERMISSION = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_scanner)

        initViews()
        checkCameraPermission()
    }

    private fun initViews() {
        previewView = findViewById(R.id.previewView)
        resultTextView = findViewById(R.id.tvResult)
        retryButton = findViewById(R.id.btnRetry)

        retryButton.setOnClickListener {
            startCamera()
            resultTextView.visibility = android.view.View.GONE
            retryButton.visibility = android.view.View.GONE
        }
    }

    /** Solicitar y verificar permiso de cámara */
    private fun checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                arrayOf(Manifest.permission.CAMERA),
                REQUEST_CAMERA_PERMISSION
            )
        } else {
            startCamera()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_CAMERA_PERMISSION) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startCamera()
            } else {
                Toast.makeText(this, "Se necesita el permiso de cámara", Toast.LENGTH_LONG).show()
                finish()
            }
        }
    }

    /** Inicializar y iniciar la cámara con ML Kit */
    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener {
            // Get the PreviewProvider binding use case provider
            val cameraProvider: ProcessCameraProvider = it

            // Preview
            val preview = Preview.Builder()
                .setTargetResolution(PreviewResolutionProvider.Request.Builder().setTargetRotation(surfaceRotation).build())
                .build()
                .also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

            // Image Analysis - usar ML Kit para barcodes
            val imageAnalysis = ImageAnalysis.Builder()
                .setTargetResolution(PreviewResolutionProvider.Request.Builder().setTargetRotation(surfaceRotation).build())
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            imageAnalysis.setAnalyzer(dispatcher) { image ->
                val mediaImage = image.toMediaImage()
                if (mediaImage != null) {
                    val inputImage = InputImage.fromMediaImage(mediaImage, image.imageInfo?.rotationDegrees!!)
                    scanBarcode(inputImage)
                }
            }

            // Lifecycle-aware stages
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                this as AppCompatActivity, // LifecycleOwner
                CameraSelector.DEFAULT_CAMERA, // Use back camera
                preview,
                imageAnalysis
            )
        }, ContextCompat.getMainExecutor(this))
    }

    /** Escanear código de barras/QR usando ML Kit */
    private fun scanBarcode(inputImage: InputImage) {
        val barcodes = BarcodeScanning.getClient(this).detectInImage(inputImage)
        barcodes.addOnSuccessListener { bars ->
            if (bars.isNotEmpty()) {
                // Tomar el primer código detectado
                val barcode = bars[0]
                val barcodeType = barcode.barcodeType.name
                val rawValue = barcode.rawValue

                // Mostrar resultado
                runOnUiThread {
                    displayResult(rawValue ?: "QR sin contenido", barcodeType)
                }
            } else {
                runOnUiThread {
                    Toast.makeText(this, "No se detectó ningún código QR", Toast.LENGTH_SHORT).show()
                }
            }
        }.addOnFailureListener { e ->
            Log.e("ScannerActivity", "Error al escanear", e)
            Toast.makeText(this, "Error al escanear: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    /** Mostrar el resultado del escaneo */
    private fun displayResult(rawValue: String, barcodeType: String) {
        resultTextView.visibility = android.view.View.VISIBLE
        retryButton.visibility = android.view.View.VISIBLE

        // Parsear el contenido QR a nuestro modelo
        val result = when {
            rawValue?.startsWith("PCH") == true -> {
                // QR Deuna / cobro
                val parts = rawValue.split(":")
                if (parts.size >= 7) {
                    val cuenta = parts[1]
                    val banco = parts[2]
                    val monto = parts[4]
                    val ref = parts[5]
                    val telefono = parts[7]

                    val t = com.pichincha.qr.model.TransferenciaQr(
                        numeroCuenta = cuenta,
                        codigoBanco = banco,
                        tipoTransferencia = "COBRO",
                        montoSugerido = monto,
                        descripcion = ref,
                        telefono = telefono,
                        documentoIdentidad = null,
                        fechaEmision = null
                    )
                    com.pichincha.qr.model.ScanResult.Success(t)
                } else {
                    com.pichincha.qr.model.ScanResult.Error("Formato QR incompleto")
                }
            }
            rawValue?.startsWith("TRANSFER") == true -> {
                // QR de transferencia
                val parts = rawValue.split(":")
                if (parts.size >= 6) {
                    val cuenta = parts[1]
                    val banco = parts[2]
                    val tipo = parts[3]
                    val monto = parts[4]
                    val ref = parts[5]

                    val t = com.pichincha.qr.model.TransferenciaQr(
                        numeroCuenta = cuenta,
                        codigoBanco = banco,
                        tipoTransferencia = tipo,
                        montoSugerido = monto,
                        descripcion = ref,
                        telefono = null,
                        documentoIdentidad = null,
                        fechaEmision = null
                    )
                    com.pichincha.qr.model.ScanResult.Success(t)
                } else {
                    com.pichincha.qr.model.ScanResult.Error("Formato QR incompleto")
                }
            }
            else -> com.pichincha.qr.model.ScanResult.NotTransferencia(rawValue)
        }

        // Mostrar en la UI
        when (result) {
            is com.pichincha.qr.model.ScanResult.Success -> {
                val t = result.transferencia
                val msg = "✅ QR reconocido\n\n" +
                    "Cuenta: ${t.numeroCuenta}\n" +
                    "Banco: ${t.codigoBanco}\n" +
                    "Tipo: ${t.tipoLegible}\n" +
                    "Monto: ${t.montoSugerido}\n" +
                    "Referencia: ${t.descripcion ?: "N/A"}"

                resultTextView.text = msg
                Toast.makeText(this, "QR reconocido exitosamente", Toast.LENGTH_LONG).show()
            }
            is com.pichincha.qr.model.ScanResult.Error -> {
                resultTextView.text = "❌ ${result.mensaje}"
                Toast.makeText(this, result.mensaje, Toast.LENGTH_SHORT).show()
            }
            is com.pichincha.qr.model.ScanResult.NotTransferencia -> {
                resultTextView.text = "⚠️ Este QR no corresponde a una transferencia Pichincha.\n\nContenido: ${result.contenidoBruto}"
                Toast.makeText(this, "QR no reconocido como transferencia Pichincha", Toast.LENGTH_SHORT).show()
            }
        }
    }
}