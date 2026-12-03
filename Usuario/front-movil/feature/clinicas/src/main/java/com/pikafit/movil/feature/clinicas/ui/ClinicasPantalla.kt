package com.pikafit.movil.feature.clinicas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pikafit.movil.core.ui.componentes.Boton
import com.pikafit.movil.core.ui.componentes.VarianteBoton
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Titulos
import com.pikafit.movil.feature.clinicas.presentacion.ClinicasEstado
import com.pikafit.movil.feature.clinicas.presentacion.ClinicasViewModel

@Composable
fun ClinicasRuta(factory: ViewModelProvider.Factory, relleno: PaddingValues) {
    val viewModel: ClinicasViewModel = viewModel(factory = factory)
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    ClinicasPantalla(estado = estado, relleno = relleno, onCerrarSesion = viewModel::cerrarSesion)
}

/** Inicio del socio: el saludo y cerrar sesión. */
@Composable
fun ClinicasPantalla(estado: ClinicasEstado, relleno: PaddingValues, onCerrarSesion: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        modifier = Modifier.fillMaxSize().background(Colores.Fondo).padding(relleno).padding(24.dp),
    ) {
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = Colores.TextoFuerte)) { append("¡Hola, ") }
                withStyle(SpanStyle(color = Colores.Primario)) { append(estado.nombres.ifBlank { "socio" }) }
                withStyle(SpanStyle(color = Colores.TextoFuerte)) { append("!") }
            },
            style = Titulos.Grande,
        )
        Text(
            text = "Tu chequeo general empieza en una clínica afiliada.",
            color = Colores.TextoSuave,
            fontFamily = Figtree,
            fontSize = 15.sp,
        )
        Boton(
            texto = if (estado.cerrando) "Cerrando…" else "Cerrar sesión",
            onClick = onCerrarSesion,
            variante = VarianteBoton.Secundario,
            cargando = estado.cerrando,
            modifier = Modifier.widthIn(min = 220.dp),
        )
    }
}
