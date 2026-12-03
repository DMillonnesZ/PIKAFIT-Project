package com.pikafit.movil.feature.coach.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pikafit.movil.core.dominio.plataforma.OpcionVoz
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.componentes.Alerta
import com.pikafit.movil.core.ui.componentes.TituloMarca
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Medidas
import com.pikafit.movil.feature.coach.presentacion.CoachEstado
import com.pikafit.movil.feature.coach.presentacion.CoachEstado.Companion.CLAVE_SALUDO
import com.pikafit.movil.feature.coach.presentacion.CoachEstado.Companion.SUGERENCIAS
import com.pikafit.movil.feature.coach.presentacion.CoachViewModel
import com.pikafit.movil.feature.coach.ui.componentes.AccionesBarra
import com.pikafit.movil.feature.coach.ui.componentes.BarraEntrada
import com.pikafit.movil.feature.coach.ui.componentes.BotonEscuchar
import com.pikafit.movil.feature.coach.ui.componentes.Burbuja
import com.pikafit.movil.feature.coach.ui.componentes.ContenidoSocio
import com.pikafit.movil.feature.coach.ui.componentes.Puntos
import com.pikafit.movil.feature.coach.ui.componentes.TextoCoach

private val TIPOS_ADJUNTO = arrayOf("image/jpeg", "image/png", "image/webp", "application/pdf")

/** La voz del coach: qué mensaje suena y qué voces del celular puede elegir. */
data class EstadoVoz(
    val disponible: Boolean,
    val leyendo: Int?,
    val opciones: List<OpcionVoz>,
    val elegida: String?,
)

@Composable
fun CoachRuta(relleno: PaddingValues, viewModel: CoachViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val disponible by viewModel.vozDisponible.collectAsStateWithLifecycle()
    val leyendo by viewModel.leyendo.collectAsStateWithLifecycle()
    val opciones by viewModel.voces.collectAsStateWithLifecycle()
    val elegida by viewModel.vozElegida.collectAsStateWithLifecycle()
    val contexto = LocalContext.current

    val elegirArchivos = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { elegidos ->
        viewModel.adjuntar(elegidos.map { it.toString() })
    }
    val pedirMicrofono = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        if (concedido) viewModel.dictar() else viewModel.sinPermisoMicrofono()
    }

    CoachPantalla(
        estado = estado,
        voz = EstadoVoz(disponible, leyendo, opciones, elegida),
        relleno = relleno,
        enviar = viewModel::enviar,
        quitar = viewModel::quitar,
        escuchar = viewModel::escuchar,
        elegirVoz = viewModel::elegirVoz,
        acciones = AccionesBarra(
            escribir = viewModel::escribir,
            enviar = { viewModel.enviar() },
            adjuntar = { elegirArchivos.launch(TIPOS_ADJUNTO) },
            nuevaConversacion = viewModel::nuevaConversacion,
            elegirModelo = viewModel::elegirModelo,
            dictar = {
                val concedido = contexto.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                if (concedido) viewModel.dictar() else pedirMicrofono.launch(Manifest.permission.RECORD_AUDIO)
            },
            terminarDictado = viewModel::terminarDictado,
            descartarDictado = viewModel::descartarDictado,
            callar = viewModel::callar,
        ),
    )
}

/**
 * Coach IA de nutrición, como en la web: el chat ocupa el alto que queda y la barra de abajo sube con el teclado.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoachPantalla(
    estado: CoachEstado,
    voz: EstadoVoz,
    relleno: PaddingValues,
    enviar: (String) -> Unit,
    quitar: (Int) -> Unit,
    escuchar: (String, Int) -> Unit,
    elegirVoz: (String) -> Unit,
    acciones: AccionesBarra,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(Colores.Fondo)
            .padding(relleno)
            .consumeWindowInsets(relleno)
            .imePadding()
            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 16.dp),
    ) {
        Column {
            Text("NUTRICIÓN", color = Colores.Primario, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, letterSpacing = 1.4.sp)
            TituloMarca("Coach IA", modifier = Modifier.padding(top = 4.dp))
            // Con el teclado abierto se esconde para dejarle espacio al chat
            if (!WindowInsets.isImeVisible) {
                Text(
                    "Escríbele o háblale y muéstrale fotos de tu comida: te responde según tu objetivo y tus cuidados de salud.",
                    color = Colores.TextoSecundario,
                    fontFamily = Figtree,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Colores.Superficie, RoundedCornerShape(Medidas.RadioLg))
                .border(BorderStroke(1.dp, Colores.BordeSuave), RoundedCornerShape(Medidas.RadioLg))
                .padding(16.dp),
        ) {
            // Las sugerencias van dentro de la lista: así el chat usa todo el alto
            Mensajes(estado, voz, escuchar, enviar, Modifier.weight(1f))
            estado.error?.let { Alerta(texto = it) }
            if (estado.pendientes.isNotEmpty()) Pendientes(estado.pendientes.map { it.nombre }, quitar)
            BarraEntrada(estado = estado, hablando = voz.leyendo != null, acciones = acciones)
            Pie(voz, elegirVoz)
        }
    }
}

@Composable
private fun Mensajes(
    estado: CoachEstado,
    voz: EstadoVoz,
    escuchar: (String, Int) -> Unit,
    enviar: (String) -> Unit,
    modifier: Modifier,
) {
    val lista = rememberLazyListState()
    // Siempre a la vista lo último: su mensaje, el coach pensando o la respuesta
    LaunchedEffect(estado.mensajes.size, estado.pensando) {
        lista.animateScrollToItem(estado.mensajes.size + if (estado.pensando) 1 else 0)
    }
    LazyColumn(
        state = lista,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        item(key = "saludo") {
            Burbuja(
                delSocio = false,
                iniciales = estado.iniciales,
                accion = botonEscuchar(voz, CLAVE_SALUDO) { escuchar(estado.saludo, CLAVE_SALUDO) },
            ) { TextoCoach(estado.saludo) }
        }
        itemsIndexed(estado.mensajes) { indice, mensaje ->
            if (mensaje.delSocio) {
                Burbuja(delSocio = true, iniciales = estado.iniciales) { ContenidoSocio(mensaje) }
            } else {
                Burbuja(
                    delSocio = false,
                    iniciales = estado.iniciales,
                    accion = botonEscuchar(voz, indice) { escuchar(mensaje.texto, indice) },
                ) { TextoCoach(mensaje.texto) }
            }
        }
        if (estado.pensando) {
            item(key = "pensando") {
                Burbuja(delSocio = false, iniciales = estado.iniciales) {
                    Box(modifier = Modifier.padding(vertical = 6.dp)) { Puntos() }
                }
            }
        }
        if (estado.mensajes.isEmpty() && !estado.pensando) {
            item(key = "sugerencias") { Sugerencias(alElegir = enviar) }
        }
    }
}

/** El botón para escuchar un mensaje, solo si el celular tiene voz en español. */
private fun botonEscuchar(voz: EstadoVoz, clave: Int, alTocar: () -> Unit): (@Composable () -> Unit)? {
    if (!voz.disponible) return null
    return { BotonEscuchar(sonando = voz.leyendo == clave, onClick = alTocar) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Sugerencias(alElegir: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SUGERENCIAS.forEach { sugerencia ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .clip(CircleShape)
                    .background(Colores.PrimarioSuave)
                    .border(BorderStroke(1.dp, Colores.PrimarioBorde), CircleShape)
                    .clickable(role = Role.Button) { alElegir(sugerencia) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(sugerencia, color = Colores.TextoFuerte, fontFamily = Figtree, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
        }
    }
}

/** Los archivos por enviar, cada uno con su botón para quitarlo. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Pendientes(nombres: List<String>, quitar: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        nombres.forEachIndexed { indice, nombre ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .background(Colores.PrimarioSuave, CircleShape)
                    .border(BorderStroke(1.dp, Colores.PrimarioBorde), CircleShape)
                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            ) {
                Icon(painterResource(R.drawable.ic_documento), contentDescription = null, tint = Colores.TextoFuerte, modifier = Modifier.size(14.dp))
                Text(
                    nombre,
                    color = Colores.TextoFuerte,
                    fontFamily = Figtree,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 180.dp),
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClickLabel = "Quitar $nombre") { quitar(indice) },
                ) {
                    Icon(painterResource(R.drawable.ic_cerrar), contentDescription = "Quitar $nombre", tint = Colores.TextoSuave, modifier = Modifier.size(12.dp))
                }
            }
        }
    }
}

/** El aviso de que orienta y, si el celular tiene varias, la voz del coach. */
@Composable
private fun Pie(voz: EstadoVoz, elegirVoz: (String) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.weight(1f),
        ) {
            Icon(painterResource(R.drawable.ic_info), contentDescription = null, tint = Colores.TextoTenue, modifier = Modifier.size(14.dp))
            Text(
                "Orienta, no reemplaza a tu médico ni a tu nutricionista.",
                color = Colores.TextoTenue,
                fontFamily = Figtree,
                fontSize = 11.sp,
                lineHeight = 14.sp,
            )
        }
        if (voz.opciones.size > 1) SelectorVoz(voz, elegirVoz)
    }
}

@Composable
private fun SelectorVoz(voz: EstadoVoz, elegirVoz: (String) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    val actual = voz.opciones.firstOrNull { it.nombre == voz.elegida } ?: voz.opciones.first()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(painterResource(R.drawable.ic_altavoz), contentDescription = null, tint = Colores.TextoSuave, modifier = Modifier.size(14.dp))
        Box {
            // En la barra solo "Voz 1"; el detalle (el país) va en la lista
            Text(
                actual.etiqueta.substringBefore(" · "),
                color = Colores.TextoSuave,
                fontFamily = Figtree,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .widthIn(max = 190.dp)
                    .clip(RoundedCornerShape(Medidas.RadioSm))
                    .background(Colores.Fondo)
                    .border(BorderStroke(1.dp, if (abierto) Colores.Primario else Colores.BordeSuave), RoundedCornerShape(Medidas.RadioSm))
                    .clickable(role = Role.DropdownList, onClickLabel = "Voz del coach") { abierto = true }
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
            DropdownMenu(
                expanded = abierto,
                onDismissRequest = { abierto = false },
                containerColor = Colores.SuperficieElevada,
                border = BorderStroke(1.dp, Colores.BordeSuave),
                shape = RoundedCornerShape(Medidas.RadioMd),
            ) {
                voz.opciones.forEach { opcion ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                opcion.etiqueta,
                                color = if (opcion.nombre == actual.nombre) Colores.Primario else Colores.TextoFuerte,
                                fontFamily = Figtree,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                            )
                        },
                        onClick = {
                            abierto = false
                            elegirVoz(opcion.nombre)
                        },
                    )
                }
            }
        }
    }
}
