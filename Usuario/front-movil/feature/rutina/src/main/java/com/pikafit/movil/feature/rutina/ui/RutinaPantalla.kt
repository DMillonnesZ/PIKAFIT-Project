package com.pikafit.movil.feature.rutina.ui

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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pikafit.movil.core.dominio.modelo.Objetivo
import com.pikafit.movil.core.dominio.modelo.Recomendacion
import com.pikafit.movil.core.dominio.modelo.RutinaResumen
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.componentes.Alerta
import com.pikafit.movil.core.ui.componentes.Boton
import com.pikafit.movil.core.ui.componentes.TipoAlerta
import com.pikafit.movil.core.ui.componentes.TituloMarca
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Medidas
import com.pikafit.movil.feature.rutina.presentacion.RutinaEstado
import com.pikafit.movil.feature.rutina.presentacion.RutinaViewModel
import com.pikafit.movil.feature.rutina.ui.componentes.TarjetaRutina

@Composable
fun RutinaRuta(relleno: PaddingValues, viewModel: RutinaViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    RutinaPantalla(
        estado = estado,
        relleno = relleno,
        onObjetivo = viewModel::elegirObjetivo,
        onAnalizar = viewModel::analizar,
        onFiltro = viewModel::filtrar,
        onAbrir = viewModel::abrir,
    )
    estado.abierta?.let { codigo -> DetalleRutinaHoja(codigo = codigo, onCerrar = viewModel::cerrar) }
}

/** Rutina de hoy, como en la web: el pedido a la IA, lo que dicen sus resultados y las rutinas del gimnasio. */
@Composable
fun RutinaPantalla(
    estado: RutinaEstado,
    relleno: PaddingValues,
    onObjetivo: (Objetivo) -> Unit,
    onAnalizar: () -> Unit,
    onFiltro: (Objetivo?) -> Unit,
    onAbrir: (String) -> Unit,
) {
    val datos = estado.recomendacion
    Column(
        verticalArrangement = Arrangement.spacedBy(24.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(Colores.Fondo)
            .padding(relleno)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 24.dp),
    ) {
        Column {
            Antetitulo("TU ENTRENAMIENTO")
            TituloMarca("Rutina de hoy", modifier = Modifier.padding(top = 4.dp))
            Text(
                "La IA lee los resultados de tu chequeo y elige las rutinas del gimnasio que te convienen. Las que podrían " +
                    "afectar tu salud no aparecen.",
                color = Colores.TextoSecundario,
                fontFamily = Figtree,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        estado.error?.let { Alerta(texto = it) }
        if (estado.cargando) Latiendo("Cargando tu análisis…")

        if (datos != null && !datos.disponible) {
            Alerta(texto = "El análisis con IA no está disponible por ahora. Vuelve a intentarlo más tarde.", tipo = TipoAlerta.Aviso)
        }
        // Los resultados se suben al elegir la clínica (es obligatorio): aquí ya están
        if (datos != null && datos.disponible && datos.conResultados) {
            Pedido(datos, estado.objetivo, estado.analizando, onObjetivo, onAnalizar)
        }
        if (datos != null && datos.analizada && !estado.analizando) Analisis(datos, onAbrir)

        // Las rutinas que el gimnasio publica para todos los socios, sin las que la IA restringe por su salud
        val catalogo = estado.catalogo
        if (catalogo != null && !estado.analizando) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Subtitulo("Rutinas del gimnasio")
                if (catalogo.rutinas.isEmpty()) {
                    Ninguna("El gimnasio aún no publica rutinas. Pregunta en recepción.")
                } else {
                    if (!catalogo.analizada) {
                        Ninguna("Analiza tus resultados: te marcamos las que te convienen y quitamos las que podrían afectar tu salud.")
                    }
                    if (estado.objetivosDelCatalogo.size > 1) Filtros(estado.objetivosDelCatalogo, estado.filtro, onFiltro)
                    ListaRutinas(estado.delCatalogo, onAbrir)
                }
            }
        }
    }
}

@Composable
private fun Pedido(
    datos: Recomendacion,
    objetivo: Objetivo?,
    analizando: Boolean,
    onObjetivo: (Objetivo) -> Unit,
    onAnalizar: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Subtitulo("¿Qué buscas?")
        Chips {
            Objetivo.entries.forEach { opcion ->
                Chip(opcion.texto, elegido = objetivo == opcion, habilitado = !analizando) { onObjetivo(opcion) }
            }
        }
        if (datos.desactualizada) {
            Alerta(texto = "Cambiaste tus resultados: vuelve a analizarlos para actualizar tus rutinas.", tipo = TipoAlerta.Aviso)
        }
        Boton(
            texto = if (datos.analizada) "Volver a analizar" else "Analizar mis resultados",
            onClick = onAnalizar,
            cargando = analizando,
            compacto = true,
        )
        if (analizando) Latiendo("Leyendo tus resultados con IA… puede tardar hasta un minuto.")
    }
}

@Composable
private fun Analisis(datos: Recomendacion, onAbrir: (String) -> Unit) {
    val forma = RoundedCornerShape(Medidas.RadioLg)
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(Colores.Superficie, forma)
            .border(BorderStroke(1.dp, Colores.PrimarioBorde), forma)
            .padding(20.dp),
    ) {
        Subtitulo("Lo que dicen tus resultados")
        Text(datos.resumen.orEmpty(), color = Colores.Texto, fontFamily = Figtree, fontSize = 15.sp, lineHeight = 22.sp)
        if (datos.cuidados.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                datos.cuidados.forEach { cuidado ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(modifier = Modifier.padding(top = 6.dp).size(8.dp).background(Colores.Primario, CircleShape))
                        Text(cuidado, color = Colores.TextoFuerte, fontFamily = Figtree, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                }
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Subtitulo("Recomendadas para ti")
        if (datos.recomendadas.isEmpty()) {
            Ninguna("Por ahora ninguna rutina del gimnasio encaja: consulta con tu entrenador.")
        } else {
            ListaRutinas(datos.recomendadas, onAbrir)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(painterResource(R.drawable.ic_info), contentDescription = null, tint = Colores.TextoTenue, modifier = Modifier.size(16.dp))
        Text(
            "La IA te orienta, no reemplaza a tu médico. Ante cualquier molestia, detente y consulta.",
            color = Colores.TextoTenue,
            fontFamily = Figtree,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun ListaRutinas(rutinas: List<RutinaResumen>, onAbrir: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        rutinas.forEach { rutina -> TarjetaRutina(rutina, onAbrir = { onAbrir(rutina.codigo) }) }
    }
}

@Composable
private fun Filtros(objetivos: List<Objetivo>, filtro: Objetivo?, onFiltro: (Objetivo?) -> Unit) {
    Chips {
        Chip("Todas", elegido = filtro == null) { onFiltro(null) }
        objetivos.forEach { opcion -> Chip(opcion.texto, elegido = filtro == opcion) { onFiltro(opcion) } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Chips(contenido: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { contenido() }
}

/** Píldora de objetivo: amarilla la elegida. */
@Composable
private fun Chip(texto: String, elegido: Boolean, habilitado: Boolean = true, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .defaultMinSize(minHeight = 38.dp)
            .alpha(if (habilitado) 1f else 0.6f)
            .clip(CircleShape)
            .background(if (elegido) Colores.Primario else Colores.Superficie, CircleShape)
            .border(BorderStroke(1.dp, if (elegido) Colores.Primario else Colores.Borde), CircleShape)
            .clickable(enabled = habilitado, role = Role.Button, onClick = onClick)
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
    }
}

@Composable
private fun Antetitulo(texto: String) {
    Text(texto, color = Colores.Primario, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, letterSpacing = 1.4.sp)
}

@Composable
private fun Subtitulo(texto: String) {
    Text(texto, color = Colores.TextoFuerte, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
}

@Composable
private fun Ninguna(texto: String) {
    Text(texto, color = Colores.TextoSuave, fontFamily = Figtree, fontSize = 14.sp)
}

/** Texto que late mientras espera. */
@Composable
private fun Latiendo(texto: String) {
    val latido = rememberInfiniteTransition(label = "latido")
    val opacidad by latido.animateFloat(
        initialValue = 1f,
        targetValue = 0.45f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "opacidad",
    )
    Text(texto, color = Colores.TextoSuave, fontFamily = Figtree, fontSize = 14.sp, modifier = Modifier.alpha(opacidad))
}
