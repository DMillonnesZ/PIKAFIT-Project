package com.pikafit.movil.feature.pase.navegacion

import androidx.compose.foundation.layout.PaddingValues
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.pikafit.movil.core.navegacion.Qr
import com.pikafit.movil.feature.pase.ui.PaseRuta

/** QR: su pase de entrada. relleno: el espacio de las barras de arriba y de abajo. */
fun NavGraphBuilder.pantallaQr(relleno: PaddingValues) {
    composable<Qr> { PaseRuta(relleno = relleno) }
}
