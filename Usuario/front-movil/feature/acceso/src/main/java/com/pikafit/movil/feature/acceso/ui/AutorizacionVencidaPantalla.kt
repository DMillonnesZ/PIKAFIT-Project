package com.pikafit.movil.feature.acceso.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pikafit.movil.core.ui.componentes.Boton
import com.pikafit.movil.feature.acceso.presentacion.flujo.ModoFlujo
import com.pikafit.movil.feature.acceso.ui.componentes.EnlaceVolver
import com.pikafit.movil.feature.acceso.ui.componentes.EscenaAcceso
import com.pikafit.movil.feature.acceso.ui.componentes.TituloAcceso
import com.pikafit.movil.feature.acceso.ui.componentes.descripcion

/** La autorización del último paso venció o ya se usó: hay que volver a ingresar el código. */
@Composable
fun AutorizacionVencidaPantalla(modo: ModoFlujo, onReintentar: () -> Unit, onVolver: () -> Unit) {
    val recuperacion = modo == ModoFlujo.Recuperacion
    EscenaAcceso {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            TituloAcceso(
                texto = "Autorización",
                resaltado = "vencida",
                descripcion = descripcion(
                    if (recuperacion) {
                        "Pasó demasiado tiempo desde que verificaste el código o ya se usó para cambiar la contraseña. " +
                            "Pide un código nuevo para continuar."
                    } else {
                        "Pasó demasiado tiempo desde que verificaste el código o tu cuenta ya está activada. Vuelve a " +
                            "ingresar el código o inicia sesión."
                    },
                ),
            )
            Boton(
                texto = if (recuperacion) "Pedir un código nuevo" else "Ingresar el código de nuevo",
                onClick = onReintentar,
            )
            EnlaceVolver(onClick = onVolver)
        }
    }
}
