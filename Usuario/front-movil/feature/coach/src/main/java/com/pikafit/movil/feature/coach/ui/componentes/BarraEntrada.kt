package com.pikafit.movil.feature.coach.ui.componentes

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.dominio.modelo.ModeloCoach
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Medidas
import com.pikafit.movil.feature.coach.presentacion.CoachEstado
import com.pikafit.movil.feature.coach.presentacion.CoachEstado.Companion.MAXIMO_ADJUNTOS
import com.pikafit.movil.feature.coach.presentacion.CoachEstado.Companion.MAXIMO_MB

/** Lo que hace la barra de abajo del chat. */
class AccionesBarra(
    val escribir: (String) -> Unit,
    val enviar: () -> Unit,
    val adjuntar: () -> Unit,
    val nuevaConversacion: () -> Unit,
    val elegirModelo: (ModeloCoach) -> Unit,
    val dictar: () -> Unit,
    val terminarDictado: () -> Unit,
    val descartarDictado: () -> Unit,
    val callar: () -> Unit,
)

/** Una sola barra: +, el texto (o la voz mientras dicta), el micrófono, el modelo y enviar. */
@Composable
fun BarraEntrada(estado: CoachEstado, hablando: Boolean, acciones: AccionesBarra) {
    var enfocada by remember { mutableStateOf(false) }
    Row(
        verticalAlignment = if (estado.grabando) Alignment.CenterVertically else Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(Colores.SuperficieElevada, RoundedCornerShape(28.dp))
            .border(BorderStroke(1.dp, if (enfocada) Colores.Borde else Colores.BordeSuave), RoundedCornerShape(28.dp))
            .padding(6.dp),
    ) {
        MenuMas(estado, acciones)
        if (estado.grabando) {
            LineaVoz(estado.niveles)
            Text(
                minutos(estado.segundos),
                color = Colores.TextoSuave,
                fontFamily = Figtree,
                fontSize = 14.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
            BotonCircular(descripcion = "Descartar el audio", fondo = Colores.NeutroSuave, onClick = acciones.descartarDictado) {
                Box(Modifier.size(10.dp).background(Colores.TextoFuerte, RoundedCornerShape(2.dp)))
            }
        } else {
            BasicTextField(
                value = estado.texto,
                onValueChange = acciones.escribir,
                enabled = !estado.ocupado,
                textStyle = TextStyle(color = Colores.TextoFuerte, fontFamily = Figtree, fontSize = 14.sp, lineHeight = 20.sp),
                cursorBrush = SolidColor(Colores.Primario),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp, max = 120.dp)
                    .onFocusChanged { enfocada = it.isFocused },
                decorationBox = { campo ->
                    Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
                        if (estado.texto.isEmpty()) {
                            Text(
                                if (estado.transcribiendo) "Escribiendo lo que dijiste…" else "Pregúntale al coach…",
                                color = Colores.TextoPlaceholder,
                                fontFamily = Figtree,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        campo()
                    }
                },
            )
            // Micrófono: dictar. Mientras el coach habla muestra tres puntos y al tocarlo se calla
            if (hablando) {
                BotonCircular(descripcion = "Callar al coach", onClick = acciones.callar) { Puntos(tamano = 5, separacion = 3) }
            } else {
                BotonCircular(descripcion = "Dictar por voz", habilitado = !estado.ocupado, onClick = acciones.dictar) {
                    Icon(painterResource(R.drawable.ic_microfono), contentDescription = null, tint = Colores.TextoSuave, modifier = Modifier.size(19.dp))
                }
            }
            MenuModelo(estado.modelo, acciones.elegirModelo)
        }
        BotonEnviar(estado, acciones)
    }
}

/** +: adjuntar o empezar una conversación nueva. */
@Composable
private fun MenuMas(estado: CoachEstado, acciones: AccionesBarra) {
    var abierto by remember { mutableStateOf(false) }
    val giro by animateFloatAsState(if (abierto) 45f else 0f, label = "mas")
    Box {
        BotonCircular(
            descripcion = "Más opciones",
            habilitado = !estado.grabando,
            fondo = if (abierto) Colores.NeutroSuave else null,
            onClick = { abierto = !abierto },
        ) {
            Icon(
                painterResource(R.drawable.ic_mas),
                contentDescription = null,
                tint = if (abierto) Colores.TextoFuerte else Colores.TextoSuave,
                modifier = Modifier.size(20.dp).rotate(giro),
            )
        }
        Menu(abierto = abierto, cerrar = { abierto = false }) {
            OpcionMenu(
                icono = { Icon(painterResource(R.drawable.ic_clip), contentDescription = null, tint = Colores.TextoSuave, modifier = Modifier.size(18.dp)) },
                titulo = "Subir foto o PDF",
                detalle = "Hasta $MAXIMO_ADJUNTOS de $MAXIMO_MB MB",
                habilitada = !estado.ocupado && estado.pendientes.size < MAXIMO_ADJUNTOS,
                onClick = {
                    abierto = false
                    acciones.adjuntar()
                },
            )
            OpcionMenu(
                icono = { Icon(painterResource(R.drawable.ic_coach), contentDescription = null, tint = Colores.TextoSuave, modifier = Modifier.size(18.dp)) },
                titulo = "Nueva conversación",
                habilitada = !estado.pensando && estado.mensajes.isNotEmpty(),
                onClick = {
                    abierto = false
                    acciones.nuevaConversacion()
                },
            )
        }
    }
}

/** Modelo de la IA: tres gratuitos. */
@Composable
private fun MenuModelo(modelo: ModeloCoach, elegir: (ModeloCoach) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    val giro by animateFloatAsState(if (abierto) 90f else -90f, label = "chevron")
    Box {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .height(40.dp)
                .clip(CircleShape)
                .then(if (abierto) Modifier.background(Colores.NeutroSuave) else Modifier)
                .clickable(role = Role.Button, onClickLabel = "Modelo: ${modelo.nombre}") { abierto = !abierto }
                .padding(start = 8.dp, end = 4.dp),
        ) {
            Text(modelo.nombre, color = if (abierto) Colores.TextoFuerte else Colores.TextoSuave, fontFamily = Figtree, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1)
            Icon(painterResource(R.drawable.ic_chevron), contentDescription = null, tint = Colores.TextoSuave, modifier = Modifier.size(14.dp).rotate(giro))
        }
        Menu(abierto = abierto, cerrar = { abierto = false }) {
            ModeloCoach.entries.forEach { opcion ->
                OpcionMenu(
                    icono = {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.width(18.dp)) {
                            if (opcion == modelo) {
                                Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = Colores.Primario, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    titulo = opcion.nombre,
                    detalle = opcion.descripcion,
                    onClick = {
                        abierto = false
                        elegir(opcion)
                    },
                )
            }
        }
    }
}

/** Enviar: mientras espera la respuesta (o el texto de lo dictado) la flecha es un círculo que gira. */
@Composable
private fun BotonEnviar(estado: CoachEstado, acciones: AccionesBarra) {
    val habilitado = estado.grabando || estado.puedeEnviar
    val (fondo, color) = when {
        estado.ocupado -> Colores.NeutroSuave to Colores.Primario
        habilitado -> Colores.Primario to Colores.TextoSobrePrimario
        else -> Colores.NeutroSuave to Colores.TextoTenue
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(fondo)
            .clickable(
                enabled = habilitado,
                role = Role.Button,
                onClickLabel = if (estado.grabando) "Terminar de dictar" else "Enviar",
            ) { if (estado.grabando) acciones.terminarDictado() else acciones.enviar() },
    ) {
        if (estado.ocupado) {
            CircularProgressIndicator(color = color, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
        } else {
            Icon(painterResource(R.drawable.ic_enviar), contentDescription = if (estado.grabando) "Terminar de dictar" else "Enviar", tint = color, modifier = Modifier.size(18.dp))
        }
    }
}

/** Línea de puntos que se levanta con la voz. */
@Composable
private fun RowScope.LineaVoz(niveles: List<Float>) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f).height(24.dp).padding(horizontal = 8.dp),
    ) {
        niveles.forEach { nivel ->
            Box(
                modifier = Modifier
                    .graphicsLayer { scaleY = 1f + nivel * 6f }
                    .size(width = 2.dp, height = 3.dp)
                    .background(if (nivel > 0.15f) Colores.TextoFuerte else Colores.TextoTenue, RoundedCornerShape(2.dp)),
            )
        }
    }
}

@Composable
private fun BotonCircular(
    descripcion: String,
    habilitado: Boolean = true,
    fondo: Color? = null,
    onClick: () -> Unit,
    contenido: @Composable () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp)
            .alpha(if (habilitado) 1f else 0.4f)
            .clip(CircleShape)
            .then(if (fondo != null) Modifier.background(fondo) else Modifier)
            .clickable(enabled = habilitado, role = Role.Button, onClickLabel = descripcion, onClick = onClick),
    ) {
        contenido()
    }
}

@Composable
private fun Menu(abierto: Boolean, cerrar: () -> Unit, contenido: @Composable () -> Unit) {
    DropdownMenu(
        expanded = abierto,
        onDismissRequest = cerrar,
        containerColor = Colores.SuperficieElevada,
        border = BorderStroke(1.dp, Colores.BordeSuave),
        shape = RoundedCornerShape(Medidas.RadioLg),
        modifier = Modifier.width(240.dp),
    ) {
        contenido()
    }
}

@Composable
private fun OpcionMenu(
    icono: @Composable () -> Unit,
    titulo: String,
    detalle: String? = null,
    habilitada: Boolean = true,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        enabled = habilitada,
        leadingIcon = icono,
        modifier = Modifier.alpha(if (habilitada) 1f else 0.45f),
        text = {
            Column {
                Text(titulo, color = Colores.TextoFuerte, fontFamily = Figtree, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                if (detalle != null) Text(detalle, color = Colores.TextoTenue, fontFamily = Figtree, fontWeight = FontWeight.Medium, fontSize = 12.sp)
            }
        },
        onClick = onClick,
    )
}

private fun minutos(segundos: Int) = "%d:%02d".format(segundos / 60, segundos % 60)
