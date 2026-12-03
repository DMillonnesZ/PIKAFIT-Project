package com.pikafit.movil.core.ui.componentes

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Medidas
import com.pikafit.movil.core.ui.tema.Movimiento

/**
 * Campo de la marca: ícono amarillo a la izquierda, etiqueta que sube al escribir y el error en rojo debajo. Colores
 * planos: borde amarillo, rojo si hay error.
 */
@Composable
fun CampoTexto(
    etiqueta: String,
    valor: String,
    onCambiar: (String) -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icono: Int? = null,
    error: String? = null,
    pista: String? = null,
    tipoTeclado: KeyboardType = KeyboardType.Text,
    accionTeclado: ImeAction = ImeAction.Next,
    onAccion: () -> Unit = {},
    oculto: Boolean = false,
    habilitado: Boolean = true,
    accion: (@Composable () -> Unit)? = null,
) {
    val interaccion = remember { MutableInteractionSource() }
    val enfocado by interaccion.collectIsFocusedAsState()
    val borde = when {
        error != null -> if (enfocado) Colores.Error else Colores.ErrorBorde
        enfocado -> Colores.Primario
        else -> Colores.PrimarioBorde
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(Medidas.AltoControl)
                .background(Colores.Superficie, RoundedCornerShape(Medidas.RadioLg))
                .border(BorderStroke(1.5.dp, borde), RoundedCornerShape(Medidas.RadioLg))
                .padding(start = if (icono != null) 10.dp else 16.dp, end = if (accion != null) 4.dp else 14.dp),
        ) {
            if (icono != null) {
                Icon(
                    painter = painterResource(icono),
                    contentDescription = null,
                    tint = Colores.Primario,
                    modifier = Modifier.padding(end = 10.dp).size(20.dp),
                )
            }
            // Ocupa todo el alto del campo: la etiqueta sube al escribir y el texto queda debajo, sin montarse
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                val arriba by animateFloatAsState(
                    targetValue = if (enfocado || valor.isNotEmpty()) 1f else 0f,
                    animationSpec = tween(Movimiento.RAPIDA, easing = Movimiento.CurvaSalida),
                    label = "etiqueta",
                )
                Text(
                    text = etiqueta,
                    color = if (enfocado && error == null) Colores.Primario else Colores.TextoPlaceholder,
                    fontFamily = Figtree,
                    fontSize = (16f - 4f * arriba).sp,
                    maxLines = 1,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .graphicsLayer { translationY = -13.dp.toPx() * arriba },
                )
                BasicTextField(
                    value = valor,
                    onValueChange = onCambiar,
                    enabled = habilitado,
                    singleLine = true,
                    textStyle = TextStyle(color = Colores.Texto, fontFamily = Figtree, fontSize = 16.sp),
                    cursorBrush = SolidColor(Colores.Primario),
                    visualTransformation = if (oculto) PasswordVisualTransformation() else VisualTransformation.None,
                    keyboardOptions = KeyboardOptions(keyboardType = tipoTeclado, imeAction = accionTeclado),
                    keyboardActions = KeyboardActions(onAny = { onAccion() }),
                    interactionSource = interaccion,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomStart)
                        .padding(bottom = 7.dp)
                        .semantics { contentDescription = etiqueta },
                )
            }
            accion?.invoke()
        }
        val ayuda = error ?: pista?.takeIf { enfocado }
        if (ayuda != null) {
            Text(
                text = ayuda,
                color = if (error != null) Colores.ErrorTexto else Colores.TextoTenue,
                fontFamily = Figtree,
                fontSize = 13.sp,
            )
        }
    }
}

/** Contraseña con el candado y el ojo para mostrarla u ocultarla. */
@Composable
fun CampoContrasena(
    etiqueta: String,
    valor: String,
    onCambiar: (String) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    pista: String? = null,
    accionTeclado: ImeAction = ImeAction.Done,
    onAccion: () -> Unit = {},
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    CampoTexto(
        etiqueta = etiqueta,
        valor = valor,
        onCambiar = onCambiar,
        modifier = modifier,
        icono = R.drawable.ic_candado,
        error = error,
        pista = pista,
        tipoTeclado = KeyboardType.Password,
        accionTeclado = accionTeclado,
        onAccion = onAccion,
        oculto = !visible,
        accion = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    painter = painterResource(if (visible) R.drawable.ic_ojo_tachado else R.drawable.ic_ojo),
                    contentDescription = if (visible) "Ocultar contraseña" else "Mostrar contraseña",
                    tint = Colores.TextoSuave,
                )
            }
        },
    )
}
