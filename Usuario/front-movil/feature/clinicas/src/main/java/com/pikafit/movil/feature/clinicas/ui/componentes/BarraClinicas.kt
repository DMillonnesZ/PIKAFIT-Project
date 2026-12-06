package com.pikafit.movil.feature.clinicas.ui.componentes

import androidx.compose.animation.core.LinearOutSlowInEasing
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.componentes.Casilla
import com.pikafit.movil.core.ui.componentes.Desplegable
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Medidas
import com.pikafit.movil.feature.clinicas.presentacion.Orden

/**
 * Barra sobre el carrusel de clínicas, como en la web: buscador (nombre o distrito), desde dónde ordenar (cerca de
 * mí o de mi sede), filtros (solo las que atienden ahora) y el botón para escanear el QR de la recepción.
 */
@Composable
fun BarraClinicas(
    busqueda: String,
    onBuscar: (String) -> Unit,
    orden: Orden,
    ubicacionPermitida: Boolean,
    onOrden: (Orden) -> Unit,
    onPedirUbicacion: () -> Unit,
    conServicio: Boolean,
    onConServicio: (Boolean) -> Unit,
    puedeEscanear: Boolean,
    destacarQr: Boolean,
    onEscanear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val forma = RoundedCornerShape(Medidas.RadioLg)
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .background(Colores.Superficie, forma)
            .border(BorderStroke(1.dp, Colores.BordeSuave), forma)
            .padding(12.dp),
    ) {
        Buscador(busqueda, onBuscar)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            MenuOrden(
                cercaDeMi = orden == Orden.CercaDeMi && ubicacionPermitida,
                ubicacionPermitida = ubicacionPermitida,
                onOrden = onOrden,
                onPedirUbicacion = onPedirUbicacion,
                modifier = Modifier.weight(1f),
            )
            MenuFiltros(conServicio, onConServicio)
            BotonQr(habilitado = puedeEscanear, destacado = destacarQr, onClick = onEscanear)
        }
    }
}

@Composable
private fun Buscador(busqueda: String, onBuscar: (String) -> Unit) {
    val forma = RoundedCornerShape(Medidas.RadioMd)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(Colores.Fondo, forma)
            .border(BorderStroke(1.dp, Colores.BordeSuave), forma)
            .padding(start = 16.dp, end = 12.dp),
    ) {
        Icon(painterResource(R.drawable.ic_buscar), contentDescription = null, tint = Colores.TextoTenue, modifier = Modifier.size(18.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (busqueda.isEmpty()) {
                Text("Buscar clínica o distrito…", color = Colores.TextoPlaceholder, fontFamily = Figtree, fontSize = 14.sp)
            }
            BasicTextField(
                value = busqueda,
                onValueChange = onBuscar,
                singleLine = true,
                textStyle = TextStyle(color = Colores.TextoFuerte, fontFamily = Figtree, fontSize = 14.sp),
                cursorBrush = SolidColor(Colores.Primario),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (busqueda.isNotEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Colores.NeutroSuave)
                    .clickable(role = Role.Button, onClickLabel = "Borrar búsqueda") { onBuscar("") },
            ) {
                Icon(painterResource(R.drawable.ic_cerrar), contentDescription = "Borrar búsqueda", tint = Colores.TextoSuave, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun MenuOrden(
    cercaDeMi: Boolean,
    ubicacionPermitida: Boolean,
    onOrden: (Orden) -> Unit,
    onPedirUbicacion: () -> Unit,
    modifier: Modifier,
) {
    Desplegable(
        etiqueta = "Ordenar clínicas",
        modifier = modifier,
        boton = {
            Icon(painterResource(R.drawable.ic_ubicacion), contentDescription = null, modifier = Modifier.size(16.dp))
            Text(
                if (cercaDeMi) "Cerca de mí" else "Cerca de mi sede",
                fontFamily = Figtree,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                maxLines = 1,
            )
            Icon(
                painterResource(R.drawable.ic_chevron),
                contentDescription = null,
                tint = Colores.TextoTenue,
                modifier = Modifier.size(16.dp).rotate(90f),
            )
        },
    ) { cerrar ->
        Opcion(
            texto = "Cerca de mí",
            detalle = if (ubicacionPermitida) "Desde donde estás ahora" else "Toca para permitir tu ubicación",
            elegida = cercaDeMi,
            onClick = {
                // Sin el permiso se pide aquí mismo: el orden cambia cuando lo da
                if (!ubicacionPermitida) onPedirUbicacion()
                onOrden(Orden.CercaDeMi)
                cerrar()
            },
        )
        Opcion(
            texto = "Cerca de mi sede",
            detalle = "Desde la sede donde entrenas",
            elegida = !cercaDeMi,
            onClick = {
                onOrden(Orden.CercaDeMiSede)
                cerrar()
            },
        )
    }
}

@Composable
private fun Opcion(texto: String, detalle: String, elegida: Boolean, onClick: () -> Unit) {
    val forma = RoundedCornerShape(Medidas.RadioSm)
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(if (elegida) Colores.PrimarioSuave else Colores.SuperficieElevada, forma)
            .border(BorderStroke(1.dp, if (elegida) Colores.PrimarioBorde else Colores.SuperficieElevada), forma)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(
            texto,
            color = if (elegida) Colores.Primario else Colores.TextoFuerte,
            fontFamily = Figtree,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
        )
        Text(detalle, color = Colores.TextoSecundario, fontFamily = Figtree, fontWeight = FontWeight.Medium, fontSize = 12.sp)
    }
}

@Composable
private fun MenuFiltros(conServicio: Boolean, onConServicio: (Boolean) -> Unit) {
    Desplegable(
        etiqueta = "Filtros",
        marcado = conServicio,
        boton = {
            Icon(painterResource(R.drawable.ic_filtro), contentDescription = null, modifier = Modifier.size(16.dp))
            Text("Filtros", fontFamily = Figtree, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            if (conServicio) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 20.dp)
                        .height(20.dp)
                        .background(Colores.Primario, CircleShape)
                        .padding(horizontal = 5.dp),
                ) {
                    Text("1", color = Colores.TextoSobrePrimario, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                }
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(8.dp)) {
            Text(
                "DISPONIBILIDAD",
                color = Colores.TextoTenue,
                fontFamily = Figtree,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp,
                letterSpacing = 0.9.sp,
            )
            Casilla(marcada = conServicio, onCambiar = onConServicio, texto = "Solo las que atienden ahora")
        }
    }
}

/** Escanear el QR de la recepción: amarillo con una atención pedida (con un pulso si ya está en la clínica). */
@Composable
private fun BotonQr(habilitado: Boolean, destacado: Boolean, onClick: () -> Unit) {
    val forma = RoundedCornerShape(Medidas.RadioMd)
    val pulso = rememberInfiniteTransition(label = "pulsoQr")
    val avance by pulso.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(PULSO_MS, easing = LinearOutSlowInEasing)),
        label = "avancePulso",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
            .drawBehind {
                if (!destacado) return@drawBehind
                // Anillo que se abre 12 dp y se desvanece, como el pulso de la web
                val abre = 12.dp.toPx() * avance
                drawRoundRect(
                    color = Colores.Primario.copy(alpha = 0.45f * (1f - avance)),
                    topLeft = Offset(-abre, -abre),
                    size = Size(size.width + abre * 2, size.height + abre * 2),
                    cornerRadius = CornerRadius(Medidas.RadioMd.toPx() + abre),
                )
            }
            .clip(forma)
            .background(if (habilitado) Colores.Primario else Colores.SuperficieElevada, forma)
            .border(BorderStroke(1.dp, if (habilitado) Colores.Primario else Colores.BordeSuave), forma)
            .clickable(enabled = habilitado, role = Role.Button, onClickLabel = "Escanear el QR de recepción", onClick = onClick),
    ) {
        Icon(
            painterResource(R.drawable.ic_qr),
            contentDescription = if (habilitado) "Escanear el QR de recepción" else "Pide tu atención en una clínica para escanear su QR",
            tint = if (habilitado) Colores.TextoSobrePrimario else Colores.TextoTenue,
            modifier = Modifier.size(20.dp),
        )
    }
}

private const val PULSO_MS = 1_800
