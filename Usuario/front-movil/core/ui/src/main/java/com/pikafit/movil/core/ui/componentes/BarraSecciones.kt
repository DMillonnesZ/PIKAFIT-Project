package com.pikafit.movil.core.ui.componentes

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Movimiento
import kotlin.math.roundToInt

/** Una sección de la barra: nombre, ícono y, si tiene, cuántos sin leer. */
class SeccionBarra(
    val nombre: String,
    val icono: Int,
    /** false mientras la sección no existe en la app: se ve apagada y no se puede tocar. */
    val disponible: Boolean = true,
    val noLeidos: Int = 0,
)

// Medidas del panel de la web (viewBox 960 × 325)
private const val ANCHO_PANEL = 960f
private const val ALTO_PANEL = 325f

/** Centro del círculo de cada sección, en fracción del ancho; los extremos dejan sitio al hueco. */
private val POSICIONES = listOf(0.144f, 0.2864f, 0.4288f, 0.5712f, 0.7136f, 0.856f)

/** Alto del centro del círculo: la elegida sube al hueco y las demás quedan más abajo. */
private const val ALTO_ELEGIDA = 0.31f
private const val ALTO_RESTO = 0.42f
private const val DURACION_MS = 460

private val FondoArriba = Color(0xFA0C0C0C)
private val FondoAbajo = Color(0xFA000000)
private val BrilloArriba = Color(0x99FCF400)
private val BrilloAbajo = Color(0x0FFCF400)
private val CirculoArriba = Color(0xFF1C1C1C)
private val CirculoAbajo = Color(0xFF0E0E0E)

/**
 * Barra de secciones abajo al centro, como la del celular en la web: un panel con el borde de arriba recto y un hueco
 * redondo bajo la sección elegida, que sube a él como un círculo amarillo. Al elegir otra, el hueco y el círculo se
 * deslizan hasta ella.
 */
@Composable
fun BarraSecciones(
    secciones: List<SeccionBarra>,
    elegida: Int,
    onElegir: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hueco by animateFloatAsState(
        targetValue = POSICIONES.getOrElse(elegida) { POSICIONES[1] },
        animationSpec = tween(DURACION_MS, easing = Movimiento.CurvaSalida),
        label = "hueco",
    )
    // Entra subiendo desde abajo, como en la web
    val entrada = remember { Animatable(0f) }
    LaunchedEffect(Unit) { entrada.animateTo(1f, tween(520, easing = Movimiento.CurvaSalida)) }

    BoxWithConstraints(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 8.dp),
    ) {
        val ancho = min(maxWidth - 8.dp, 540.dp)
        Box(
            modifier = Modifier
                .width(ancho)
                .aspectRatio(ANCHO_PANEL / ALTO_PANEL)
                .graphicsLayer {
                    alpha = entrada.value
                    translationY = (1f - entrada.value) * 24.dp.toPx()
                },
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    // El panel no deja tocar lo que queda detrás
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
            ) {
                val forma = silueta(hueco * ANCHO_PANEL)
                scale(scaleX = size.width / ANCHO_PANEL, scaleY = size.height / ALTO_PANEL, pivot = Offset.Zero) {
                    drawPath(forma, Brush.verticalGradient(listOf(FondoArriba, FondoAbajo), endY = ALTO_PANEL))
                    drawPath(
                        forma,
                        Brush.verticalGradient(0f to BrilloArriba, 0.45f to BrilloAbajo, endY = ALTO_PANEL),
                        style = Stroke(width = 3f),
                    )
                }
            }
            // Cada sección se ubica por el centro de su círculo; la elegida sube al hueco y crece
            val curva = tween<Float>(DURACION_MS, easing = Movimiento.CurvaSalida)
            val alturas = secciones.indices.map { indice ->
                animateFloatAsState(if (indice == elegida) ALTO_ELEGIDA else ALTO_RESTO, curva, label = "alto$indice").value
            }
            val lados = secciones.indices.map { indice ->
                animateDpAsState(
                    targetValue = if (indice == elegida) (ancho * 0.136f).coerceIn(48.dp, 76.dp) else (ancho * 0.096f).coerceIn(34.dp, 54.dp),
                    animationSpec = tween(DURACION_MS, easing = Movimiento.CurvaSalida),
                    label = "lado$indice",
                ).value
            }
            Layout(
                modifier = Modifier.fillMaxSize(),
                content = {
                    secciones.forEachIndexed { indice, seccion ->
                        Seccion(
                            seccion = seccion,
                            actual = indice == elegida,
                            lado = lados[indice],
                            anchoBarra = ancho,
                            onClick = { onElegir(indice) },
                        )
                    }
                },
            ) { medibles, restricciones ->
                val ubicados = medibles.map { it.measure(Constraints()) }
                layout(restricciones.maxWidth, restricciones.maxHeight) {
                    ubicados.forEachIndexed { indice, ubicado ->
                        val x = (restricciones.maxWidth * POSICIONES.getOrElse(indice) { 0.5f }).roundToInt() - ubicado.width / 2
                        val y = (restricciones.maxHeight * alturas[indice]).roundToInt() - lados[indice].roundToPx() / 2
                        ubicado.place(x, y)
                    }
                }
            }
        }
    }
}

@Composable
private fun Seccion(seccion: SeccionBarra, actual: Boolean, lado: Dp, anchoBarra: Dp, onClick: () -> Unit) {
    val fondo by animateColorAsState(if (actual) Colores.Primario else Color.Transparent, tween(Movimiento.MEDIA), label = "fondo")
    // Todo se mide con el ancho de la barra, para que crezca junto
    val separacion = (anchoBarra * 0.016f).coerceIn(4.dp, 10.dp)
    val tamanoNombre = (anchoBarra.value * 0.021f).coerceIn(10f, 13f).sp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (actual) separacion * 2 else separacion),
        modifier = Modifier
            .alpha(if (seccion.disponible) 1f else 0.4f)
            .clickable(enabled = seccion.disponible && !actual, role = Role.Tab, onClickLabel = seccion.nombre, onClick = onClick)
            .semantics { selected = actual },
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(lado)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(CirculoArriba, CirculoAbajo)), CircleShape)
                    .background(fondo, CircleShape)
                    .border(BorderStroke(1.dp, if (actual) Color.Transparent else Colores.BordeSuave), CircleShape),
            ) {
                Icon(
                    painterResource(seccion.icono),
                    contentDescription = null,
                    tint = if (actual) Colores.TextoSobrePrimario else Colores.TextoFuerte,
                    modifier = Modifier.size(if (actual) 26.dp else 22.dp),
                )
            }
            if (seccion.noLeidos > 0 && !actual) {
                Insignia(seccion.noLeidos, Modifier.align(Alignment.TopEnd))
            }
        }
        Text(
            seccion.nombre,
            color = if (actual) Colores.Primario else Colores.TextoSuave,
            fontFamily = Figtree,
            fontWeight = if (actual) FontWeight.Bold else FontWeight.SemiBold,
            fontSize = tamanoNombre,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** Número de no leídos sobre un ícono (desde 10 dice "9+"). */
@Composable
private fun Insignia(cantidad: Int, modifier: Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer { translationX = 6.dp.toPx(); translationY = -4.dp.toPx() }
            .size(20.dp)
            .background(Colores.Fondo, CircleShape)
            .padding(2.dp)
            .background(Colores.Peligro, CircleShape),
    ) {
        Text(
            if (cantidad > 9) "9+" else "$cantidad",
            color = Colores.TextoFuerte,
            fontFamily = Figtree,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 10.sp,
        )
    }
}

/**
 * Silueta del panel (la misma de la web): borde de arriba recto con un hueco redondo bajo la sección elegida (x, en
 * el ancho del panel) y borde de abajo en curva.
 */
private fun silueta(x: Float): Path = Path().apply {
    moveTo(0f, 56f)
    quadraticTo(0f, 40f, 22f, 40f)
    lineTo(x - 114f, 40f)
    quadraticTo(x - 90f, 44f, x - 89f, 64f)
    // Arco de radio 96 que baja por debajo del círculo elegido (centro en x, 100)
    arcTo(
        rect = Rect(center = Offset(x, RADIO_HUECO_CENTRO_Y), radius = RADIO_HUECO),
        startAngleDegrees = ANGULO_INICIO,
        sweepAngleDegrees = BARRIDO,
        forceMoveTo = false,
    )
    quadraticTo(x + 90f, 44f, x + 114f, 40f)
    lineTo(938f, 40f)
    quadraticTo(960f, 40f, 960f, 56f)
    cubicTo(952f, 210f, 736f, 323f, 480f, 323f)
    cubicTo(224f, 323f, 8f, 210f, 0f, 56f)
    close()
}

private const val RADIO_HUECO = 96f
/** El arco de la web va de (x−89, 64) a (x+89, 64): su centro queda 36 más abajo. */
private const val RADIO_HUECO_CENTRO_Y = 100f
private const val ANGULO_INICIO = 202.03f
private const val BARRIDO = -224.06f
