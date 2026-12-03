package com.pikafit.movil.feature.resultados.navegacion

import androidx.compose.foundation.layout.PaddingValues
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.pikafit.movil.core.navegacion.Resultados
import com.pikafit.movil.feature.resultados.ui.ResultadosRuta

/** Mis resultados. relleno: el espacio de las barras de arriba y de abajo. */
fun NavGraphBuilder.pantallaResultados(relleno: PaddingValues) {
    composable<Resultados> { ResultadosRuta(relleno = relleno) }
}
