package com.pikafit.movil.feature.perfil.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Medidas

private val Entrada = TextStyle(color = Colores.TextoFuerte, fontFamily = Figtree, fontSize = 14.sp)

/** Un campo del formulario con su título arriba, su ícono a la izquierda y el error debajo, como en la web. */
@Composable
fun CampoPerfil(
    etiqueta: String,
    icono: Int,
    error: String?,
    enfocado: Boolean = false,
    contenido: @Composable RowScope.() -> Unit,
) {
    val forma = RoundedCornerShape(Medidas.RadioMd)
    val borde = when {
        error != null -> Colores.Error
        enfocado -> Colores.Primario
        else -> Colores.Borde
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Text(etiqueta, color = Colores.TextoSecundario, fontFamily = Figtree, fontSize = 14.sp)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .background(Colores.Fondo, forma)
                .border(BorderStroke(1.dp, borde), forma)
                .padding(start = 14.dp, end = 12.dp),
        ) {
            Icon(painterResource(icono), contentDescription = null, tint = Colores.Primario, modifier = Modifier.size(18.dp))
            Box(modifier = Modifier.size(12.dp))
            contenido()
        }
        error?.let { Text(it, color = Colores.ErrorTexto, fontFamily = Figtree, fontSize = 12.sp) }
    }
}

/** Un campo de texto con su ícono; prefijo: el +51 fijo del teléfono. */
@Composable
fun CampoTextoPerfil(
    etiqueta: String,
    icono: Int,
    valor: String,
    onCambiar: (String) -> Unit,
    error: String?,
    marcador: String,
    teclado: KeyboardType = KeyboardType.Text,
    prefijo: String? = null,
) {
    var enfocado by remember { mutableStateOf(false) }
    CampoPerfil(etiqueta = etiqueta, icono = icono, error = error, enfocado = enfocado) {
        prefijo?.let {
            Text(it, color = Colores.TextoSuave, fontFamily = Figtree, fontSize = 14.sp, modifier = Modifier.padding(end = 8.dp))
            Box(modifier = Modifier.size(width = 1.dp, height = 18.dp).background(Colores.Borde))
            Box(modifier = Modifier.size(8.dp))
        }
        Box(modifier = Modifier.weight(1f).padding(vertical = 14.dp)) {
            if (valor.isEmpty()) Text(marcador, style = Entrada.copy(color = Colores.TextoPlaceholder))
            BasicTextField(
                value = valor,
                onValueChange = onCambiar,
                singleLine = true,
                textStyle = Entrada,
                cursorBrush = SolidColor(Colores.Primario),
                keyboardOptions = KeyboardOptions(keyboardType = teclado),
                modifier = Modifier.fillMaxWidth().onFocusChanged { enfocado = it.isFocused },
            )
        }
    }
}
