package com.pikafit.movil.feature.acceso.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.pikafit.movil.core.ui.componentes.Boton
import com.pikafit.movil.core.ui.componentes.VarianteBoton
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Medidas
import com.pikafit.movil.core.ui.tema.Titulos
import com.pikafit.movil.feature.acceso.presentacion.iniciarsesion.AvisoAcceso

/**
 * Rayo amarillo con el aviso del acceso y, debajo, la tarjeta con el mensaje y lo que se puede hacer: activar la
 * cuenta (si existe) o "Entendido" (si no es socio).
 */
@Composable
fun AvisoRayo(aviso: AvisoAcceso, onActivar: (String) -> Unit, onCerrar: () -> Unit) {
    val (lineas, mensaje) = when (aviso) {
        is AvisoAcceso.Activar -> "¡Activa\ntu cuenta!" to
            "Usa el código que te enviamos al correo cuando te inscribiste en el gimnasio."
        AvisoAcceso.NoSocio -> "¿Aún no\neres socio?" to
            "Inscríbete en la recepción de cualquiera de nuestras sedes y te enviaremos tu código de activación."
    }
    Dialog(onDismissRequest = onCerrar) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.widthIn(max = 380.dp).semantics { paneTitle = lineas.replace("\n", " ") },
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().aspectRatio(1.5f)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val x = size.width / 300f
                    val y = size.height / 200f
                    val rayo = Path().apply {
                        moveTo(20 * x, 40 * y)
                        lineTo(294 * x, 6 * y)
                        lineTo(272 * x, 114 * y)
                        lineTo(178 * x, 124 * y)
                        lineTo(124 * x, 196 * y)
                        lineTo(138 * x, 132 * y)
                        lineTo(6 * x, 144 * y)
                        close()
                    }
                    drawPath(rayo, Colores.Primario)
                }
                Text(
                    text = lineas,
                    color = Colores.TextoSobrePrimario,
                    style = Titulos.Grande.copy(fontSize = 34.sp, lineHeight = 34.sp),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 24.dp).graphicsLayer { rotationZ = -4f },
                )
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Colores.Superficie, RoundedCornerShape(Medidas.RadioLg))
                    .border(BorderStroke(1.dp, Colores.Borde), RoundedCornerShape(Medidas.RadioLg))
                    .padding(18.dp),
            ) {
                Text(text = mensaje, color = Colores.TextoSuave, fontFamily = Figtree, fontSize = 15.sp, lineHeight = 21.sp)
                when (aviso) {
                    is AvisoAcceso.Activar -> {
                        Boton(texto = "Activar mi cuenta", onClick = { onActivar(aviso.correo) })
                        Boton(
                            texto = "Ahora no",
                            onClick = onCerrar,
                            variante = VarianteBoton.Discreto,
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        )
                    }
                    AvisoAcceso.NoSocio -> Boton(texto = "Entendido", onClick = onCerrar)
                }
            }
        }
    }
}
