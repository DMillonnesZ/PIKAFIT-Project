package com.pikafit.movil.feature.acceso.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree

/** Nota con el ícono de información ("¿No te llegó? Revisa tu carpeta de spam…") y sus acciones debajo. */
@Composable
fun AyudaAcceso(texto: String, modifier: Modifier = Modifier, acciones: (@Composable () -> Unit)? = null) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(
            painter = painterResource(R.drawable.ic_info),
            contentDescription = null,
            tint = Colores.Primario,
            modifier = Modifier.padding(top = 2.dp).size(18.dp),
        )
        Column {
            Text(text = texto, color = Colores.TextoSuave, fontFamily = Figtree, fontSize = 14.sp, lineHeight = 20.sp)
            acciones?.invoke()
        }
    }
}
