package com.pikafit.movil.feature.acceso.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Medidas

/** "o" entre dos líneas y "Continuar con Google" con el logo oficial sobre un botón oscuro. */
@Composable
fun BotonGoogle(onClick: () -> Unit, habilitado: Boolean, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(modifier = Modifier.weight(1f).height(1.dp).background(Colores.Borde))
            Text(text = "o", color = Colores.TextoTenue, fontFamily = Figtree, fontSize = 13.sp)
            Box(modifier = Modifier.weight(1f).height(1.dp).background(Colores.Borde))
        }
        OutlinedButton(
            onClick = onClick,
            enabled = habilitado,
            shape = CircleShape,
            border = BorderStroke(1.dp, Colores.Borde),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Colores.Superficie,
                contentColor = Colores.TextoFuerte,
                disabledContainerColor = Colores.Superficie,
                disabledContentColor = Colores.TextoTenue,
            ),
            modifier = Modifier.fillMaxWidth().height(Medidas.AltoControl),
        ) {
            Image(painter = painterResource(R.drawable.ic_google), contentDescription = null, modifier = Modifier.size(20.dp))
            Text(
                text = "Continuar con Google",
                fontFamily = Figtree,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
    }
}
