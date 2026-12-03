package com.pikafit.movil.core.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Medidas

enum class VarianteBoton { Primario, Secundario, Enlace, Discreto }

/**
 * Botón de la marca: el principal es la píldora amarilla a todo el ancho; el secundario, con borde amarillo; el
 * enlace, texto amarillo subrayado; el discreto, texto gris. Mientras carga muestra el círculo y no se puede pulsar.
 */
@Composable
fun Boton(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variante: VarianteBoton = VarianteBoton.Primario,
    cargando: Boolean = false,
    habilitado: Boolean = true,
    /** Ancho según el texto y menor alto (como "Continuar"). */
    compacto: Boolean = false,
    /** Ícono después del texto (la flecha de "Continuar"). */
    iconoFinal: Int? = null,
) {
    val activo = habilitado && !cargando
    when (variante) {
        VarianteBoton.Primario -> Button(
            onClick = onClick,
            enabled = activo,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = Colores.Primario,
                contentColor = Colores.TextoSobrePrimario,
                disabledContainerColor = if (cargando) Colores.Primario.copy(alpha = 0.85f) else Colores.SuperficieHover,
                disabledContentColor = if (cargando) Colores.TextoSobrePrimario else Colores.TextoTenue,
            ),
            contentPadding = PaddingValues(horizontal = 24.dp),
            modifier = if (compacto) modifier.height(42.dp) else modifier.fillMaxWidth().height(Medidas.AltoControl),
        ) { Contenido(texto, cargando, if (compacto) 16 else 18, iconoFinal = iconoFinal) }

        VarianteBoton.Secundario -> OutlinedButton(
            onClick = onClick,
            enabled = activo,
            shape = CircleShape,
            border = BorderStroke(1.5.dp, Colores.Primario),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = Colores.Primario,
                disabledContentColor = Colores.Primario.copy(alpha = 0.5f),
            ),
            modifier = modifier.height(Medidas.AltoControl - 8.dp),
        ) { Contenido(texto, cargando, 15) }

        VarianteBoton.Enlace, VarianteBoton.Discreto -> TextButton(
            onClick = onClick,
            enabled = activo,
            colors = ButtonDefaults.textButtonColors(
                contentColor = if (variante == VarianteBoton.Enlace) Colores.Primario else Colores.TextoTenue,
                disabledContentColor = Colores.TextoTenue.copy(alpha = 0.6f),
            ),
            modifier = modifier,
        ) {
            Contenido(texto, cargando, 14, subrayado = variante == VarianteBoton.Enlace)
        }
    }
}

@Composable
private fun Contenido(texto: String, cargando: Boolean, tamano: Int, subrayado: Boolean = false, iconoFinal: Int? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (cargando) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = LocalContentColor.current,
            )
        }
        Text(
            text = texto,
            fontSize = tamano.sp,
            fontWeight = FontWeight.ExtraBold,
            textDecoration = if (subrayado) TextDecoration.Underline else null,
        )
        if (iconoFinal != null && !cargando) {
            Icon(painterResource(iconoFinal), contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}
