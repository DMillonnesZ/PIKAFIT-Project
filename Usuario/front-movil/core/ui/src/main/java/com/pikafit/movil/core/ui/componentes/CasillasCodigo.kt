package com.pikafit.movil.core.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.ui.tema.BarlowCondensed
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Medidas

/**
 * El código de 6 dígitos en seis casillas. Por debajo es un solo campo numérico: el teclado, pegar el código del
 * correo y borrar funcionan como en cualquier campo.
 */
@Composable
fun CasillasCodigo(
    valor: String,
    onCambiar: (String) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    habilitado: Boolean = true,
    onCompleto: () -> Unit = {},
    largo: Int = 6,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BasicTextField(
            value = valor,
            onValueChange = { nuevo -> onCambiar(nuevo.filter(Char::isDigit).take(largo)) },
            enabled = habilitado,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onAny = { onCompleto() }),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Código de $largo dígitos" },
            decorationBox = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    repeat(largo) { posicion ->
                        val digito = valor.getOrNull(posicion)?.toString().orEmpty()
                        val borde = when {
                            error != null -> Colores.ErrorBorde
                            posicion == valor.length -> Colores.Primario
                            digito.isNotEmpty() -> Colores.Primario.copy(alpha = 0.8f)
                            else -> Colores.PrimarioBorde
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(Medidas.AltoControl + 4.dp)
                                .background(
                                    if (digito.isNotEmpty()) Colores.PrimarioSuave else Colores.Superficie,
                                    RoundedCornerShape(Medidas.RadioMd),
                                )
                                .border(BorderStroke(1.5.dp, borde), RoundedCornerShape(Medidas.RadioMd)),
                        ) {
                            Text(
                                text = digito,
                                color = Colores.TextoFuerte,
                                fontFamily = BarlowCondensed,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 28.sp,
                            )
                        }
                    }
                }
            },
        )
        if (error != null) {
            Text(text = error, color = Colores.ErrorTexto, fontFamily = Figtree, fontSize = 13.sp)
        }
    }
}
