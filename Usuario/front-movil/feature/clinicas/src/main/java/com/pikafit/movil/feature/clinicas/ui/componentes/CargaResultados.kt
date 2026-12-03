package com.pikafit.movil.feature.clinicas.ui.componentes

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.componentes.Boton
import com.pikafit.movil.core.ui.componentes.VarianteBoton
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Medidas
import com.pikafit.movil.core.ui.tema.Movimiento
import com.pikafit.movil.feature.clinicas.presentacion.EstadoSubida

/**
 * Subir resultados en PDF: se eligen en el selector del sistema y una barra muestra el avance real de la subida. Si el
 * back rechaza alguno, no se guarda ninguno y se muestra su motivo. Bloqueada hasta que la clínica registre la atención.
 */
@Composable
fun CargaResultados(
    estado: EstadoSubida,
    bloqueada: Boolean,
    limite: String?,
    onElegir: () -> Unit,
    onCancelar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lista = estado is EstadoSubida.Lista
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .background(Colores.Superficie, RoundedCornerShape(Medidas.RadioLg))
            .border(
                BorderStroke(1.dp, if (lista) Colores.Exito else if (bloqueada) Colores.BordeSuave else Colores.PrimarioBorde),
                RoundedCornerShape(Medidas.RadioLg),
            )
            .padding(20.dp)
            .alpha(if (bloqueada) 0.6f else 1f),
    ) {
        Icon(
            painter = painterResource(if (lista) R.drawable.ic_check else R.drawable.ic_nube),
            contentDescription = null,
            tint = if (lista) Colores.Exito else Colores.Primario,
            modifier = Modifier.size(44.dp),
        )
        Text("Subir resultados", color = Colores.TextoFuerte, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
        Text(
            text = if (bloqueada) {
                "Se habilita cuando la clínica registre tu atención."
            } else {
                "Ya puedes subir los resultados que te entregó la clínica."
            },
            color = Colores.TextoSuave,
            fontFamily = Figtree,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
        )

        when (estado) {
            is EstadoSubida.Subiendo -> {
                Barra(estado.porcentaje / 100f)
                Text(
                    "Subiendo… ${estado.porcentaje}%",
                    color = Colores.TextoFuerte,
                    fontFamily = Figtree,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    if (estado.cantidad == 1) "Espera mientras se sube tu PDF." else "Espera mientras se suben tus ${estado.cantidad} PDF.",
                    color = Colores.TextoTenue,
                    fontFamily = Figtree,
                    fontSize = 13.sp,
                )
                Boton("Cancelar", onCancelar, variante = VarianteBoton.Discreto)
            }
            is EstadoSubida.Lista -> {
                Barra(1f)
                Text(
                    if (estado.cantidad == 1) "¡Resultado subido!" else "¡Resultados subidos!",
                    color = Colores.Exito,
                    fontFamily = Figtree,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
            else -> {
                if (estado is EstadoSubida.Error) {
                    estado.mensajes.forEach { mensaje ->
                        Text(mensaje, color = Colores.ErrorTexto, fontFamily = Figtree, fontSize = 14.sp, textAlign = TextAlign.Center)
                    }
                }
                Boton(
                    texto = if (estado is EstadoSubida.Error) "Elegir otro PDF" else "Elegir PDF",
                    onClick = onElegir,
                    variante = VarianteBoton.Secundario,
                    habilitado = !bloqueada,
                )
                limite?.let { Text(it, color = Colores.TextoTenue, fontFamily = Figtree, fontSize = 12.sp) }
            }
        }
    }
}

@Composable
private fun Barra(fraccion: Float) {
    val ancho by animateFloatAsState(fraccion, tween(Movimiento.MEDIA, easing = Movimiento.CurvaSalida), label = "barra")
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .background(Colores.BordeSuave, RoundedCornerShape(4.dp)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(ancho)
                .fillMaxHeight()
                .background(Colores.Primario, RoundedCornerShape(4.dp))
                .align(Alignment.CenterStart),
        )
    }
}
