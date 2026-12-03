package com.pikafit.movil.feature.acceso.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.componentes.Alerta
import com.pikafit.movil.core.ui.componentes.Boton
import com.pikafit.movil.core.ui.componentes.CampoContrasena
import com.pikafit.movil.core.ui.componentes.CampoTexto
import com.pikafit.movil.core.ui.componentes.TipoAlerta
import com.pikafit.movil.core.ui.componentes.VarianteBoton
import com.pikafit.movil.core.ui.componentes.sacudir
import com.pikafit.movil.core.ui.plataforma.LocalSelectorCuentaGoogle
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.feature.acceso.presentacion.iniciarsesion.IniciarSesionEstado
import com.pikafit.movil.feature.acceso.presentacion.iniciarsesion.IniciarSesionViewModel
import com.pikafit.movil.feature.acceso.ui.componentes.AvisoRayo
import com.pikafit.movil.feature.acceso.ui.componentes.BotonGoogle
import com.pikafit.movil.feature.acceso.ui.componentes.EscenaAcceso
import com.pikafit.movil.feature.acceso.ui.componentes.TituloAcceso
import com.pikafit.movil.feature.acceso.ui.componentes.descripcion
import kotlinx.coroutines.launch

/** Une el ViewModel con la pantalla. El selector de Google lo muestra la pantalla y el ViewModel recibe el token. */
@Composable
fun IniciarSesionRuta(
    factory: ViewModelProvider.Factory,
    onRecuperar: () -> Unit,
    onActivar: (correo: String) -> Unit,
) {
    val viewModel: IniciarSesionViewModel = viewModel(factory = factory)
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val google = LocalSelectorCuentaGoogle.current
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()

    IniciarSesionPantalla(
        estado = estado,
        googleDisponible = google.disponible,
        onCorreo = viewModel::cambiarCorreo,
        onContrasena = viewModel::cambiarContrasena,
        onEnviar = viewModel::enviar,
        onGoogle = {
            viewModel.empezarConGoogle()
            alcance.launch { viewModel.entrarConGoogle(google.elegir(contexto)) }
        },
        onRecuperar = onRecuperar,
        onActivar = { correo ->
            viewModel.cerrarAviso()
            onActivar(correo)
        },
        onCerrarAviso = viewModel::cerrarAviso,
    )
}

@Composable
fun IniciarSesionPantalla(
    estado: IniciarSesionEstado,
    googleDisponible: Boolean,
    onCorreo: (String) -> Unit,
    onContrasena: (String) -> Unit,
    onEnviar: () -> Unit,
    onGoogle: () -> Unit,
    onRecuperar: () -> Unit,
    onActivar: (String) -> Unit,
    onCerrarAviso: () -> Unit,
) {
    EscenaAcceso {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth().sacudir(estado.sacudir),
        ) {
            TituloAcceso(
                texto = "Acceso para",
                resaltado = "socios",
                descripcion = descripcion("Ingresa a tu espacio personalizado y lleva tu entrenamiento al siguiente nivel."),
            )

            if (estado.sesionVencida && estado.error == null) {
                Alerta(texto = "Tu sesión venció. Inicia sesión de nuevo.", tipo = TipoAlerta.Aviso)
            }
            estado.alerta?.let { alerta ->
                Alerta(texto = alerta) {
                    if (estado.sugerirRestablecer) {
                        Boton("¿Varios intentos? Restablece tu contraseña", onRecuperar, variante = VarianteBoton.Enlace)
                    }
                }
            }

            CampoTexto(
                etiqueta = "Correo electrónico",
                valor = estado.correo,
                onCambiar = onCorreo,
                icono = R.drawable.ic_correo,
                error = estado.errorCorreo,
                tipoTeclado = KeyboardType.Email,
            )
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.fillMaxWidth()) {
                CampoContrasena(
                    etiqueta = "Contraseña",
                    valor = estado.contrasena,
                    onCambiar = onContrasena,
                    error = estado.errorContrasena,
                    accionTeclado = ImeAction.Done,
                    onAccion = onEnviar,
                )
                Boton("¿Olvidaste tu contraseña?", onRecuperar, variante = VarianteBoton.Enlace)
            }

            Boton(
                texto = if (estado.cargando) "Verificando…" else "Iniciar sesión",
                onClick = onEnviar,
                cargando = estado.cargando,
                habilitado = !estado.conGoogle,
            )

            if (googleDisponible) BotonGoogle(onClick = onGoogle, habilitado = !estado.ocupado)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = "¿Primera vez?", color = Colores.TextoSuave, fontFamily = Figtree, fontSize = 14.sp)
                Boton("Activa tu cuenta", { onActivar(estado.correo.trim()) }, variante = VarianteBoton.Enlace)
            }
        }
    }

    estado.aviso?.let { aviso -> AvisoRayo(aviso = aviso, onActivar = onActivar, onCerrar = onCerrarAviso) }
}
