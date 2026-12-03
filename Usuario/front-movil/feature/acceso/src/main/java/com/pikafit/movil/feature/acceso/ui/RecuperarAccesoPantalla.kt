package com.pikafit.movil.feature.acceso.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.componentes.Alerta
import com.pikafit.movil.core.ui.componentes.Boton
import com.pikafit.movil.core.ui.componentes.CampoTexto
import com.pikafit.movil.core.ui.componentes.sacudir
import com.pikafit.movil.feature.acceso.presentacion.recuperar.RecuperarAccesoEstado
import com.pikafit.movil.feature.acceso.presentacion.recuperar.RecuperarAccesoEvento
import com.pikafit.movil.feature.acceso.presentacion.recuperar.RecuperarAccesoViewModel
import com.pikafit.movil.feature.acceso.ui.componentes.EnlaceVolver
import com.pikafit.movil.feature.acceso.ui.componentes.EscenaAcceso
import com.pikafit.movil.feature.acceso.ui.componentes.TituloAcceso
import com.pikafit.movil.feature.acceso.ui.componentes.descripcion

@Composable
fun RecuperarAccesoRuta(
    factory: ViewModelProvider.Factory,
    onCodigoEnviado: (correo: String) -> Unit,
    onVolver: () -> Unit,
) {
    val viewModel: RecuperarAccesoViewModel = viewModel(factory = factory)
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is RecuperarAccesoEvento.CodigoEnviado -> onCodigoEnviado(evento.correo)
            }
        }
    }
    RecuperarAccesoPantalla(estado, viewModel::cambiarCorreo, viewModel::enviar, onVolver)
}

/** Recuperación, paso 1: el correo al que se envía el código. */
@Composable
fun RecuperarAccesoPantalla(
    estado: RecuperarAccesoEstado,
    onCorreo: (String) -> Unit,
    onEnviar: () -> Unit,
    onVolver: () -> Unit,
) {
    EscenaAcceso {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().sacudir(estado.sacudir),
        ) {
            TituloAcceso(
                texto = "Recuperar",
                resaltado = "contraseña",
                descripcion = descripcion(
                    "Ingresa tu correo electrónico y te enviaremos un código de 6 dígitos para restablecer tu contraseña.",
                ),
            )
            estado.alerta?.let { Alerta(texto = it) }
            CampoTexto(
                etiqueta = "Correo electrónico",
                valor = estado.correo,
                onCambiar = onCorreo,
                icono = R.drawable.ic_correo,
                error = estado.errorCorreo,
                tipoTeclado = KeyboardType.Email,
                accionTeclado = ImeAction.Send,
                onAccion = onEnviar,
            )
            Boton(texto = if (estado.cargando) "Enviando…" else "Enviar código", onClick = onEnviar, cargando = estado.cargando)
            EnlaceVolver(onClick = onVolver)
        }
    }
}
