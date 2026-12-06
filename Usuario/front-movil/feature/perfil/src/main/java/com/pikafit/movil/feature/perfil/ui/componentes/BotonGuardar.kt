package com.pikafit.movil.feature.perfil.ui.componentes

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.feature.perfil.presentacion.EstadoGuardado

private val Encoger = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)

/**
 * Botón de guardar, como en la web: se encoge en un círculo que gira mientras guarda y luego se abre verde con un
 * check que se dibuja y "Guardado".
 */
@Composable
fun BotonGuardar(texto: String, estado: EstadoGuardado, habilitado: Boolean, onClick: () -> Unit) {
    val ancho by animateDpAsState(if (estado == EstadoGuardado.Guardando) 48.dp else 210.dp, tween(320, easing = Encoger), label = "ancho")
    val fondo by animateColorAsState(if (estado == EstadoGuardado.Guardado) Colores.Exito else Colores.Primario, tween(320), label = "fondo")
    val activo = habilitado && estado == EstadoGuardado.Listo
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(ancho)
            .height(48.dp)
            .alpha(if (activo || estado != EstadoGuardado.Listo) 1f else 0.5f)
            .clip(CircleShape)
            .background(fondo, CircleShape)
            .clickable(enabled = activo, role = Role.Button, onClick = onClick)
            .semantics { if (estado == EstadoGuardado.Guardando) contentDescription = "Guardando" },
    ) {
        AnimatedContent(
            targetState = estado,
            transitionSpec = { (fadeIn(tween(260, delayMillis = 120)) + slideInHorizontally { -it / 8 }) togetherWith fadeOut(tween(120)) },
            label = "contenido",
        ) { actual ->
            when (actual) {
                EstadoGuardado.Guardando -> CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 3.dp,
                    color = Colores.TextoSobrePrimario,
                    trackColor = Color(0x2E000000),
                )
                EstadoGuardado.Guardado -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CheckDibujado()
                    Text("Guardado", color = Colores.TextoSobrePrimario, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }
                EstadoGuardado.Listo -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Check dentro de un círculo oscuro, antes del texto
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(18.dp).background(Colores.TextoSobrePrimario, CircleShape)) {
                        Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = Colores.Primario, modifier = Modifier.size(12.dp))
                    }
                    Text(texto, color = Colores.TextoSobrePrimario, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 1)
                }
            }
        }
    }
}

/** El check se traza de izquierda a derecha. */
@Composable
private fun CheckDibujado() {
    val avance = remember { Animatable(0f) }
    LaunchedEffect(Unit) { avance.animateTo(1f, tween(420, delayMillis = 200)) }
    Canvas(modifier = Modifier.size(20.dp)) {
        val unidad = size.width / 24f
        val trazo = Path().apply {
            moveTo(5f * unidad, 12.5f * unidad)
            lineTo(9.5f * unidad, 17f * unidad)
            lineTo(19f * unidad, 7.5f * unidad)
        }
        val medida = PathMeasure().apply { setPath(trazo, false) }
        val parcial = Path()
        medida.getSegment(0f, medida.length * avance.value, parcial, true)
        drawPath(parcial, Colores.TextoSobrePrimario, style = Stroke(width = 2.8f * unidad, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
