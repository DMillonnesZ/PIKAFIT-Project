package com.pikafit.movil.core.ui.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Movimiento

/** Una sección de la barra: nombre, ícono y, si tiene, cuántos sin leer. */
class SeccionBarra(
    val nombre: String,
    val icono: Int,
    val noLeidos: Int = 0,
)

/**
 * Barra de secciones, como el menú de la web: una cápsula con doble línea donde cada sección muestra su ícono y la
 * elegida se abre con su nombre entre flechas amarillas. Las flechas llevan a la sección anterior o a la siguiente.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BarraSecciones(secciones: List<SeccionBarra>, elegida: Int, onElegir: (Int) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            // Los botones del sistema están ocultos: igual se deja su espacio para que la barra no quede pegada al
            // borde ni la tapen al aparecer
            .windowInsetsPadding(WindowInsets.navigationBarsIgnoringVisibility.only(WindowInsetsSides.Bottom))
            .padding(start = 12.dp, end = 12.dp, bottom = 10.dp, top = 4.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(Colores.Barra, CircleShape)
                .border(BorderStroke(1.dp, Colores.Borde), CircleShape)
                // Segunda línea por dentro, a 4 dp del borde
                .drawBehind {
                    val separacion = 4.5.dp.toPx()
                    val alto = size.height - separacion * 2
                    drawRoundRect(
                        color = Colores.BordeSuave,
                        topLeft = Offset(separacion, separacion),
                        size = Size(size.width - separacion * 2, alto),
                        cornerRadius = CornerRadius(alto / 2),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            secciones.forEachIndexed { indice, seccion ->
                val actual = indice == elegida
                Seccion(
                    seccion = seccion,
                    actual = actual,
                    onElegir = { onElegir(indice) },
                    onAnterior = { onElegir((indice - 1 + secciones.size) % secciones.size) },
                    onSiguiente = { onElegir((indice + 1) % secciones.size) },
                    modifier = if (actual) Modifier.weight(1f, fill = false) else Modifier,
                )
            }
        }
    }
}

/** Cerrada: solo el ícono. Elegida: ‹ ícono nombre › en amarillo. */
@Composable
private fun Seccion(
    seccion: SeccionBarra,
    actual: Boolean,
    onElegir: () -> Unit,
    onAnterior: () -> Unit,
    onSiguiente: () -> Unit,
    modifier: Modifier,
) {
    val color by animateColorAsState(
        if (actual) Colores.Primario else Colores.TextoSuave,
        tween(Movimiento.RAPIDA),
        label = "color",
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(40.dp)
            .semantics { selected = actual }
            // Sin recortar: la insignia sobresale del ícono
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 22.dp),
                enabled = !actual,
                role = Role.Tab,
                onClickLabel = seccion.nombre,
                onClick = onElegir,
            )
            .padding(horizontal = if (actual) 2.dp else 8.dp),
    ) {
        Flecha(visible = actual, izquierda = true, onClick = onAnterior)
        Box(modifier = Modifier.size(19.dp)) {
            Icon(
                painterResource(seccion.icono),
                contentDescription = if (actual) null else seccion.nombre,
                tint = color,
                modifier = Modifier.size(19.dp),
            )
            if (seccion.noLeidos > 0 && !actual) {
                Insignia(seccion.noLeidos, Modifier.align(Alignment.TopEnd))
            }
        }
        AnimatedVisibility(
            visible = actual,
            modifier = Modifier.weight(1f, fill = false),
            enter = expandHorizontally(tween(360, easing = Movimiento.CurvaSalida)) + fadeIn(tween(Movimiento.MEDIA)),
            exit = shrinkHorizontally(tween(360, easing = Movimiento.CurvaSalida)) + fadeOut(tween(Movimiento.RAPIDA)),
        ) {
            Text(
                seccion.nombre,
                color = Colores.Primario,
                fontFamily = Figtree,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        Flecha(visible = actual, izquierda = false, onClick = onSiguiente)
    }
}

@Composable
private fun Flecha(visible: Boolean, izquierda: Boolean, onClick: () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = expandHorizontally(tween(360, easing = Movimiento.CurvaSalida)) + fadeIn(tween(Movimiento.MEDIA)),
        exit = shrinkHorizontally(tween(360, easing = Movimiento.CurvaSalida)) + fadeOut(tween(Movimiento.RAPIDA)),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 24.dp, height = 40.dp)
                .clip(CircleShape)
                .clickable(
                    role = Role.Button,
                    onClickLabel = if (izquierda) "Sección anterior" else "Sección siguiente",
                    onClick = onClick,
                ),
        ) {
            Icon(
                painterResource(R.drawable.ic_chevron),
                contentDescription = null,
                tint = Colores.Primario,
                modifier = Modifier.size(18.dp).rotate(if (izquierda) 180f else 0f),
            )
        }
    }
}

/** Número de no leídos: aparece con un salto. */
@Composable
private fun Insignia(cantidad: Int, modifier: Modifier) {
    val escala = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        escala.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .wrapContentSize(Alignment.TopEnd, unbounded = true)
            .graphicsLayer {
                translationX = 6.dp.toPx()
                translationY = -6.dp.toPx()
                scaleX = escala.value
                scaleY = escala.value
            }
            .heightIn(min = 20.dp)
            .widthIn(min = 20.dp)
            .background(Colores.Fondo, CircleShape)
            .padding(2.dp)
            .background(Colores.Peligro, CircleShape)
            .padding(horizontal = 4.dp),
    ) {
        Text(
            if (cantidad > 99) "99+" else "$cantidad",
            color = Colores.TextoFuerte,
            fontFamily = Figtree,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.sp,
            lineHeight = 11.sp,
        )
    }
}
