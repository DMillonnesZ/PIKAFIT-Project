package com.pikafit.movil.feature.resultados.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pikafit.movil.core.dominio.modelo.ArchivoResultado
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.componentes.Alerta
import com.pikafit.movil.core.ui.componentes.Boton
import com.pikafit.movil.core.ui.tema.BarlowCondensed
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Medidas
import com.pikafit.movil.feature.resultados.presentacion.ResultadosEstado
import com.pikafit.movil.feature.resultados.presentacion.ResultadosViewModel
import com.pikafit.movil.feature.resultados.ui.componentes.LogoArchivo
import com.pikafit.movil.feature.resultados.ui.componentes.TipoArchivo
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** "2026-12-02", en la hora de Perú (como la web). */
private val FECHA_CARGA = DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneId.of("America/Lima"))

private fun fecha(iso: String): String = runCatching { FECHA_CARGA.format(Instant.parse(iso)) }.getOrDefault(iso.take(10))

/** "Examen de sangre.pdf" → "Examen de sangre". */
private fun sinExtension(nombre: String): String = nombre.replace(Regex("\\.[a-zA-Z0-9]{2,5}$"), "")

@Composable
fun ResultadosRuta(relleno: PaddingValues, viewModel: ResultadosViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val elegirPdf = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { elegidos ->
        viewModel.subir(elegidos.map { it.toString() })
    }
    ResultadosPantalla(
        estado = estado,
        relleno = relleno,
        acciones = AccionesResultados(
            elegir = { elegirPdf.launch(arrayOf("application/pdf")) },
            reintentar = viewModel::cargar,
            ver = viewModel::ver,
            pedirEliminar = viewModel::pedirEliminar,
            cancelarEliminar = viewModel::cancelarEliminar,
            eliminar = viewModel::eliminar,
        ),
    )
}

class AccionesResultados(
    val elegir: () -> Unit,
    val reintentar: () -> Unit,
    val ver: (ArchivoResultado) -> Unit,
    val pedirEliminar: (String) -> Unit,
    val cancelarEliminar: () -> Unit,
    val eliminar: (String) -> Unit,
)

/** "Mis resultados", como en la web: la cabecera de salud, el botón para subir y la tabla de archivos. */
@Composable
fun ResultadosPantalla(estado: ResultadosEstado, relleno: PaddingValues, acciones: AccionesResultados) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(Colores.Fondo)
            .padding(relleno)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 24.dp),
    ) {
        Cabecera()
        Text(
            buildAnnotatedString {
                append("Mis ")
                withStyle(SpanStyle(color = Colores.Primario)) { append("Resultados") }
            },
            color = Colores.TextoFuerte,
            fontFamily = BarlowCondensed,
            fontStyle = FontStyle.Italic,
            fontWeight = FontWeight.Black,
            fontSize = 38.sp,
            lineHeight = 40.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Subir(estado, acciones.elegir)

        if (estado.errorCarga != null && estado.datos == null) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Alerta(texto = estado.errorCarga)
                Boton("Reintentar", acciones.reintentar, compacto = true)
            }
        }
        estado.aviso?.let { Alerta(texto = it) }
        Tabla(estado, acciones)
    }
}

/** Arriba a la izquierda: el ícono de salud, "Tu acceso" y "/ Salud / Resultados". */
@Composable
private fun Cabecera() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(painterResource(R.drawable.ic_salud), contentDescription = null, tint = Colores.Primario, modifier = Modifier.size(34.dp))
        Column {
            Text("TU ACCESO", color = Colores.Primario, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, letterSpacing = 1.4.sp)
            Text(
                buildAnnotatedString {
                    listOf("Salud", "Resultados").forEachIndexed { indice, miga ->
                        if (indice > 0) append("  ")
                        withStyle(SpanStyle(color = Colores.Primario)) { append("/ ") }
                        append(miga)
                    }
                },
                color = Colores.TextoFuerte,
                fontFamily = BarlowCondensed,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Black,
                fontSize = 26.sp,
                lineHeight = 29.sp,
            )
        }
    }
}

/** Botón con borde amarillo centrado; mientras sube, el porcentaje. */
@Composable
private fun Subir(estado: ResultadosEstado, onElegir: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .alpha(if (estado.puedeSubir || estado.subiendo != null) 1f else 0.5f)
                .clip(CircleShape)
                .border(BorderStroke(1.5.dp, Colores.Primario), CircleShape)
                .clickable(enabled = estado.puedeSubir, role = Role.Button, onClick = onElegir)
                .padding(horizontal = 24.dp, vertical = 12.dp),
        ) {
            val subiendo = estado.subiendo
            if (subiendo != null) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Colores.Primario)
                Text("Subiendo $subiendo%", color = Colores.Primario, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            } else {
                Icon(painterResource(R.drawable.ic_clip), contentDescription = null, tint = Colores.Primario, modifier = Modifier.size(18.dp))
                Text("Subir nuevo archivo", color = Colores.Primario, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            }
        }
        if (estado.ayudaSubir.isNotEmpty()) {
            Text(estado.ayudaSubir, color = Colores.TextoTenue, fontFamily = Figtree, fontSize = 12.sp, textAlign = TextAlign.Center)
        }
    }
}

/** Tarjeta con la tabla de archivos (fecha, archivo y acciones) y la nota al pie. */
@Composable
private fun Tabla(estado: ResultadosEstado, acciones: AccionesResultados) {
    val forma = RoundedCornerShape(Medidas.RadioLg)
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(Colores.Superficie, forma)
            .border(BorderStroke(1.dp, Colores.Borde), forma)
            .padding(horizontal = 12.dp, vertical = 16.dp),
    ) {
        Column {
            Row(modifier = Modifier.padding(horizontal = 8.dp).padding(bottom = 12.dp)) {
                Encabezado("FECHA DE CARGA", Modifier.width(ANCHO_FECHA))
                Encabezado("TIPO DE ARCHIVO", Modifier.weight(1f).padding(start = 8.dp))
            }
            val datos = estado.datos
            when {
                datos == null -> Vacio(if (estado.errorCarga != null) "No se pudieron cargar tus resultados." else "Cargando tus resultados…")
                datos.archivos.isEmpty() -> Vacio("Aún no subes resultados.")
                else -> datos.archivos.forEach { archivo -> Fila(archivo, estado, acciones) }
            }
        }
        Text(
            "Mantener tu información de salud actualizada nos ayuda a optimizar y personalizar tu rutina de entrenamiento de manera efectiva.",
            color = Colores.TextoSuave,
            fontFamily = Figtree,
            fontSize = 14.sp,
            modifier = Modifier
                .drawBehind { drawRect(Colores.Primario, size = size.copy(width = 3.dp.toPx())) }
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun Fila(archivo: ArchivoResultado, estado: ResultadosEstado, acciones: AccionesResultados) {
    val confirmando = estado.porEliminar == archivo.codigo
    Column {
        Linea()
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(horizontal = 8.dp, vertical = 12.dp),
        ) {
            // La fecha con una línea a su derecha, como en el diseño
            Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.width(ANCHO_FECHA).fillMaxHeight()) {
                Text(fecha(archivo.subidoEn), color = Colores.TextoSuave, fontFamily = Figtree, fontSize = 14.sp)
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(1.dp)
                        .fillMaxHeight(0.4f)
                        .background(Colores.Borde),
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            ) {
                LogoArchivo(TipoArchivo.de(archivo.nombre))
                Text(sinExtension(archivo.nombre), color = Colores.TextoFuerte, fontFamily = Figtree, fontSize = 14.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                val ocupado = estado.eliminando != null
                if (confirmando) {
                    Accion(
                        if (estado.eliminando == archivo.codigo) "Eliminando…" else "Sí, eliminar",
                        color = Colores.Peligro,
                        habilitada = !ocupado,
                    ) { acciones.eliminar(archivo.codigo) }
                    Accion("No", habilitada = !ocupado, onClick = acciones.cancelarEliminar)
                } else {
                    Ver(abriendo = estado.abriendo == archivo.codigo) { acciones.ver(archivo) }
                    if (estado.puedeEliminar) Accion("Eliminar") { acciones.pedirEliminar(archivo.codigo) }
                }
            }
        }
    }
}

@Composable
private fun Ver(abriendo: Boolean, onClick: () -> Unit) {
    Text(
        if (abriendo) "Abriendo…" else "Ver",
        color = Colores.Primario,
        fontFamily = Figtree,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        textDecoration = TextDecoration.Underline,
        modifier = Modifier.clickable(enabled = !abriendo, role = Role.Button, onClick = onClick).padding(vertical = 8.dp),
    )
}

@Composable
private fun Accion(texto: String, color: Color = Colores.TextoTenue, habilitada: Boolean = true, onClick: () -> Unit) {
    Text(
        texto,
        color = color,
        fontFamily = Figtree,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        modifier = Modifier
            .alpha(if (habilitada) 1f else 0.5f)
            .clickable(enabled = habilitada, role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
    )
}

@Composable
private fun Encabezado(texto: String, modifier: Modifier) {
    Text(texto, color = Colores.TextoSuave, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, letterSpacing = 0.7.sp, modifier = modifier)
}

@Composable
private fun Vacio(texto: String) {
    Column {
        Linea()
        Text(
            texto,
            color = Colores.TextoSuave,
            fontFamily = Figtree,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        )
    }
}

@Composable
private fun Linea() {
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Colores.BordeSuave))
}

private val ANCHO_FECHA = 96.dp
