package com.pikafit.movil.feature.acceso.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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

/** "← Volver al inicio de sesión", al pie de los pasos de la recuperación y la activación. */
@Composable
fun EnlaceVolver(onClick: () -> Unit, modifier: Modifier = Modifier, texto: String = "Volver al inicio de sesión") {
    TextButton(onClick = onClick, modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
                painter = painterResource(R.drawable.ic_flecha_atras),
                contentDescription = null,
                tint = Colores.TextoSuave,
                modifier = Modifier.size(18.dp),
            )
            Text(text = texto, color = Colores.TextoSuave, fontFamily = Figtree, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}
