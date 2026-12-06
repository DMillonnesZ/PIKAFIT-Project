package com.pikafit.movil.feature.comunicados.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pikafit.movil.core.dominio.modelo.TipoComunicado
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.componentes.Alerta
import com.pikafit.movil.core.ui.componentes.Boton
import com.pikafit.movil.core.ui.componentes.TituloMarca
import com.pikafit.movil.core.ui.componentes.VarianteBoton
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Medidas
import com.pikafit.movil.feature.comunicados.presentacion.ComunicadosEstado
import com.pikafit.movil.feature.comunicados.presentacion.ComunicadosViewModel
import com.pikafit.movil.feature.comunicados.presentacion.agruparPorDia
import com.pikafit.movil.feature.comunicados.ui.componentes.TarjetaComunicado
import com.pikafit.movil.feature.comunicados.ui.componentes.tonoDe

@Composable
fun ComunicadosRuta(relleno: PaddingValues, viewModel: ComunicadosViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    ComunicadosPantalla(estado = estado, relleno = relleno, onFiltro = viewModel::filtrar, onVerMas = viewModel::verMas)
}

/** Comunicados, como en la web: filtros por tipo con cuántos hay y la lista agrupada por día. */
@Composable
fun ComunicadosPantalla(
    estado: ComunicadosEstado,
    relleno: PaddingValues,
    onFiltro: (TipoComunicado?) -> Unit,
    onVerMas: () -> Unit,
) {
    val lista = rememberLazyListState()
    val grupos = agruparPorDia(estado.filtrados, estado.ahoraMs)
    // Si llega desde una notificación, el comunicado queda a la vista (una vez)
    var desplazado by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(estado.comunicados, estado.ver) {
        val ver = estado.ver ?: return@LaunchedEffect
        if (desplazado || estado.comunicados == null) return@LaunchedEffect
        var posicion = CABECERA
        grupos.forEach { grupo ->
            posicion += 1
            grupo.comunicados.forEach { comunicado ->
                if (comunicado.identificador == ver) {
                    desplazado = true
                    lista.animateScrollToItem(posicion)
                    return@LaunchedEffect
                }
                posicion += 1
            }
        }
    }

    LazyColumn(
        state = lista,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 24.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(Colores.Fondo)
            .padding(relleno),
    ) {
        // Cabecera, aviso y filtros (CABECERA elementos antes de los días)
        item(key = "cabecera") {
            Column {
                Text("TU SEDE", color = Colores.Primario, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, letterSpacing = 1.4.sp)
                TituloMarca("Comunicados", modifier = Modifier.padding(top = 4.dp))
            }
        }
        item(key = "estado") {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                estado.error?.let { Alerta(texto = it) }
                if (estado.comunicados == null && estado.error == null) {
                    Text("Cargando comunicados…", color = Colores.TextoSuave, fontFamily = Figtree, fontSize = 14.sp)
                }
                if (estado.comunicados?.isEmpty() == true) Vacio()
                if (!estado.comunicados.isNullOrEmpty()) Filtros(estado, onFiltro)
            }
        }
        grupos.forEach { grupo ->
            item(key = "dia-${grupo.dia}") { NombreDia(grupo.dia) }
            items(grupo.comunicados, key = { it.identificador }) { comunicado ->
                TarjetaComunicado(
                    comunicado = comunicado,
                    destacado = comunicado.identificador == estado.ver,
                    ahoraMs = estado.ahoraMs,
                    modifier = Modifier.animateItem(),
                )
            }
        }
        if (estado.hayMas) {
            item(key = "mas") {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                    Boton(
                        texto = "Ver más comunicados",
                        onClick = onVerMas,
                        variante = VarianteBoton.Discreto,
                        cargando = estado.cargandoMas,
                        compacto = true,
                    )
                }
            }
        }
    }
}

/** Elementos de la lista antes del primer día. */
private const val CABECERA = 2

/** Filtro por tipo: solo los tipos que hay, con cuántos; en una fila que se desliza. */
@Composable
private fun Filtros(estado: ComunicadosEstado, onFiltro: (TipoComunicado?) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            // La fila llega hasta los bordes de la pantalla al deslizarse, como en la web
            .layout { medible, restricciones ->
                val extra = 16.dp.roundToPx()
                val ubicado = medible.measure(restricciones.copy(maxWidth = restricciones.maxWidth + extra * 2))
                layout(restricciones.maxWidth, ubicado.height) { ubicado.place(-extra, 0) }
            }
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Filtro("Todos", estado.comunicados.orEmpty().size, elegido = estado.filtro == null, color = Colores.Primario) { onFiltro(null) }
        estado.tiposPresentes.forEach { presente ->
            Filtro(
                texto = presente.tipo.plural,
                cantidad = presente.cantidad,
                elegido = estado.filtro == presente.tipo,
                color = tonoDe(presente.tipo).color,
            ) { onFiltro(presente.tipo) }
        }
    }
}

@Composable
private fun Filtro(texto: String, cantidad: Int, elegido: Boolean, color: Color, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .defaultMinSize(minHeight = 36.dp)
            .clip(CircleShape)
            .background(if (elegido) color else Colores.Superficie, CircleShape)
            .border(BorderStroke(1.dp, if (elegido) color else Colores.Borde), CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { selected = elegido }
            .padding(horizontal = 16.dp),
    ) {
        Text(
            texto,
            color = if (elegido) Colores.TextoSobrePrimario else Colores.TextoSuave,
            fontFamily = Figtree,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .defaultMinSize(minWidth = 22.dp)
                .height(22.dp)
                .background(if (elegido) Color(0x2E000000) else Colores.NeutroSuave, CircleShape)
                .padding(horizontal = 6.dp),
        ) {
            Text(
                "$cantidad",
                color = if (elegido) Colores.TextoSobrePrimario else Colores.TextoSuave,
                fontFamily = Figtree,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
            )
        }
    }
}

/** "Hoy", "Ayer"…: con un punto amarillo y una línea que se estira hasta el borde. */
@Composable
private fun NombreDia(dia: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(top = 8.dp),
    ) {
        Box(modifier = Modifier.size(8.dp).background(Colores.Primario, CircleShape))
        Text(dia, color = Colores.TextoFuerte, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, letterSpacing = 0.5.sp)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(Colores.Borde, Color.Transparent))),
        )
    }
}

@Composable
private fun Vacio() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(Colores.Superficie, RoundedCornerShape(Medidas.RadioLg))
            .drawBehind {
                drawRoundRect(
                    color = Colores.BordeSuave,
                    cornerRadius = CornerRadius(Medidas.RadioLg.toPx()),
                    style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
                )
            }
            .padding(horizontal = 16.dp, vertical = 32.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(bottom = 8.dp)
                .size(64.dp)
                .background(Colores.PrimarioSuave, CircleShape)
                .border(BorderStroke(1.5.dp, Colores.PrimarioBorde), CircleShape),
        ) {
            Icon(painterResource(R.drawable.ic_campana), contentDescription = null, tint = Colores.Primario, modifier = Modifier.size(28.dp))
        }
        Text("Aún no hay comunicados", color = Colores.TextoFuerte, fontFamily = Figtree, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text("Cuando tu gimnasio publique uno, lo verás aquí.", color = Colores.TextoSuave, fontFamily = Figtree, fontSize = 14.sp)
    }
}
