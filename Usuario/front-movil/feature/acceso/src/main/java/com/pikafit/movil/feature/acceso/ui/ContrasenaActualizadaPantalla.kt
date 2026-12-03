package com.pikafit.movil.feature.acceso.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.componentes.Boton
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.feature.acceso.ui.componentes.EscenaAcceso
import com.pikafit.movil.feature.acceso.ui.componentes.TituloAcceso
import com.pikafit.movil.feature.acceso.ui.componentes.descripcion

/** Fin de la recuperación: el check y "Iniciar sesión" (la activación entra directo a su espacio). */
@Composable
fun ContrasenaActualizadaPantalla(onIniciarSesion: () -> Unit) {
    EscenaAcceso {
        Column(
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(72.dp).border(BorderStroke(3.dp, Colores.Exito), CircleShape),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = Colores.Exito,
                    modifier = Modifier.padding(16.dp),
                )
            }
            TituloAcceso(
                resaltado = "¡Listo!",
                centrado = true,
                descripcion = descripcion(
                    "Tu contraseña se actualizó. Por seguridad, cerramos las sesiones abiertas en otros dispositivos. " +
                        "Ya puedes iniciar sesión.",
                ),
            )
            Boton(texto = "Iniciar sesión", onClick = onIniciarSesion)
        }
    }
}
