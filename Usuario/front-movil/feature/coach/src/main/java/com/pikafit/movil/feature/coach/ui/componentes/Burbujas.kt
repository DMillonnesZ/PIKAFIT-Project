package com.pikafit.movil.feature.coach.ui.componentes

import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.dominio.modelo.MensajeCoach
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Medidas
import com.pikafit.movil.feature.coach.R as RCoach

/**
 * Un mensaje con el avatar de quien lo escribe, como en un chat: el coach a la izquierda (su logo) y el socio a la
 * derecha (sus iniciales); la esquina de abajo hacia el avatar termina en punta.
 */
@Composable
fun Burbuja(
    delSocio: Boolean,
    iniciales: String,
    accion: (@Composable () -> Unit)? = null,
    contenido: @Composable () -> Unit,
) {
    val radio = Medidas.RadioLg
    val forma = if (delSocio) {
        RoundedCornerShape(topStart = radio, topEnd = radio, bottomStart = radio, bottomEnd = 0.dp)
    } else {
        RoundedCornerShape(topStart = radio, topEnd = radio, bottomStart = 0.dp, bottomEnd = radio)
    }
    val fondo = if (delSocio) Colores.Primario else Colores.SuperficieElevada
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(12.dp, if (delSocio) Alignment.End else Alignment.Start),
        // Lo del socio deja libre el lado del coach; el coach usa todo el ancho (su avatar y escuchar ya lo ocupan)
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (delSocio) 40.dp else 0.dp),
    ) {
        if (!delSocio) AvatarCoach()
        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                // La punta hacia quien escribe
                .drawBehind {
                    val alto = size.height
                    if (delSocio) {
                        drawPath(triangulo(size.width, alto - 12.dp.toPx(), size.width + 10.dp.toPx(), alto, size.width), fondo)
                    } else {
                        drawPath(triangulo(0f, alto - 14.dp.toPx(), -11.dp.toPx(), alto + 1.dp.toPx(), 0f), Colores.Borde)
                        drawPath(triangulo(1.dp.toPx(), alto - 12.dp.toPx(), -9.dp.toPx(), alto, 1.dp.toPx()), fondo)
                    }
                }
                .clip(forma)
                .background(fondo, forma)
                .then(if (delSocio) Modifier else Modifier.border(BorderStroke(1.dp, Colores.Borde), forma))
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            contenido()
        }
        if (delSocio) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(34.dp).background(Colores.Primario, CircleShape),
            ) {
                Text(iniciales, color = Colores.TextoSobrePrimario, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            }
        } else {
            Box(modifier = Modifier.align(Alignment.CenterVertically)) { accion?.invoke() }
        }
    }
}

/** Punta de la burbuja: baja vertical desde (x, arriba) y cierra en la esquina (lejos, abajo). */
private fun triangulo(x: Float, arriba: Float, lejos: Float, abajo: Float, base: Float) = Path().apply {
    moveTo(x, arriba)
    lineTo(base, abajo)
    lineTo(lejos, abajo)
    close()
}

@Composable
private fun AvatarCoach() {
    Image(
        painter = painterResource(RCoach.drawable.agente_coach),
        contentDescription = null,
        modifier = Modifier.size(38.dp).clip(CircleShape),
    )
}

@Composable
fun TextoCoach(texto: String) {
    Text(texto, color = Colores.Texto, fontFamily = Figtree, fontSize = 14.sp, lineHeight = 21.sp)
}

/** Lo que envió el socio: sus archivos, la marca de que lo dictó por voz y su texto. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContenidoSocio(mensaje: MensajeCoach) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (mensaje.adjuntos.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                mensaje.adjuntos.forEach { nombre -> Marca(R.drawable.ic_documento, nombre) }
            }
        }
        if (mensaje.porVoz) Marca(R.drawable.ic_microfono, "Por voz")
        if (mensaje.texto.isNotEmpty()) {
            Text(mensaje.texto, color = Colores.TextoSobrePrimario, fontFamily = Figtree, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 21.sp)
        }
    }
}

@Composable
private fun Marca(icono: Int, texto: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .background(Colores.VeloInsignia, RoundedCornerShape(Medidas.RadioSm))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Icon(painterResource(icono), contentDescription = null, tint = Colores.Primario, modifier = Modifier.size(14.dp))
        Text(texto, color = Colores.Primario, fontFamily = Figtree, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Escuchar (o callar) un mensaje del coach; mientras suena muestra tres puntos que saltan. */
@Composable
fun BotonEscuchar(sonando: Boolean, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .border(BorderStroke(1.dp, if (sonando) Colores.Primario else Colores.BordeSuave), CircleShape)
            .clickable(role = Role.Button, onClickLabel = if (sonando) "Dejar de escuchar" else "Escuchar la respuesta", onClick = onClick),
    ) {
        if (sonando) {
            Puntos(tamano = 5, separacion = 3)
        } else {
            Icon(painterResource(R.drawable.ic_altavoz), contentDescription = "Escuchar la respuesta", tint = Colores.TextoSuave, modifier = Modifier.size(16.dp))
        }
    }
}

/** Tres puntos amarillos que saltan (el coach piensa o habla). */
@Composable
fun Puntos(tamano: Int = 7, separacion: Int = 5, color: Color = Colores.Primario) {
    val salto = rememberInfiniteTransition(label = "puntos")
    Row(horizontalArrangement = Arrangement.spacedBy(separacion.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(3) { indice ->
            val avance by salto.animateFloat(
                initialValue = 0f,
                targetValue = 0f,
                animationSpec = infiniteRepeatable(
                    keyframes {
                        durationMillis = 1_000
                        0f at 0
                        1f at 500
                        0f at 1_000
                    },
                    initialStartOffset = StartOffset(indice * 150),
                ),
                label = "punto$indice",
            )
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationY = -4.dp.toPx() * avance
                        alpha = 1f - 0.4f * avance
                    }
                    .size(tamano.dp)
                    .background(color, CircleShape),
            )
        }
    }
}
