package com.pichincha.qr

import android.os.Bundle
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.android.AndroidEntryPoint
import com.google.common.util.concurrent.MoreExecutors
import com.google.mlkit.vision.barcode.common.InputImage
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import javax.inject.Inject

/** * Actividad única de la app Pichincha QR Verifier. * Al arrancar muestra una breve animación de inicio y luego el escáner de QR. */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private var showSplash by rememberSaveable { mutableStateOf(true) }

    // Launchers para permissions y activity results
    private val cameraPermissionLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted -> {
        if (granted) startCameraActivity() else finish()
    }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Solicitar permiso de cámara al inicio
        if (androidx.core.content.ContextCompat.checkSelfPermission(
                this, android.Manifest.permission.CAMERA
            ) == androidx.core.content.PackageManager.PERMISSION_GRANTED
        ) {
            cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
        } else {
            cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
        }
    }

    /** Después del splash, lanzar la ScannerActivity */
    private fun startCameraActivity() {
        // Quitar splash
        showSplash = false

        // Lanzar ScannerActivity
        val intent = Intent(this, ScannerActivity::class.java)
        startActivity(intent)
        finish() // Cerrar MainActivity para que no quede en back stack
    }

    setContent {
        MaterialTheme {
            // Al rotar/recrear la actividad no se repite la animación de inicio.
            if (showSplash) {
                // Splash screen occupy todo el pantalla
                setContent {
                    Box(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        SplashScreen(onFinished = { showSplash = false })
                    }
                }
            } else {
                // Ya pasó el splash, lanzar ScannerActivity
                startCameraActivity()
            }
        }
    }
}