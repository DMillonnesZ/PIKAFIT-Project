package com.pikafit.movil.feature.rutina.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pikafit.movil.core.dominio.modelo.EjercicioRutina
import com.pikafit.movil.core.dominio.modelo.RutinaDetalle
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.componentes.Alerta
import com.pikafit.movil.core.ui.tema.BarlowCondensed
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Medidas
import com.pikafit.movil.feature.rutina.presentacion.DetalleRutinaViewModel
import com.pikafit.movil.feature.rutina.presentacion.DetalleRutinaViewModelFactory
import com.pikafit.movil.feature.rutina.ui.componentes.DatosRutina
import com.pikafit.movil.feature.rutina.ui.componentes.Inicial
import com.pikafit.movil.feature.rutina.ui.componentes.MedioRutina

/**
 * Una rutina del gimnasio con sus ejercicios, como en la web: sube desde abajo sobre un velo oscuro y se cierra con la
 * X, deslizándola hacia abajo, con "atrás" o tocando fuera.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalleRutinaHoja(codigo: String, onCerrar: () -> Unit) {
    val viewModel = hiltViewModel<DetalleRutinaViewModel, DetalleRutinaViewModelFactory>(key = codigo) { it.crear(codigo) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = Medidas.RadioLg, topEnd = Medidas.RadioLg),
        containerColor = Colores.Superficie,
        scrimColor = Colores.VeloAviso,
        dragHandle = null,
        tonalElevation = 0.dp,
    ) {
        Box(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                val rutina = estado.rutina
                when {
                    estado.error != null -> Alerta(texto = estado.error.orEmpty(), modifier = Modifier.padding(20.dp).padding(top = 40.dp))
                    rutina == null -> Text(
                        "Cargando la rutina…",
                        color = Colores.TextoSuave,
                        fontFamily = Figtree,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
                    )
                    else -> Contenido(rutina)
                }
            }
            Cerrar(onCerrar, Modifier.align(Alignment.TopEnd).padding(12.dp))
        }
    }
}

@Composable
private fun Contenido(rutina: RutinaDetalle) {
    MedioRutina(
        medio = rutina.portada,
        descripcion = null,
        reproducir = true,
        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
    ) { Inicial(rutina.nombre, 64) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                rutina.nombre.uppercase(),
                color = Colores.TextoFuerte,
                fontFamily = BarlowCondensed,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Black,
                fontSize = 28.sp,
                lineHeight = 31.sp,
            )
            DatosRutina(rutina.objetivoTexto, rutina.nivelTexto, rutina.duracionMinutos, rutina.ejercicios.size)
            rutina.descripcion?.let { Text(it, color = Colores.TextoSecundario, fontFamily = Figtree, fontSize = 14.sp) }
        }
        if (rutina.recomendada) Recomendada(rutina.motivo)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rutina.ejercicios.forEachIndexed { indice, ejercicio -> Ejercicio(indice + 1, ejercicio) }
        }
    }
}

/** Lo que dijo la IA de ella. */
@Composable
private fun Recomendada(motivo: String?) {
    val forma = RoundedCornerShape(Medidas.RadioMd)
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(Colores.PrimarioSuave, forma)
            .border(BorderStroke(1.dp, Colores.PrimarioBorde), forma)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = Colores.Primario, modifier = Modifier.padding(top = 2.dp).size(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Recomendada para ti", color = Colores.TextoFuerte, fontFamily = Figtree, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            motivo?.let { Text(it, color = Colores.Texto, fontFamily = Figtree, fontSize = 14.sp) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Ejercicio(numero: Int, ejercicio: EjercicioRutina) {
    val forma = RoundedCornerShape(Medidas.RadioMd)
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(Colores.SuperficieElevada, forma)
            .border(BorderStroke(1.dp, Colores.BordeSuave), forma)
            .padding(8.dp),
    ) {
        MedioRutina(
            medio = ejercicio.medio,
            descripcion = ejercicio.nombre,
            reproducir = true,
            modifier = Modifier.size(width = 96.dp, height = 72.dp).clip(RoundedCornerShape(Medidas.RadioSm)),
        ) {
            Icon(painterResource(R.drawable.ic_pesa), contentDescription = null, tint = Colores.Primario, modifier = Modifier.size(26.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = Colores.Primario)) { append("$numero. ") }
                    append(ejercicio.nombre)
                },
                color = Colores.TextoFuerte,
                fontFamily = Figtree,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
            )
            ejercicio.maquina?.let { Text(it, color = Colores.TextoSuave, fontFamily = Figtree, fontSize = 12.sp) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "${ejercicio.series} × ${ejercicio.repeticiones}",
                    color = Colores.Primario,
                    fontFamily = Figtree,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                )
                Text("Descanso ${ejercicio.descansoSegundos} s", color = Colores.TextoTenue, fontFamily = Figtree, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun Cerrar(onCerrar: () -> Unit, modifier: Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(Colores.VeloInsignia, CircleShape)
            .border(BorderStroke(1.dp, Colores.Borde), CircleShape)
            .clickable(role = Role.Button, onClickLabel = "Cerrar", onClick = onCerrar),
    ) {
        Icon(painterResource(R.drawable.ic_cerrar), contentDescription = "Cerrar", tint = Colores.TextoFuerte, modifier = Modifier.size(18.dp))
    }
}
