package com.pikafit.movil.feature.acceso.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.componentes.Alerta
import com.pikafit.movil.core.ui.componentes.Boton
import com.pikafit.movil.core.ui.componentes.CampoTexto
import com.pikafit.movil.core.ui.componentes.CasillasCodigo
import com.pikafit.movil.core.ui.componentes.VarianteBoton
import com.pikafit.movil.core.ui.componentes.sacudir
import com.pikafit.movil.feature.acceso.presentacion.activar.ActivarCuentaEstado
import com.pikafit.movil.feature.acceso.presentacion.activar.ActivarCuentaEvento
import com.pikafit.movil.feature.acceso.presentacion.activar.ActivarCuentaViewModel
import com.pikafit.movil.feature.acceso.ui.componentes.AyudaAcceso
import com.pikafit.movil.feature.acceso.ui.componentes.EnlaceVolver
import com.pikafit.movil.feature.acceso.ui.componentes.EscenaAcceso
import com.pikafit.movil.feature.acceso.ui.componentes.TituloAcceso
import com.pikafit.movil.feature.acceso.ui.componentes.descripcion

@Composable
fun ActivarCuentaRuta(
    factory: ViewModelProvider.Factory,
    onVerificado: (correo: String, autorizacion: String) -> Unit,
    onVolver: () -> Unit,
) {
    val viewModel: ActivarCuentaViewModel = viewModel(factory = factory)
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is ActivarCuentaEvento.Verificado -> onVerificado(evento.correo, evento.autorizacion)
            }
        }
    }
    ActivarCuentaPantalla(estado, viewModel::cambiarCorreo, viewModel::cambiarCodigo, viewModel::verificar, onVolver)
}

/** Activación, paso 1: el correo y el código del correo de bienvenida. Luego crea su contraseña. */
@Composable
fun ActivarCuentaPantalla(
    estado: ActivarCuentaEstado,
    onCorreo: (String) -> Unit,
    onCodigo: (String) -> Unit,
    onVerificar: () -> Unit,
    onVolver: () -> Unit,
) {
    EscenaAcceso {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().sacudir(estado.sacudir),
        ) {
            TituloAcceso(
                texto = "Activa tu",
                resaltado = "cuenta",
                descripcion = descripcion(
                    "Ingresa tu correo y el código de 6 dígitos que te enviamos cuando te inscribiste en el " +
                        "gimnasio. Luego crearás tu contraseña.",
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
            )
            CasillasCodigo(
                valor = estado.codigo,
                onCambiar = onCodigo,
                error = estado.errorCodigo,
                habilitado = !estado.cargando,
                onCompleto = onVerificar,
            )
            Boton(texto = if (estado.cargando) "Verificando…" else "Verificar código", onClick = onVerificar, cargando = estado.cargando)
            AyudaAcceso(
                texto = "¿No te llegó o ya venció? Revisa tu carpeta de spam o pide un código nuevo en la recepción de " +
                    "tu sede. Si ya activaste tu cuenta, inicia sesión.",
            ) {
                Boton("Iniciar sesión", onVolver, variante = VarianteBoton.Enlace)
            }
            EnlaceVolver(onClick = onVolver)
        }
    }
}
