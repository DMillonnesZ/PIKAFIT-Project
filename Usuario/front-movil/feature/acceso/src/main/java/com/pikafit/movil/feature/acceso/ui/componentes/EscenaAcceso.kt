package com.pikafit.movil.feature.acceso.ui.componentes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.ui.componentes.LogoPikafit
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Medidas
import com.pikafit.movil.core.ui.tema.Movimiento
import com.pikafit.movil.feature.acceso.R

/** Alto de la marca (logo y "GIMNASIO") y del lema: el formulario de cada pantalla queda entre los dos. */
private val ALTO_MARCA = 150.dp
private val ALTO_LEMA = 52.dp

/**
 * Escena fija del acceso, como en la web: el gimnasio de fondo (se enfoca al entrar), el logo animado arriba y el
 * lema abajo. Va detrás de la navegación, así al pasar de una pantalla a otra solo cambia el formulario y la escena
 * no se vuelve a animar.
 */
@Composable
fun FondoAcceso(modifier: Modifier = Modifier) {
    val enfoque = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enfoque.animateTo(1f, tween(900, easing = Movimiento.CurvaSalida)) }

    Box(modifier = modifier.fillMaxSize().background(Colores.Fondo)) {
        Image(
            painter = painterResource(R.drawable.fondo_gimnasio),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = enfoque.value
                    val escala = 1.06f - 0.06f * enfoque.value
                    scaleX = escala
                    scaleY = escala
                }
                // Desenfocada al principio (Android 12 o más; en los anteriores solo aparece)
                .blur((12f * (1f - enfoque.value)).dp),
        )
        Box(modifier = Modifier.fillMaxSize().background(Colores.VeloFoto))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize().systemBarsPadding(),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth().height(ALTO_MARCA),
            ) {
                LogoPikafit()
                Text(
                    text = "GIMNASIO",
                    color = Colores.TextoTenue,
                    fontFamily = Figtree,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    letterSpacing = 3.sp,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            Box(modifier = Modifier.weight(1f))
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().height(ALTO_LEMA)) {
                Text(
                    text = "ENTRENA · RINDE · PERTENECE",
                    color = Colores.TextoTenue,
                    fontFamily = Figtree,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 2.sp,
                )
            }
        }
    }
}

/**
 * Formulario de una pantalla del acceso, entre el logo y el lema de la escena. Se desplaza si el teclado lo tapa;
 * el fondo es transparente (la escena está detrás).
 */
@Composable
fun EscenaAcceso(modifier: Modifier = Modifier, contenido: @Composable ColumnScope.() -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(top = ALTO_MARCA, bottom = ALTO_LEMA)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.widthIn(max = Medidas.AnchoFormulario).fillMaxWidth(),
            content = contenido,
        )
    }
}
