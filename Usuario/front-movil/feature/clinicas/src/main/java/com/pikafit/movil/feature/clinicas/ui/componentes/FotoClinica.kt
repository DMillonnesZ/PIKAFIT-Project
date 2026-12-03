package com.pikafit.movil.feature.clinicas.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.tema.Colores

/** Foto de la clínica que sube el panel. Sin foto o si no carga, un fondo gris con el ícono del mapa. En gris si está cerrada. */
@Composable
fun FotoClinica(url: String?, nombre: String, modifier: Modifier = Modifier, gris: Boolean = false) {
    val vacia = @Composable {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Colores.SuperficieElevada)
                .semantics { contentDescription = nombre },
        ) {
            Icon(painterResource(R.drawable.ic_mapa), contentDescription = null, tint = Colores.TextoTenue, modifier = Modifier.size(40.dp))
        }
    }
    if (url.isNullOrBlank()) {
        Box(modifier = modifier) { vacia() }
        return
    }
    SubcomposeAsyncImage(
        model = url,
        contentDescription = nombre,
        contentScale = ContentScale.Crop,
        colorFilter = if (gris) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null,
        loading = { Box(modifier = Modifier.fillMaxSize().background(Colores.SuperficieElevada)) },
        error = { vacia() },
        modifier = modifier,
    )
}
