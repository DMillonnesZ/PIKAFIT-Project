package com.pikafit.movil.feature.clinicas.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.pikafit.movil.core.dominio.modelo.ComoLlegar
import com.pikafit.movil.core.dominio.modelo.DetalleClinica
import com.pikafit.movil.core.dominio.modelo.Indicacion
import com.pikafit.movil.core.dominio.modelo.OpcionRuta
import com.pikafit.movil.core.dominio.modelo.Punto
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.componentes.Alerta
import com.pikafit.movil.core.ui.componentes.Boton
import com.pikafit.movil.core.ui.componentes.TipoAlerta
import com.pikafit.movil.core.ui.componentes.TituloMarca
import com.pikafit.movil.core.ui.componentes.VarianteBoton
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Medidas
import com.pikafit.movil.core.ui.tema.Movimiento
import com.pikafit.movil.core.ui.tema.Titulos
import com.pikafit.movil.feature.clinicas.presentacion.DetalleClinicaEstado
import com.pikafit.movil.feature.clinicas.presentacion.DetalleClinicaViewModel
import com.pikafit.movil.feature.clinicas.ui.componentes.FotoClinica
import com.pikafit.movil.feature.clinicas.ui.componentes.MapaRuta

/** Indicaciones que se ven de entrada; el resto aparece al tocar los tres puntos. */
private const val VISIBLES = 4

@Composable
fun DetalleClinicaRuta(
    relleno: PaddingValues,
    onVolver: () -> Unit,
    viewModel: DetalleClinicaViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val ciclo = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, ciclo) {
        ciclo.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.vigilar() }
    }
    DetalleClinicaPantalla(
        estado = estado,
        relleno = relleno,
        onVolver = onVolver,
        onModo = viewModel::elegirModo,
        onReintentarRuta = viewModel::reintentarRuta,
    )
}

/** Una clínica, como en la web: cómo llegar con el mapa, su foto, el horario y qué llevar el día del chequeo. */
@Composable
fun DetalleClinicaPantalla(
    estado: DetalleClinicaEstado,
    relleno: PaddingValues,
    onVolver: () -> Unit,
    onModo: (String) -> Unit,
    onReintentarRuta: () -> Unit,
) {
    val detalle = estado.detalle
    Column(
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(Colores.Fondo)
            .padding(relleno)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 48.dp),
    ) {
        when {
            detalle == null && estado.error != null -> {
                Volver(onVolver)
                Alerta(texto = estado.error.orEmpty())
            }
            detalle == null -> {
                Volver(onVolver)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                        .background(Colores.Superficie, RoundedCornerShape(Medidas.RadioLg)),
                )
            }
            else -> {
                Cabecera(detalle, onVolver)
                PanelComoLlegar(estado, detalle.mapaUrl, onModo, onReintentarRuta)
                TarjetaFoto(detalle)
                TarjetaHorario(detalle)
                if (detalle.guia.isNotEmpty()) TarjetaGuia(detalle.guia)
            }
        }
    }
}

@Composable
private fun Volver(onVolver: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .border(BorderStroke(1.dp, Colores.BordeSuave), CircleShape)
            .clickable(role = Role.Button, onClickLabel = "Volver a las clínicas", onClick = onVolver),
    ) {
        Icon(
            painterResource(R.drawable.ic_flecha_atras),
            contentDescription = "Volver a las clínicas",
            tint = Colores.TextoSuave,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** La flecha y, a su lado, el nombre con su dirección y la distancia. */
@Composable
private fun Cabecera(detalle: DetalleClinica, onVolver: () -> Unit) {
    val direccion = listOf(detalle.direccion, detalle.distrito, detalle.provincia).filter { it.isNotBlank() }.joinToString(", ")
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Volver(onVolver)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            TituloMarca(detalle.nombre, estilo = Titulos.Mediano)
            Dato(R.drawable.ic_ubicacion, direccion)
            detalle.distanciaTexto?.let { Dato(R.drawable.ic_ruta, "a $it de tu ubicación") }
        }
    }
}

@Composable
private fun Dato(icono: Int, texto: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(icono), contentDescription = null, tint = Colores.TextoTenue, modifier = Modifier.size(16.dp))
        Text(texto, color = Colores.TextoSecundario, fontFamily = Figtree, fontSize = 14.sp)
    }
}

@Composable
private fun Tarjeta(
    modifier: Modifier = Modifier,
    sinRelleno: Boolean = false,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    val forma = RoundedCornerShape(Medidas.RadioLg)
    Column(
        verticalArrangement = Arrangement.spacedBy(if (sinRelleno) 0.dp else 12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(forma)
            .background(Colores.Superficie, forma)
            .border(BorderStroke(1.dp, Colores.BordeSuave), forma)
            .padding(if (sinRelleno) 0.dp else 20.dp),
        content = contenido,
    )
}

@Composable
private fun TituloTarjeta(texto: String, icono: Int? = null) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        icono?.let { Icon(painterResource(it), contentDescription = null, tint = Colores.Primario, modifier = Modifier.size(18.dp)) }
        Text(texto, color = Colores.TextoFuerte, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
    }
}

// Cómo llegar

@Composable
private fun PanelComoLlegar(
    estado: DetalleClinicaEstado,
    mapaClinica: String,
    onModo: (String) -> Unit,
    onReintentar: () -> Unit,
) {
    val enlaces = LocalUriHandler.current
    val ruta = estado.ruta
    val opcion = estado.opcion
    Tarjeta {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Cómo llegar", color = Colores.TextoFuerte, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
                Text(
                    "Consulta la ruta, el tiempo estimado y las opciones de transporte.",
                    color = Colores.TextoSecundario,
                    fontFamily = Figtree,
                    fontSize = 14.sp,
                )
            }
            when {
                estado.problemaRuta != null -> {
                    Alerta(texto = estado.problemaRuta.orEmpty(), tipo = TipoAlerta.Aviso)
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        AbrirEnMaps { enlaces.openUri(mapaClinica) }
                        Boton("Reintentar", onReintentar, variante = VarianteBoton.Enlace)
                    }
                }
                ruta == null || opcion == null -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .background(Colores.SuperficieElevada, RoundedCornerShape(Medidas.RadioMd)),
                )
                else -> ConRuta(ruta, opcion, estado.posicion, onModo) { enlaces.openUri(it) }
            }
        }
    }
}

@Composable
private fun ConRuta(
    ruta: ComoLlegar,
    opcion: OpcionRuta,
    posicion: Punto?,
    onModo: (String) -> Unit,
    onAbrirMapa: (String) -> Unit,
) {
    var todas by rememberSaveable(opcion.modo) { mutableStateOf(false) }
    MapaRuta(
        desde = ruta.desde,
        hasta = ruta.hasta,
        desdeUbicacion = !ruta.desdeSede,
        trazo = opcion.trazo,
        enVivo = if (ruta.desdeSede) null else posicion,
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp)
            .clip(RoundedCornerShape(Medidas.RadioMd)),
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
    ) {
        ruta.opciones.forEach { modo ->
            PestanaModo(
                opcion = modo,
                elegida = modo.modo == opcion.modo,
                onClick = { onModo(modo.modo) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    }
    if (ruta.mensaje.isNotBlank()) {
        Text(ruta.mensaje, color = Colores.TextoTenue, fontFamily = Figtree, fontSize = 12.sp)
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Indicaciones", color = Colores.TextoFuerte, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        if (opcion.disponible) {
            Indicaciones(opcion.indicaciones, todas) { todas = !todas }
        } else {
            Text(opcion.mensaje.orEmpty(), color = Colores.TextoSecundario, fontFamily = Figtree, fontSize = 14.sp)
        }
    }
    AbrirEnMaps { onAbrirMapa(opcion.mapaUrl) }
}

@Composable
private fun PestanaModo(opcion: OpcionRuta, elegida: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val forma = RoundedCornerShape(Medidas.RadioMd)
    val color = if (elegida) Colores.Primario else Colores.TextoSuave
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        modifier = modifier
            .clip(forma)
            .background(if (elegida) Colores.PrimarioSuave else Colores.SuperficieElevada, forma)
            .border(BorderStroke(1.5.dp, if (elegida) Colores.Primario else Colores.BordeSuave), forma)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
    ) {
        Icon(painterResource(iconoModo(opcion.modo)), contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Text(
            opcion.nombre,
            color = color,
            fontFamily = Figtree,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp),
        )
        Text(
            text = if (opcion.disponible) {
                listOfNotNull(opcion.duracionTexto, opcion.distanciaTexto).joinToString(" · ")
            } else {
                "En Google Maps"
            },
            color = if (elegida) Colores.AvisoTexto else Colores.TextoSecundario,
            fontFamily = Figtree,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
        )
    }
}

/** Las primeras indicaciones a la vista; el resto se despliega hacia abajo con los tres puntos. */
@Composable
private fun Indicaciones(pasos: List<Indicacion>, todas: Boolean, onAlternar: () -> Unit) {
    val primeras = pasos.take(VISIBLES)
    val resto = pasos.drop(VISIBLES)
    Column {
        primeras.forEachIndexed { indice, paso -> Paso(paso, linea = indice < primeras.lastIndex || resto.isNotEmpty()) }
        AnimatedVisibility(
            visible = todas,
            enter = expandVertically(tween(Movimiento.MEDIA, easing = Movimiento.CurvaSalida)) + fadeIn(tween(Movimiento.MEDIA)),
            exit = shrinkVertically(tween(Movimiento.MEDIA, easing = Movimiento.CurvaSalida)) + fadeOut(tween(Movimiento.MEDIA)),
        ) {
            Column { resto.forEachIndexed { indice, paso -> Paso(paso, linea = indice < resto.lastIndex) } }
        }
        if (resto.isNotEmpty()) VerMas(cantidad = resto.size, abiertas = todas, onClick = onAlternar)
    }
}

@Composable
private fun Paso(paso: Indicacion, linea: Boolean) {
    Column {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(34.dp).background(Colores.SuperficieElevada, CircleShape),
            ) {
                Icon(painterResource(iconoIndicacion(paso.icono)), contentDescription = null, tint = Colores.Primario, modifier = Modifier.size(18.dp))
            }
            Text(paso.texto, color = Colores.TextoSuave, fontFamily = Figtree, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.weight(1f))
            paso.distanciaTexto?.let {
                Text(it, color = Colores.TextoSecundario, fontFamily = Figtree, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1)
            }
        }
        if (linea) Linea()
    }
}

@Composable
private fun VerMas(cantidad: Int, abiertas: Boolean, onClick: () -> Unit) {
    val giro by animateFloatAsState(if (abiertas) 90f else 0f, tween(Movimiento.MEDIA, easing = Movimiento.CurvaSalida), label = "puntos")
    Box(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.size(18.dp).rotate(giro),
            ) {
                repeat(3) { Box(modifier = Modifier.size(4.dp).background(Colores.Primario, CircleShape)) }
            }
            Text(
                text = when {
                    abiertas -> "Ver menos"
                    cantidad == 1 -> "Ver 1 indicación más"
                    else -> "Ver $cantidad indicaciones más"
                },
                color = Colores.Primario,
                fontFamily = Figtree,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
            )
        }
    }
}

/** Píldora con borde: abre la ruta en Google Maps. */
@Composable
private fun AbrirEnMaps(onClick: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .defaultMinSize(minHeight = 46.dp)
            .clip(CircleShape)
            .border(BorderStroke(1.5.dp, Colores.Borde), CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
    ) {
        Icon(painterResource(R.drawable.ic_enlace_externo), contentDescription = null, tint = Colores.TextoFuerte, modifier = Modifier.size(18.dp))
        Text("Abrir en Google Maps", color = Colores.TextoFuerte, fontFamily = Figtree, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

private fun iconoModo(modo: String): Int = when (modo) {
    "transporte" -> R.drawable.ic_bus
    "pie" -> R.drawable.ic_caminar
    else -> R.drawable.ic_auto
}

/** El back elige el ícono de cada maniobra. */
private fun iconoIndicacion(icono: String): Int = when (icono) {
    "derecha" -> R.drawable.ic_giro_derecha
    "izquierda" -> R.drawable.ic_giro_izquierda
    "vuelta" -> R.drawable.ic_giro_vuelta
    "ovalo" -> R.drawable.ic_giro_ovalo
    "llegada" -> R.drawable.ic_ubicacion
    "bus" -> R.drawable.ic_bus
    "caminar" -> R.drawable.ic_caminar
    "salida" -> R.drawable.ic_giro_salida
    else -> R.drawable.ic_giro_recto
}

// Foto, horario y guía

@Composable
private fun TarjetaFoto(detalle: DetalleClinica) {
    val enlaces = LocalUriHandler.current
    Tarjeta(sinRelleno = true) {
        FotoClinica(
            url = detalle.fotoUrl,
            nombre = detalle.nombre,
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
        )
        val telefono = detalle.telefono?.takeIf { it.isNotBlank() }
        if (detalle.descripcion.isNotBlank() || telefono != null) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                if (detalle.descripcion.isNotBlank()) {
                    Text(detalle.descripcion, color = Colores.TextoSecundario, fontFamily = Figtree, fontSize = 14.sp, lineHeight = 22.sp)
                }
                telefono?.let { numero ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(Medidas.RadioSm))
                            .clickable(role = Role.Button, onClickLabel = "Llamar") {
                                enlaces.openUri("tel:${numero.filter { it.isDigit() || it == '+' }}")
                            },
                    ) {
                        Icon(painterResource(R.drawable.ic_telefono), contentDescription = null, tint = Colores.TextoSuave, modifier = Modifier.size(18.dp))
                        Text(numero, color = Colores.TextoSuave, fontFamily = Figtree, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaHorario(detalle: DetalleClinica) {
    if (detalle.horario.isEmpty()) return
    Tarjeta {
        TituloTarjeta("Horario", R.drawable.ic_reloj)
        Column {
            detalle.horario.forEachIndexed { indice, dia ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Text(dia.nombre, color = Colores.TextoSuave, fontFamily = Figtree, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    val abierto = dia.abierto && dia.apertura != null && dia.cierre != null
                    Text(
                        text = if (abierto) "${dia.apertura} – ${dia.cierre}" else "Cerrado",
                        color = if (abierto) Colores.TextoFuerte else Colores.TextoTenue,
                        fontFamily = Figtree,
                        fontWeight = if (abierto) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 14.sp,
                    )
                }
                if (indice < detalle.horario.lastIndex) Linea()
            }
        }
    }
}

@Composable
private fun TarjetaGuia(guia: List<String>) {
    Tarjeta {
        TituloTarjeta("Antes de ir")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            guia.forEachIndexed { indice, paso ->
                Row {
                    Text(
                        "${indice + 1}.",
                        color = Colores.Primario,
                        fontFamily = Figtree,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        modifier = Modifier.width(20.dp),
                    )
                    Text(paso, color = Colores.TextoSecundario, fontFamily = Figtree, fontSize = 14.sp, lineHeight = 21.sp)
                }
            }
        }
    }
}

@Composable
private fun Linea() {
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Colores.BordeSuave))
}
