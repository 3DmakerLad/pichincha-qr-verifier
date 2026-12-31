package com.pichincha.qr

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.pichincha.qr.model.ScanResult
import com.pichincha.qr.scanner.QrParser
import com.pichincha.qr.ui.SplashScreen
import java.util.concurrent.Executors

private val Fondo = Color(0xFF0B0B0B)
private val Dorado = Color(0xFFFFC107)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Dorado,
                    background = Fondo,
                    surface = Color(0xFF161616)
                )
            ) {
                var mostrarSplash by rememberSaveable { mutableStateOf(true) }
                if (mostrarSplash) {
                    SplashScreen(onFinish = { mostrarSplash = false })
                } else {
                    ScannerScreen()
                }
            }
        }
    }
}

@Composable
private fun ScannerScreen() {
    val context = LocalContext.current
    var permisoConcedido by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED
        )
    }
    val lanzadorPermiso = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido -> permisoConcedido = concedido }

    LaunchedEffect(Unit) {
        if (!permisoConcedido) lanzadorPermiso.launch(Manifest.permission.CAMERA)
    }

    var resultado by remember { mutableStateOf<ScanResult?>(null) }
    var ultimoCodigo by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (permisoConcedido) {
            CameraPreview(
                modifier = Modifier.fillMaxSize(),
                activo = resultado == null,
                onQrDetectado = { valor ->
                    if (resultado == null && valor != ultimoCodigo) {
                        ultimoCodigo = valor
                        resultado = QrParser.parse(valor)
                    }
                }
            )

            // Marco guía para apuntar al QR
            if (resultado == null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(250.dp)
                        .border(3.dp, Dorado, RoundedCornerShape(20.dp))
                )
                Text(
                    text = "Apunta la cámara al código QR",
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 48.dp)
                        .background(Color(0x99000000), RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Se necesita permiso de cámara para escanear el QR",
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                Button(onClick = { lanzadorPermiso.launch(Manifest.permission.CAMERA) }) {
                    Text("Permitir cámara")
                }
            }
        }

        resultado?.let { res ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                ResultadoCard(
                    resultado = res,
                    onEscanearOtro = {
                        resultado = null
                        ultimoCodigo = null
                    }
                )
            }
        }
    }
}

@Composable
private fun CameraPreview(
    modifier: Modifier = Modifier,
    activo: Boolean,
    onQrDetectado: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val analizadorEjecutor = remember { Executors.newSingleThreadExecutor() }
    val scanner = remember {
        val opciones = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        BarcodeScanning.getClient(opciones)
    }
    val activoActual by rememberUpdatedState(activo)
    val onDeteccionActual by rememberUpdatedState(onQrDetectado)

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        var proveedor: ProcessCameraProvider? = null

        val listener = Runnable {
            try {
                proveedor = cameraProviderFuture.get()

                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis.setAnalyzer(analizadorEjecutor) { imageProxy ->
                    if (!activoActual) {
                        imageProxy.close()
                        return@setAnalyzer
                    }
                    val mediaImage = imageProxy.image
                    if (mediaImage == null) {
                        imageProxy.close()
                        return@setAnalyzer
                    }
                    val inputImage = InputImage.fromMediaImage(
                        mediaImage,
                        imageProxy.imageInfo.rotationDegrees
                    )
                    scanner.process(inputImage)
                        .addOnSuccessListener { codigos ->
                            val valor = codigos.firstNotNullOfOrNull { it.rawValue }
                            if (valor != null) onDeteccionActual(valor)
                        }
                        .addOnCompleteListener { imageProxy.close() }
                }

                proveedor?.unbindAll()
                proveedor?.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis
                )
            } catch (_: Exception) {
                // Si la cámara falla, se ignora el error y se queda la pantalla de escaneo.
            }
        }

        cameraProviderFuture.addListener(listener, ContextCompat.getMainExecutor(context))

        onDispose {
            try {
                proveedor?.unbindAll()
            } catch (_: Exception) {
            }
            scanner.close()
            analizadorEjecutor.shutdown()
        }
    }

    AndroidView(factory = { previewView }, modifier = modifier)
}

@Composable
private fun ResultadoCard(
    resultado: ScanResult,
    onEscanearOtro: () -> Unit
) {
    var mostrarConfirmacion by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF161616),
        tonalElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            when (resultado) {
                is ScanResult.Success -> {
                    val t = resultado.transferencia
                    Text(
                        text = "✅ Datos de la transferencia",
                        color = Dorado,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(12.dp))
                    val esOnline = !t.nombreOrdenante.isNullOrBlank() || !t.cuentaOrdenante.isNullOrBlank()
                    if (esOnline) {
                        Dato("Tipo", t.tipoLegible)
                        Dato("Monto", t.montoSugerido?.let { "$it USD" } ?: "No indicado")
                        t.nombreOrdenante?.takeIf { it.isNotBlank() }?.let { Dato("Envía", it) }
                        t.bancoOrdenante?.takeIf { it.isNotBlank() }?.let { Dato("Banco origen", it) }
                        t.cuentaOrdenante?.takeIf { it.isNotBlank() }?.let { Dato("Cuenta origen", it) }
                        t.nombreBeneficiario?.takeIf { it.isNotBlank() }?.let { Dato("Recibe", it) }
                        t.codigoBanco.takeIf { it.isNotBlank() }?.let { Dato("Banco destino", it) }
                        Dato("Cuenta destino", t.numeroCuenta.ifBlank { "No indicada" })
                        t.fechaEmision?.takeIf { it.isNotBlank() }?.let { Dato("Fecha", it) }
                        t.numeroOperacion?.takeIf { it.isNotBlank() }?.let { Dato("N.º operación", it) }
                    } else {
                        Dato("Cuenta", t.numeroCuenta.ifBlank { "No indicada" })
                        Dato("Banco", t.codigoBanco.ifBlank { t.nombreBanco })
                        Dato("Tipo", t.tipoLegible)
                        Dato("Monto", t.montoSugerido ?: "No indicado (lo ingresa quien paga)")
                        Dato("Referencia", t.descripcion ?: "No indicada")
                        t.nombreBeneficiario?.takeIf { it.isNotBlank() }?.let { Dato("Nombre", it) }
                        t.telefono?.takeIf { it.isNotBlank() }?.let { Dato("Teléfono", it) }
                        t.documentoIdentidad?.takeIf { it.isNotBlank() }?.let { Dato("Documento", it) }
                        t.fechaEmision?.takeIf { it.isNotBlank() }?.let { Dato("Fecha", it) }
                        t.numeroOperacion?.takeIf { it.isNotBlank() }?.let { Dato("N.º operación", it) }
                    }
                    t.datosExtra.forEach { Dato(it.etiqueta, it.valor) }
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { mostrarConfirmacion = true },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Dorado,
                                contentColor = Color.Black
                            )
                        ) {
                            Text("Confirmar transferencia", fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onEscanearOtro,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Escanear otro QR")
                    }
                }

                is ScanResult.Raw -> {
                    Text(
                        text = "📄 Datos leídos del QR",
                        color = Dorado,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(12.dp))
                    if (resultado.campos.isNotEmpty()) {
                        resultado.campos.forEach { Dato(it.etiqueta, it.valor) }
                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                        Spacer(Modifier.height(8.dp))
                    }
                    Text(
                        text = "Contenido del QR",
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = resultado.contenido,
                        color = Color.White,
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.height(16.dp))
                    OutlinedButton(
                        onClick = onEscanearOtro,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Escanear otro QR")
                    }
                }

                is ScanResult.Error -> {
                    Text(
                        text = "No se pudo leer el QR",
                        color = Dorado,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = resultado.mensaje,
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.height(16.dp))
                    OutlinedButton(
                        onClick = onEscanearOtro,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Escanear otro QR")
                    }
                }
            }
        }
    }

    if (mostrarConfirmacion) {
        AlertDialog(
            onDismissRequest = { mostrarConfirmacion = false },
            title = { Text("Transferencia verificada") },
            text = {
                Text(
                    "Los datos del QR son válidos. Esta app solo verifica el código QR; " +
                        "para completar la transferencia, realiza la operación en tu banca móvil."
                )
            },
            confirmButton = {
                TextButton(onClick = { mostrarConfirmacion = false }) {
                    Text("Entendido")
                }
            }
        )
    }
}

@Composable
private fun Dato(etiqueta: String, valor: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(
            text = etiqueta,
            color = Color.White.copy(alpha = 0.65f),
            fontSize = 14.sp,
            modifier = Modifier
                .width(110.dp)
                .padding(end = 8.dp)
        )
        Text(
            text = valor,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
    }
}

