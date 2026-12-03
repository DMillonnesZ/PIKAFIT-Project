package com.pikafit.movil.feature.acceso.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pikafit.movil.core.ui.componentes.Alerta
import com.pikafit.movil.core.ui.componentes.Boton
import com.pikafit.movil.core.ui.componentes.CasillasCodigo
import com.pikafit.movil.core.ui.componentes.TipoAlerta
import com.pikafit.movil.core.ui.componentes.VarianteBoton
import com.pikafit.movil.core.ui.componentes.sacudir
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.feature.acceso.presentacion.codigo.VerificarCodigoEstado
import com.pikafit.movil.feature.acceso.presentacion.codigo.VerificarCodigoEvento
import com.pikafit.movil.feature.acceso.presentacion.codigo.VerificarCodigoViewModel
import com.pikafit.movil.feature.acceso.ui.componentes.AyudaAcceso
import com.pikafit.movil.feature.acceso.ui.componentes.EnlaceVolver
import com.pikafit.movil.feature.acceso.ui.componentes.EscenaAcceso
import com.pikafit.movil.feature.acceso.ui.componentes.TituloAcceso

@Composable
fun VerificarCodigoRuta(
    factory: ViewModelProvider.Factory,
    onVerificado: (correo: String, autorizacion: String) -> Unit,
    onReenviado: (correo: String) -> Unit,
    onOtroCorreo: () -> Unit,
    onVolver: () -> Unit,
) {
    val viewModel: VerificarCodigoViewModel = viewModel(factory = factory)
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is VerificarCodigoEvento.Verificado -> onVerificado(evento.correo, evento.autorizacion)
                is VerificarCodigoEvento.Reenviado -> onReenviado(evento.correo)
            }
        }
    }
    VerificarCodigoPantalla(estado, viewModel::cambiarCodigo, viewModel::verificar, viewModel::reenviar, onOtroCorreo, onVolver)
}

/** Recuperación, paso 2: el código de 6 dígitos que llegó al correo. */
@Composable
fun VerificarCodigoPantalla(
    estado: VerificarCodigoEstado,
    onCodigo: (String) -> Unit,
    onVerificar: () -> Unit,
    onReenviar: () -> Unit,
    onOtroCorreo: () -> Unit,
    onVolver: () -> Unit,
) {
    EscenaAcceso {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().sacudir(estado.sacudir),
        ) {
            TituloAcceso(
                texto = "Ingresa el",
                resaltado = "código",
                descripcion = buildAnnotatedString {
                    append("Si ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Colores.TextoFuerte)) { append(estado.correo) }
                    append(" pertenece a una cuenta activa, te enviamos un código de 6 dígitos. Vence en unos minutos.")
                },
            )
            if (estado.reenviado) {
                Alerta(
                    texto = "Si pasó al menos un minuto, te enviamos un código nuevo y el anterior ya no sirve.",
                    tipo = TipoAlerta.Exito,
                )
            }
            estado.alerta?.let { Alerta(texto = it) }
            CasillasCodigo(
                valor = estado.codigo,
                onCambiar = onCodigo,
                error = estado.errorCodigo,
                habilitado = !estado.cargando,
                onCompleto = onVerificar,
            )
            Boton(texto = if (estado.cargando) "Verificando…" else "Verificar código", onClick = onVerificar, cargando = estado.cargando)
            AyudaAcceso(texto = "¿No te llegó? Revisa tu carpeta de spam.") {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Boton("Reenviar código", onReenviar, variante = VarianteBoton.Enlace, cargando = estado.reenviando)
                    Boton("Usar otro correo", onOtroCorreo, variante = VarianteBoton.Discreto)
                }
            }
            EnlaceVolver(onClick = onVolver)
        }
    }
}
