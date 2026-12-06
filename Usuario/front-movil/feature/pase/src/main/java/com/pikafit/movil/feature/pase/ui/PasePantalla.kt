package com.pikafit.movil.feature.pase.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.componentes.Alerta
import com.pikafit.movil.core.ui.componentes.TituloMarca
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Medidas
import com.pikafit.movil.core.ui.tema.Movimiento
import com.pikafit.movil.feature.pase.presentacion.PaseEstado
import com.pikafit.movil.feature.pase.presentacion.PaseViewModel
import com.pikafit.movil.feature.pase.ui.componentes.CodigoQr

@Composable
fun PaseRuta(relleno: PaddingValues, viewModel: PaseViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val ciclo = LocalLifecycleOwner.current
    // Solo con la pantalla a la vista: en segundo plano no se pide ningún pase
    LaunchedEffect(viewModel, ciclo) {
        ciclo.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.vigilar() }
    }
    SinCapturas()
    PasePantalla(estado = estado, relleno = relleno, onGenerarOtro = viewModel::generarOtro)
}

/** El pase es personal: mientras se ve, Android no deja capturar ni grabar la pantalla. */
@Composable
private fun SinCapturas() {
    val ventana = LocalContext.current.actividad()?.window ?: return
    DisposableEffect(ventana) {
        ventana.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { ventana.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }
}

private tailrec fun Context.actividad(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.actividad()
    else -> null
}

/** QR: el pase del socio para la asistencia en la sede, como en la web. */
@Composable
fun PasePantalla(estado: PaseEstado, relleno: PaddingValues, onGenerarOtro: () -> Unit) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Colores.Fondo)
            .padding(relleno),
    ) {
        // El QR crece con el alto disponible hasta 270 dp, para que todo entre sin desplazar
        val ladoQr = (maxHeight - 400.dp).coerceIn(140.dp, 270.dp)
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 24.dp),
        ) {
            Column {
                Text("TU ACCESO", color = Colores.Primario, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, letterSpacing = 1.4.sp)
                TituloMarca("QR", modifier = Modifier.padding(top = 4.dp))
            }
            MiPase()
            Tarjeta(estado, ladoQr.value, onGenerarOtro)
        }
    }
}

/** "Mi pase" al centro, sobre el QR. */
@Composable
private fun MiPase() {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .widthIn(max = 280.dp)
                .fillMaxWidth()
                .defaultMinSize(minHeight = 42.dp)
                .background(Colores.Primario, CircleShape),
        ) {
            Icon(painterResource(R.drawable.ic_qr), contentDescription = null, tint = Colores.TextoSobrePrimario, modifier = Modifier.size(18.dp))
            Text("Mi pase", color = Colores.TextoSobrePrimario, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        }
    }
}

@Composable
private fun Tarjeta(estado: PaseEstado, ladoQr: Float, onGenerarOtro: () -> Unit) {
    val forma = RoundedCornerShape(Medidas.RadioLg)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(Colores.Superficie, forma)
            .border(BorderStroke(1.dp, Colores.Borde), forma)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text("Pase del socio", color = Colores.TextoFuerte, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
        Text(
            "Muestra este código QR en la entrada del gimnasio para acceder.",
            color = Colores.TextoSuave,
            fontFamily = Figtree,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
        )
        estado.error?.let { Alerta(texto = it) }
        Marco(estado, ladoQr)
        Cuenta(estado)
        GenerarOtro(renovando = estado.renovando, onClick = onGenerarOtro)
    }
}

/** QR con cuatro esquinas amarillas; mientras se genera, las esquinas laten y una franja lo recorre. */
@Composable
private fun Marco(estado: PaseEstado, ladoQr: Float) {
    val latido = rememberInfiniteTransition(label = "cargandoQr")
    val pulso by latido.animateFloat(1f, 0.35f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "pulso")
    val franja by latido.animateFloat(-0.3f, 1f, infiniteRepeatable(tween(1_200, easing = LinearEasing)), label = "franja")
    val cargando = estado.cargando

    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
        Esquinas(
            modifier = Modifier
                .size(ladoQr.dp + 28.dp)
                .graphicsLayer {
                    alpha = if (cargando) pulso else 1f
                    val escala = if (cargando) 0.97f + 0.03f * pulso else 1f
                    scaleX = escala
                    scaleY = escala
                },
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(ladoQr.dp)
                .clip(RoundedCornerShape(Medidas.RadioMd))
                .background(Color.White)
                .border(BorderStroke(3.dp, Colores.Primario), RoundedCornerShape(Medidas.RadioMd))
                .drawWithContent {
                    drawContent()
                    if (cargando) {
                        val alto = size.height * 0.3f
                        drawRect(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Colores.PrimarioSuave, Color.Transparent),
                                startY = franja * size.height,
                                endY = franja * size.height + alto,
                            ),
                            topLeft = Offset(0f, franja * size.height),
                            size = Size(size.width, alto),
                        )
                    }
                },
        ) {
            val pase = estado.pase
            if (pase != null) {
                // Cada QR nuevo entra con un giro corto
                AnimatedContent(
                    targetState = pase.qr,
                    transitionSpec = {
                        (fadeIn(tween(420, easing = Movimiento.CurvaSalida)) + scaleIn(tween(420, easing = Movimiento.CurvaSalida), initialScale = 0.9f))
                            .togetherWith(fadeOut(tween(Movimiento.RAPIDA)))
                    },
                    label = "qr",
                ) { texto ->
                    CodigoQr(
                        texto = texto,
                        etiqueta = "Tu pase de asistencia",
                        modifier = Modifier.fillMaxSize().padding(3.dp).alpha(if (cargando) 0.25f else 1f),
                    )
                }
            }
            if (cargando) {
                CircularProgressIndicator(
                    modifier = Modifier.size(34.dp),
                    strokeWidth = 3.dp,
                    color = Colores.TextoSobrePrimario,
                    trackColor = Colores.BordeSuave,
                )
            }
        }
    }
}

/** Las cuatro esquinas amarillas del marco (26 dp de largo y 3 de grosor). */
@Composable
private fun Esquinas(modifier: Modifier) {
    Canvas(modifier = modifier) {
        val largo = 26.dp.toPx()
        val grosor = 3.dp.toPx()
        val w = size.width
        val h = size.height
        listOf(
            Offset(0f, 0f) to Size(largo, grosor), Offset(0f, 0f) to Size(grosor, largo),
            Offset(w - largo, 0f) to Size(largo, grosor), Offset(w - grosor, 0f) to Size(grosor, largo),
            Offset(0f, h - grosor) to Size(largo, grosor), Offset(0f, h - largo) to Size(grosor, largo),
            Offset(w - largo, h - grosor) to Size(largo, grosor), Offset(w - grosor, h - largo) to Size(grosor, largo),
        ).forEach { (inicio, medida) -> drawRect(Colores.Primario, inicio, medida) }
    }
}

/** Segundos que le quedan: rojos los últimos 10. */
@Composable
private fun Cuenta(estado: PaseEstado) {
    val color by animateColorAsState(if (estado.final) Colores.Peligro else Colores.Primario, tween(Movimiento.MEDIA), label = "cuenta")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(R.drawable.ic_reloj), contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Text(
            text = if (estado.pase != null) {
                buildAnnotatedString {
                    append("Cambia en ")
                    withStyle(SpanStyle(color = color, fontWeight = FontWeight.Bold)) { append("${estado.restantes} s") }
                }
            } else {
                buildAnnotatedString { append("Generando tu pase…") }
            },
            color = Colores.TextoSuave,
            fontFamily = Figtree,
            fontSize = 16.sp,
        )
    }
}

@Composable
private fun GenerarOtro(renovando: Boolean, onClick: () -> Unit) {
    val giro = rememberInfiniteTransition(label = "renovar")
    val angulo by giro.animateFloat(0f, 360f, infiniteRepeatable(tween(800, easing = LinearEasing)), label = "angulo")
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .widthIn(min = 220.dp)
            .alpha(if (renovando) 0.5f else 1f)
            .clip(CircleShape)
            .border(BorderStroke(1.5.dp, Colores.Primario), CircleShape)
            .clickable(enabled = !renovando, role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp),
    ) {
        Icon(
            painterResource(R.drawable.ic_renovar),
            contentDescription = null,
            tint = Colores.Primario,
            modifier = Modifier.size(18.dp).rotate(if (renovando) angulo else 0f),
        )
        Text("Generar otro", color = Colores.Primario, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
    }
}
