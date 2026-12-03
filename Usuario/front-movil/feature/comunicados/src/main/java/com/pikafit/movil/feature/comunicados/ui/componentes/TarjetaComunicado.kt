package com.pikafit.movil.feature.comunicados.ui.componentes

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.pikafit.movil.core.dominio.modelo.Comunicado
import com.pikafit.movil.core.dominio.modelo.TipoComunicado
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Medidas
import com.pikafit.movil.feature.comunicados.presentacion.esNuevo
import com.pikafit.movil.feature.comunicados.presentacion.horaDe

/** Más que esto (o con saltos de línea) se muestra recortado con "Leer más". */
private const val LARGO_CORTO = 220
private const val LINEAS_CORTAS = 3

/** Cada tipo con su color, su fondo suave y su ícono, como en la web. */
class Tono(val color: Color, val fondo: Color, val icono: Int)

fun tonoDe(tipo: TipoComunicado): Tono = when (tipo) {
    TipoComunicado.Aviso -> Tono(Colores.Primario, Colores.PrimarioSuave, R.drawable.ic_campana)
    TipoComunicado.Promocion -> Tono(Colores.Exito, Colores.ExitoFondo, R.drawable.ic_etiqueta)
    TipoComunicado.Evento -> Tono(Colores.AmbarClaro, Colores.AmbarBrillo, R.drawable.ic_calendario)
    TipoComunicado.Mantenimiento -> Tono(Colores.Error, Colores.ErrorFondo, R.drawable.ic_herramienta)
}

/** Un comunicado: foto, tipo con su color, "Nuevo" si es de hoy, la hora, el título y el mensaje (con "Leer más"). */
@Composable
fun TarjetaComunicado(comunicado: Comunicado, destacado: Boolean, ahoraMs: Long, modifier: Modifier = Modifier) {
    val tono = tonoDe(comunicado.tipo)
    val forma = RoundedCornerShape(Medidas.RadioLg)
    var abierto by rememberSaveable(comunicado.identificador) { mutableStateOf(destacado) }
    val largo = comunicado.mensaje.length > LARGO_CORTO || comunicado.mensaje.lines().size > LINEAS_CORTAS
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(forma)
            .background(Colores.Superficie, forma)
            // Un brillo suave del color de su tipo en la esquina de arriba a la derecha
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(tono.fondo, Color.Transparent),
                        center = Offset(size.width, 0f),
                        radius = maxOf(size.width, size.height) * 0.45f,
                    ),
                )
            }
            .border(BorderStroke(if (destacado) 2.dp else 1.dp, if (destacado) tono.color else Colores.BordeSuave), forma)
            .drawBehind { drawRect(tono.color, size = Size(size.width * 0.25f, 3.dp.toPx())) }
            .animateContentSize(),
    ) {
        comunicado.fotoUrl?.let { url ->
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(20.dp)) {
            Cabecera(comunicado, tono, ahoraMs)
            Text(
                comunicado.titulo,
                color = Colores.TextoFuerte,
                fontFamily = Figtree,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                lineHeight = 21.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
            Text(
                comunicado.mensaje,
                color = Colores.Texto,
                fontFamily = Figtree,
                fontSize = 14.sp,
                lineHeight = 22.sp,
                maxLines = if (largo && !abierto) LINEAS_CORTAS else Int.MAX_VALUE,
                overflow = TextOverflow.Ellipsis,
            )
            if (largo) {
                Text(
                    if (abierto) "Ver menos" else "Leer más",
                    color = tono.color,
                    fontFamily = Figtree,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(Medidas.RadioSm))
                        .clickable(role = Role.Button) { abierto = !abierto }
                        .padding(vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun Cabecera(comunicado: Comunicado, tono: Tono, ahoraMs: Long) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(36.dp).background(tono.fondo, CircleShape),
        ) {
            Icon(painterResource(tono.icono), contentDescription = null, tint = tono.color, modifier = Modifier.size(18.dp))
        }
        Text(
            comunicado.tipoTexto.uppercase(),
            color = tono.color,
            fontFamily = Figtree,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.sp,
            letterSpacing = 0.5.sp,
        )
        if (esNuevo(comunicado, ahoraMs)) Nuevo()
        Box(modifier = Modifier.weight(1f))
        comunicado.publicadoEnMs?.let {
            Text(horaDe(it), color = Colores.TextoTenue, fontFamily = Figtree, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}

/** Publicado hace menos de un día: un punto que late. */
@Composable
private fun Nuevo() {
    val latido = rememberInfiniteTransition(label = "nuevo")
    val escala by latido.animateFloat(1f, 0.7f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "escala")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .background(Colores.Primario, CircleShape)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Box(modifier = Modifier.size(6.dp).scale(escala).background(Colores.TextoSobrePrimario, CircleShape))
        Text("Nuevo", color = Colores.TextoSobrePrimario, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
    }
}
