package com.pichincha.qr

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import androidx.hilt.android.AndroidEntryPoint
import com.pichincha.qr.ui.splash.SplashScreen
import dagger.hilt.android.AndroidEntryPoint

/** * Actividad única de la app Pichincha QR Verifier. * Al arrancar muestra una breve animación de inicio y luego el escáner de QR. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MaterialTheme {
                // Al rotar/recrear la actividad no se repite la animación de inicio.
                var showSplash by rememberSaveable { mutableStateOf(true) }
                if (showSplash) {
                    // Box que ocupa toda la pantalla
                    setContent {
                        Box(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            // Splash screen arriba
                            SplashScreen(onFinished = { showSplash = false })
                            // Escáner debajo (será reemplacado por la UI real)
                            Surface(
                                modifier = Modifier.fillMaxSize(),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                // Placeholder: texto mientras carga el scanner
                                androidx.compose.material3.Text(
                                    text = "Escáner de QR Pichincha",
                                    modifier = Modifier.align(Alignment.Center),
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                        }
                    }
                } else {
                    // Aquí iría el NavHost real con el scanner
                    // Por ahora un Surface vacío
                    androidx.compose.material3.Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        androidx.compose.material3.Text(
                            text: "Scanner UI por cargar",
                            modifier = androidx.compose.ui.Modifier.align(androidx.compose.ui.Alignment.Center)
                        )
                    }
                }
            }
        }
    }
}