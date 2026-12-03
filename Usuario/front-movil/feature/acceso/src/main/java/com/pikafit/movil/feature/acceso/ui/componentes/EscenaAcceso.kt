package com.pikafit.movil.feature.acceso.ui.componentes

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.ui.componentes.LogoPikafit
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Medidas
import com.pikafit.movil.feature.acceso.R

/**
 * Escena fija del acceso, como en la web: el gimnasio de fondo oscurecido, el logo, el formulario y el lema. Se
 * desplaza si el teclado tapa el formulario.
 */
@Composable
fun EscenaAcceso(modifier: Modifier = Modifier, contenido: @Composable ColumnScope.() -> Unit) {
    Box(modifier = modifier.fillMaxSize().background(Colores.Fondo)) {
        Image(
            painter = painterResource(R.drawable.fondo_gimnasio),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(modifier = Modifier.fillMaxSize().background(Colores.VeloFoto))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
        ) {
            LogoPikafit()
            Text(
                text = "GIMNASIO",
                color = Colores.TextoTenue,
                fontFamily = Figtree,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp,
                letterSpacing = 3.sp,
                modifier = Modifier.padding(top = 6.dp, bottom = 28.dp),
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.widthIn(max = Medidas.AnchoFormulario).fillMaxWidth(),
                content = contenido,
            )
            Text(
                text = "ENTRENA · RINDE · PERTENECE",
                color = Colores.TextoTenue,
                fontFamily = Figtree,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 2.sp,
                modifier = Modifier.padding(top = 32.dp),
            )
        }
    }
}
