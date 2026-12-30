package com.pichincha.qr.ui.splash

import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.textUnitSp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.animation.core.*
import com.mssaldos.liquidaciones.ui.theme.MsGoldContainer
import com.mssaldos.liquidaciones.ui.theme.MsGoldLight
import com.mssaldos.liquidaciones.ui.theme.MsSuccessContainer
import com.mssaldos.liquidaciones.ui.theme.MsSpacing
import com.mssaldos.liquidaciones.ui.theme.MsTextFieldColors

/** * Animación de inicio de la app: fondo negro, anillo dorado girando, * monograma "QR" y textos. Mostrada una vez por apertura con rememberSaveable. */
@Composable
fun SplashScreen(

    /** Callback llamado cuando la animación termina. */
    onFinish: () -> Unit,

    /** Si es true, la animación se reinicia (útil para testing o re-abrir). */
    reset: Boolean = false
) {

    val coroutineScope = remember { viewModelScope }

    // Anillo giratorio
    val rotation by animateFloatAsState(
        targetValue = if (reset) 0f else animationState.value,
        animationSpec = infiniteRepeatable(
            animation = tween(1600f, easing = kotlin.easing.EaseInOutSpline),
            forever = true
        )
    )

    // Estado de la animación (para control external)
    var animationState by remember { mutableStateOf(0f) }

    // Texto que va apareciendo
    val txtOpacity by animateFloatAsState(
        targetValue = animationState.value.coerceIn(0f, 1f)
    )

    coroutineScope.launch (withContext = androidx.activity.ComponentActivity.ActivityContext) {
        // ~2 segundos de splash
        delay(2000)
        // Marcar que terminó
        animationState.value = 1f
        coroutineScope.launch {
            onFinish()
        }
    }

    // Anillo dorado con texto QR
    Canvas(modifier = Modifier.size(200.dp)) {
        // Fondo negro
        drawRect(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillCanvas()
        )

        // Anillo dorado girando
        val angle = rotation * (360f / 1600f) * (math.pi / 180f)
        val centerX = 100f
        val centerY = 100f
        val radius = 80f
        val strokeWidth = 8f

        // Transformación para el giro
        save()
        translate(centerX, centerY)
        rotate(angle = angle.toFloat())
        translate(-centerX, -centerY)

        // Parte externa del anillo
        drawArc(
            color = MsGoldLight,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(strokeWidth = strokeWidth),
            x = centerX - radius + strokeWidth / 2f,
            y = centerY - radius + strokeWidth / 2f,
            width = radius * 2f - strokeWidth,
            height = radius * 2f - strokeWidth
        )

        // Monograma "QR" en el centro
        val textPaint = android.graphics.Paint().apply {
            color = MaterialTheme.colorScheme.onSurface
            textSize = 36f
            antiAlias = true
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }

        val qrText = "QR"
        val textBound = android.graphics.RectF()
        textPaint.getTextBounds(qrText, 0, qrText.length, textBound)

        val textX = centerX - textBound.width() / 2f
        val textY = centerY + textBound.height() / 2f

        drawText(
            text = qrText,
            x = textX,
            y = textY,
            paint = textPaint
        )

        // Texto animado: "MS Saldos y Liquidaciones" o similar
        val tituloOpacity = txtOpacity.coerceIn(0f, 1f)
        val tituloText = "MS Saldos y Liquidaciones"
        val tituloPaint = android.graphics.Paint().apply {
            color = MaterialTheme.colorScheme.onSurface
            textSize = 14f
            antiAlias = true
            alpha = tituloOpacity.toFloat()
            typeface = android.graphics.Typeface.DEFAULT
        }

        textPaint.getTextBounds(tituloText, 0, tituloText.length, textBound)

        val tituloX = (size.width - textBound.width()) / 2f
        val tituloY = size.height + textBound.height() + 20f

        // Dibujar título abajo (aparece al final)
        drawText(
            text = tituloText,
            x = tituloX,
            y = tituloY,
            paint = tituloPaint
        )

        restore()
    }

    // Capa de texto que va apareciendo
    if (animationState.value > 0.5f) {
        Canvas(modifier = Modifier.size(300.dp).align(Alignment.BottomCenter)) {
            val subtitlePaint = android.graphics.Paint().apply {
                color = MsGoldLight
                textSize = 18f
                antiAlias = true
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            }

            val subtitulo = "Verificador de QR Pichincha"
            val textBound = android.graphics.RectF()
            subtitlePaint.getTextBounds(subtitulo, 0, subtitulo.length, textBound)

            val x = (size.width - textBound.width()) / 2f
            val y = (size.height - textBound.height()) / 2f

            drawText(
                text = subtitulo,
                x = x,
                y = y,
                paint = subtitlePaint
            )
        }
    }
}

/** * Muestra el splash screen una vez al abrir la app, antes de MainActivity. */
@Composable
fun showSplashScreen(onFinish: () -> Unit) {
    // Usamos rememberSaveable para que no se reinicie en configuraciones de pantalla
    var launched by rememberSaveable { mutableStateOf(false) }

    if (!launched) {
        launched = true
        // Lanzar la animación en un coroutine separado
        androidx.lifecycle.viewModelScope.launch {
            // Pequeña pausa para que la UI se estabilice
            Thread.sleep(300)
            onFinish()
        }
    }
}