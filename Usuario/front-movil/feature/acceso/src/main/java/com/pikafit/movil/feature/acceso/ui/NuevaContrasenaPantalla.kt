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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pikafit.movil.core.ui.componentes.Alerta
import com.pikafit.movil.core.ui.componentes.Boton
import com.pikafit.movil.core.ui.componentes.CampoContrasena
import com.pikafit.movil.core.ui.componentes.Casilla
import com.pikafit.movil.core.ui.componentes.sacudir
import com.pikafit.movil.feature.acceso.presentacion.contrasena.NuevaContrasenaEstado
import com.pikafit.movil.feature.acceso.presentacion.contrasena.NuevaContrasenaEvento
import com.pikafit.movil.feature.acceso.presentacion.contrasena.NuevaContrasenaViewModel
import com.pikafit.movil.feature.acceso.ui.componentes.EnlaceVolver
import com.pikafit.movil.feature.acceso.ui.componentes.EscenaAcceso
import com.pikafit.movil.feature.acceso.ui.componentes.TituloAcceso
import com.pikafit.movil.feature.acceso.ui.componentes.descripcion

@Composable
fun NuevaContrasenaRuta(
    factory: ViewModelProvider.Factory,
    onActualizada: () -> Unit,
    onVencida: () -> Unit,
    onVolver: () -> Unit,
) {
    val viewModel: NuevaContrasenaViewModel = viewModel(factory = factory)
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                NuevaContrasenaEvento.Actualizada -> onActualizada()
                NuevaContrasenaEvento.Vencida -> onVencida()
            }
        }
    }
    NuevaContrasenaPantalla(
        estado = estado,
        onNueva = viewModel::cambiarNueva,
        onConfirmacion = viewModel::cambiarConfirmacion,
        onTerminos = viewModel::cambiarTerminos,
        onGuardar = viewModel::guardar,
        onVolver = onVolver,
    )
}

/** Último paso: la nueva contraseña (recuperación) o la primera, con los términos (activación). */
@Composable
fun NuevaContrasenaPantalla(
    estado: NuevaContrasenaEstado,
    onNueva: (String) -> Unit,
    onConfirmacion: (String) -> Unit,
    onTerminos: (Boolean) -> Unit,
    onGuardar: () -> Unit,
    onVolver: () -> Unit,
) {
    EscenaAcceso {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().sacudir(estado.sacudir),
        ) {
            TituloAcceso(
                texto = if (estado.activacion) "Crea tu" else "Ingresa tu nueva",
                resaltado = "contraseña",
                descripcion = descripcion(
                    if (estado.activacion) {
                        "Es la contraseña con la que entrarás a tu espacio en PikaFit. Elige una segura y no la compartas."
                    } else {
                        "Elige una contraseña segura. Al guardarla se cerrarán las sesiones abiertas en otros dispositivos."
                    },
                ),
            )
            estado.alerta?.let { Alerta(texto = it) }
            CampoContrasena(
                etiqueta = "Nueva contraseña",
                pista = "Mínimo 8 caracteres, no solo números",
                valor = estado.nueva,
                onCambiar = onNueva,
                error = estado.errorNueva,
                accionTeclado = ImeAction.Next,
            )
            CampoContrasena(
                etiqueta = "Confirmar contraseña",
                pista = "Vuelve a escribir la contraseña",
                valor = estado.confirmacion,
                onCambiar = onConfirmacion,
                error = estado.errorConfirmacion,
                onAccion = onGuardar,
            )
            if (estado.activacion) {
                Casilla(
                    marcada = estado.aceptaTerminos,
                    onCambiar = onTerminos,
                    texto = "Acepto los términos y condiciones y autorizo el uso de mis datos de salud para mi " +
                        "atención en las clínicas afiliadas.",
                    error = estado.errorTerminos,
                )
            }
            Boton(
                texto = when {
                    estado.cargando && estado.activacion -> "Activando…"
                    estado.cargando -> "Guardando…"
                    estado.activacion -> "Activar y entrar"
                    else -> "Actualizar contraseña"
                },
                onClick = onGuardar,
                cargando = estado.cargando,
            )
            EnlaceVolver(onClick = onVolver)
        }
    }
}
