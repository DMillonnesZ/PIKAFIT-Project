package com.pikafit.movil.core.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.tema.Colores

/** Barra superior del socio, como en la web: el logo a la izquierda y el botón de apagar (cerrar sesión) a la derecha. */
@Composable
fun BarraSocio(saliendo: Boolean, onCerrarSesion: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth().background(Colores.Fondo).statusBarsPadding()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            LogoPikafit(tamano = 30.sp, animado = false)
            Box(modifier = Modifier.weight(1f))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .border(BorderStroke(1.dp, if (saliendo) Colores.Peligro else Colores.BordeSuave), CircleShape)
                    .clickable(enabled = !saliendo, role = Role.Button, onClickLabel = "Cerrar sesión", onClick = onCerrarSesion),
            ) {
                if (saliendo) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.4.dp, color = Colores.Peligro)
                } else {
                    Icon(
                        painter = painterResource(R.drawable.ic_apagar),
                        contentDescription = "Cerrar sesión",
                        tint = Colores.TextoSuave,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Colores.BordeSuave))
    }
}
