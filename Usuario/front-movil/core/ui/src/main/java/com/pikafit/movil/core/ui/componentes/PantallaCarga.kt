package com.pikafit.movil.core.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree

/** Pantalla completa mientras se espera algo (recuperar la sesión…). */
@Composable
fun PantallaCarga(mensaje: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().background(Colores.Fondo),
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LogoPikafit(tamano = 44.sp)
        CircularProgressIndicator(color = Colores.Primario, strokeWidth = 3.dp)
        Text(text = mensaje, color = Colores.TextoSuave, fontFamily = Figtree, fontSize = 15.sp)
    }
}
