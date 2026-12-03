package com.pikafit.movil.feature.rutina.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.dominio.modelo.RutinaResumen
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.tema.BarlowCondensed
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Medidas

/** Una rutina de la lista: portada, sello "Recomendada", sus datos y por qué la IA la recomienda. Toda la tarjeta la abre. */
@Composable
fun TarjetaRutina(rutina: RutinaResumen, onAbrir: () -> Unit, modifier: Modifier = Modifier) {
    val forma = RoundedCornerShape(Medidas.RadioLg)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(forma)
            .background(Colores.Superficie, forma)
            .border(BorderStroke(1.dp, Colores.Borde), forma)
            .clickable(role = Role.Button, onClickLabel = "Ver la rutina ${rutina.nombre}", onClick = onAbrir),
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
            MedioRutina(medio = rutina.portada, descripcion = null, modifier = Modifier.matchParentSize()) {
                Inicial(rutina.nombre, 48)
            }
            if (rutina.recomendada) Sello(Modifier.align(Alignment.TopStart).padding(12.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
            Text(rutina.nombre, color = Colores.TextoFuerte, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            DatosRutina(rutina.objetivoTexto, rutina.nivelTexto, rutina.duracionMinutos, rutina.ejercicios)
            rutina.motivo?.let { Text(it, color = Colores.Texto, fontFamily = Figtree, fontSize = 14.sp, lineHeight = 20.sp) }
        }
    }
}

/** Sin portada: la inicial del nombre en amarillo. */
@Composable
fun Inicial(nombre: String, tamano: Int) {
    Text(
        nombre.take(1).uppercase(),
        color = Colores.Primario,
        fontFamily = BarlowCondensed,
        fontStyle = FontStyle.Italic,
        fontWeight = FontWeight.Black,
        fontSize = tamano.sp,
    )
}

@Composable
private fun Sello(modifier: Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .background(Colores.Primario, CircleShape)
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = Colores.TextoSobrePrimario, modifier = Modifier.size(14.dp))
        Text("Recomendada", color = Colores.TextoSobrePrimario, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
    }
}
