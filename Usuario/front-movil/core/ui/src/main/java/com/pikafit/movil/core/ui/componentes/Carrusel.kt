package com.pikafit.movil.core.ui.componentes

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Movimiento
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

/** Vueltas de copias para que el carrusel no tenga fin hacia ningún lado. */
private const val VUELTAS = 1_000

/**
 * Carrusel como el de la web: la del centro a tamaño completo y las de los lados más chicas y apagadas, asomando a
 * cada costado. Sin fin (la primera queda al centro con las demás a ambos lados), con flechas y puntos debajo.
 * reinicio: al cambiar (otra búsqueda, otra posición) vuelve a la primera.
 */
@Composable
fun Carrusel(
    cantidad: Int,
    etiqueta: String,
    reinicio: Any?,
    modifier: Modifier = Modifier,
    contenido: @Composable (indice: Int, alCentro: Boolean) -> Unit,
) {
    val enBucle = cantidad > 1
    val inicio = if (enBucle) (VUELTAS / 2) * cantidad else 0
    val paginas = rememberPagerState(initialPage = inicio) { if (enBucle) cantidad * VUELTAS else cantidad }
    val alcance = rememberCoroutineScope()
    LaunchedEffect(reinicio, cantidad) { paginas.scrollToPage(inicio) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = modifier.semantics { contentDescription = etiqueta }) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val ancho = maxWidth * 0.84f
            HorizontalPager(
                state = paginas,
                contentPadding = PaddingValues(horizontal = (maxWidth - ancho) / 2),
                pageSpacing = 8.dp,
                beyondViewportPageCount = 1,
                verticalAlignment = Alignment.Top,
            ) { pagina ->
                // La distancia al centro se lee al dibujar (no en cada recomposición) mientras se desliza
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            val escala = 1f - 0.1f * distanciaAlCentro(paginas, pagina)
                            scaleX = escala
                            scaleY = escala
                        }
                        .drawWithContent {
                            drawContent()
                            // brightness(0.62) de la web: las de los lados, apagadas
                            val distancia = distanciaAlCentro(paginas, pagina)
                            if (distancia > 0f) drawRect(Color.Black.copy(alpha = 0.38f * distancia))
                        },
                ) {
                    contenido(pagina % cantidad, pagina == paginas.currentPage)
                }
            }
            if (enBucle) {
                Flecha(atras = true, modifier = Modifier.align(Alignment.CenterStart).padding(start = 4.dp)) {
                    alcance.launch { paginas.animateScrollToPage(paginas.currentPage - 1) }
                }
                Flecha(atras = false, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp)) {
                    alcance.launch { paginas.animateScrollToPage(paginas.currentPage + 1) }
                }
            }
        }
        if (enBucle) {
            Puntos(cantidad = cantidad, activo = paginas.currentPage % cantidad) { indice ->
                val actual = paginas.currentPage
                alcance.launch { paginas.animateScrollToPage(actual - actual % cantidad + indice) }
            }
        }
    }
}

private fun distanciaAlCentro(paginas: PagerState, pagina: Int): Float =
    ((paginas.currentPage - pagina) + paginas.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)

@Composable
private fun Flecha(atras: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Colores.VeloInsignia, CircleShape)
            .border(BorderStroke(1.5.dp, Colores.PrimarioBorde), CircleShape)
            .clickable(role = Role.Button, onClickLabel = if (atras) "Anterior" else "Siguiente", onClick = onClick),
    ) {
        Icon(
            painterResource(R.drawable.ic_chevron),
            contentDescription = if (atras) "Anterior" else "Siguiente",
            tint = Colores.Primario,
            modifier = Modifier.size(18.dp).rotate(if (atras) 180f else 0f),
        )
    }
}

@Composable
private fun Puntos(cantidad: Int, activo: Int, onIr: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), modifier = Modifier.fillMaxWidth()) {
        repeat(cantidad) { indice ->
            val elegido = indice == activo
            val ancho by animateDpAsState(if (elegido) 24.dp else 8.dp, tween(Movimiento.MEDIA, easing = Movimiento.CurvaSalida), label = "punto")
            val color by animateColorAsState(if (elegido) Colores.Primario else Colores.Borde, tween(Movimiento.MEDIA), label = "colorPunto")
            Box(
                modifier = Modifier
                    .width(ancho)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(color, CircleShape)
                    .clickable(role = Role.Button, onClickLabel = "Ir a la ${indice + 1} de $cantidad") { onIr(indice) },
            )
        }
    }
}
