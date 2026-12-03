package com.pikafit.movil.feature.clinicas.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.dominio.modelo.ClinicaResumen
import com.pikafit.movil.core.dominio.modelo.OrigenClinicas
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.tema.BarlowCondensed
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Medidas

/** La foto es 16:9: su diagonal sube 29.36°. */
private const val ANGULO_DIAGONAL = -29.36f

/**
 * Tarjeta de una clínica afiliada, como en la web: foto, dirección, distancia y el botón para pedir la atención. La
 * del centro del carrusel lleva un borde amarillo. Cerrada: foto en gris con "Sin servicio" en diagonal (solo el
 * contorno de las letras). Con la atención pedida aquí, borde, insignia y botón pasan a ámbar; tocarlo ofrece cancelarla.
 */
@Composable
fun TarjetaClinica(
    clinica: ClinicaResumen,
    origen: OrigenClinicas,
    alCentro: Boolean,
    masCercana: Boolean,
    atencionAqui: Boolean,
    pidiendo: Boolean,
    cancelando: Boolean,
    ocupado: Boolean,
    onAbrir: () -> Unit,
    onPedirAtencion: () -> Unit,
    onCancelarAtencion: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmando by rememberSaveable(clinica.identificador) { mutableStateOf(false) }
    val abierta = clinica.abiertaAhora
    val forma = RoundedCornerShape(Medidas.RadioLg)
    val borde = when {
        atencionAqui -> Colores.Ambar
        !abierta -> Colores.Borde
        alCentro -> Colores.Primario
        else -> Colores.BordeSuave
    }
    val direccion = listOf(clinica.direccion, clinica.distrito).filter { it.isNotBlank() }.joinToString(", ")
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(forma)
            .background(Colores.Superficie, forma)
            .border(BorderStroke(1.dp, borde), forma)
            // Como el enlace estirado de la web: toda la tarjeta lleva al detalle
            .clickable(role = Role.Button, onClickLabel = "Ver ${clinica.nombre}", onClick = onAbrir),
    ) {
        Foto(clinica, abierta, masCercana, atencionAqui)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = clinica.nombre,
                    color = if (abierta) Colores.TextoFuerte else Colores.TextoSuave,
                    fontFamily = Figtree,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(painterResource(R.drawable.ic_chevron), contentDescription = null, tint = Colores.TextoSecundario, modifier = Modifier.size(18.dp))
            }
            Dato(R.drawable.ic_ubicacion, direccion)
            clinica.distanciaTexto?.let { distancia ->
                Dato(R.drawable.ic_ruta, "a $distancia de ${if (origen == OrigenClinicas.Sede) "tu sede" else "tu ubicación"}")
            }

            Box(modifier = Modifier.padding(top = 4.dp)) {
                when {
                    atencionAqui && confirmando -> Confirmar(
                        onSi = {
                            confirmando = false
                            onCancelarAtencion()
                        },
                        onNo = { confirmando = false },
                    )
                    atencionAqui -> BotonPedida(cancelando = cancelando, onClick = { confirmando = true })
                    else -> BotonPedir(
                        abierta = abierta,
                        pidiendo = pidiendo,
                        habilitado = abierta && !pidiendo && !ocupado,
                        onClick = onPedirAtencion,
                    )
                }
            }
        }
    }
}

@Composable
private fun Foto(clinica: ClinicaResumen, abierta: Boolean, masCercana: Boolean, atencionAqui: Boolean) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Colores.SuperficieElevada)) {
        FotoClinica(
            url = clinica.fotoUrl,
            nombre = clinica.nombre,
            gris = !abierta,
            modifier = Modifier.fillMaxSize().alpha(if (abierta) 1f else 0.55f),
        )
        // Degradado hacia abajo para que la foto se funda con la tarjeta
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Colores.Fondo.copy(alpha = 0.78f))),
        )
        if (!abierta) {
            // Según el ancho de la foto, para que quepa en la diagonal
            val tamano = (maxWidth.value * 0.08f).coerceIn(16f, 32f).sp
            val estilo = TextStyle(
                fontFamily = BarlowCondensed,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.ExtraBold,
                fontSize = tamano,
                letterSpacing = 0.2.em,
            )
            val contorno = with(LocalDensity.current) { 1.5.dp.toPx() }
            Box(modifier = Modifier.align(Alignment.Center).rotate(ANGULO_DIAGONAL)) {
                Text("SIN SERVICIO", style = estilo, color = Colores.NeutroSuave, maxLines = 1, softWrap = false)
                Text(
                    "SIN SERVICIO",
                    style = estilo.copy(drawStyle = Stroke(width = contorno)),
                    color = Colores.TextoFuerte,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        if (masCercana) {
            Text(
                text = "Más cercana",
                color = if (atencionAqui) Colores.TextoFuerte else Colores.TextoSobrePrimario,
                fontFamily = Figtree,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .background(if (atencionAqui) Colores.Ambar else Colores.Primario, CircleShape)
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
private fun Dato(icono: Int, texto: String) {
    if (texto.isBlank()) return
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            painterResource(icono),
            contentDescription = null,
            tint = Colores.TextoTenue,
            modifier = Modifier.padding(top = 2.dp).size(16.dp),
        )
        Text(texto, color = Colores.TextoSecundario, fontFamily = Figtree, fontSize = 14.sp, lineHeight = 20.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** "Pedir atención" (amarillo) o, fuera de su horario, "Fuera de horario" (apagado): la recepción no atiende. */
@Composable
private fun BotonPedir(abierta: Boolean, pidiendo: Boolean, habilitado: Boolean, onClick: () -> Unit) {
    val fondo = if (abierta) Colores.Primario else Colores.SuperficieElevada
    val texto = if (abierta) Colores.TextoSobrePrimario else Colores.TextoSuave
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 44.dp)
            .alpha(if (habilitado || pidiendo) 1f else 0.6f)
            .clip(CircleShape)
            .background(fondo, CircleShape)
            .border(BorderStroke(1.5.dp, if (abierta) Colores.Primario else Colores.Borde), CircleShape)
            .clickable(enabled = habilitado, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
    ) {
        if (pidiendo) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.4.dp, color = texto)
        } else {
            Icon(painterResource(if (abierta) R.drawable.ic_qr else R.drawable.ic_reloj), contentDescription = null, tint = texto, modifier = Modifier.size(18.dp))
        }
        Text(
            if (abierta) "Pedir atención" else "Fuera de horario",
            color = texto,
            fontFamily = Figtree,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp,
        )
    }
}

/** Atención pedida: misma forma, en ámbar con letras blancas, calendario y flecha; tocarlo ofrece cancelarla. */
@Composable
private fun BotonPedida(cancelando: Boolean, onClick: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 44.dp)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Colores.AmbarClaro, Colores.Ambar)), CircleShape)
            .border(BorderStroke(1.dp, Colores.Ambar), CircleShape)
            .clickable(enabled = !cancelando, role = Role.Button, onClickLabel = "Cancelar tu atención", onClick = onClick)
            .padding(horizontal = 16.dp),
    ) {
        Icon(painterResource(R.drawable.ic_calendario), contentDescription = null, tint = Colores.TextoFuerte, modifier = Modifier.size(18.dp))
        Text(
            if (cancelando) "Cancelando…" else "Atención pedida para hoy",
            color = Colores.TextoFuerte,
            fontFamily = Figtree,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp,
            maxLines = 1,
        )
        Icon(
            painterResource(R.drawable.ic_chevron),
            contentDescription = null,
            tint = Colores.TextoFuerte.copy(alpha = 0.8f),
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun Confirmar(onSi: () -> Unit, onNo: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp),
    ) {
        Text(
            "¿Cancelar tu atención?",
            color = Colores.TextoFuerte,
            fontFamily = Figtree,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f),
        )
        Pildora("Sí", fondo = Colores.Peligro, borde = Colores.Peligro, texto = Colores.TextoFuerte, onClick = onSi)
        Pildora("No", fondo = Colores.Superficie, borde = Colores.Borde, texto = Colores.TextoSuave, onClick = onNo)
    }
}

@Composable
private fun Pildora(etiqueta: String, fondo: Color, borde: Color, texto: Color, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .defaultMinSize(minHeight = 36.dp)
            .clip(CircleShape)
            .background(fondo, CircleShape)
            .border(BorderStroke(1.dp, borde), CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
    ) {
        Text(etiqueta, color = texto, fontFamily = Figtree, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}
