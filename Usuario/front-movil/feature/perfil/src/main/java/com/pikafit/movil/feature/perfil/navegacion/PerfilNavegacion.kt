package com.pikafit.movil.feature.perfil.navegacion

import androidx.compose.foundation.layout.PaddingValues
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.pikafit.movil.core.navegacion.Perfil
import com.pikafit.movil.feature.perfil.ui.PerfilRuta

/** Mi perfil. relleno: el espacio de las barras de arriba y de abajo. */
fun NavGraphBuilder.pantallaPerfil(relleno: PaddingValues) {
    composable<Perfil> { PerfilRuta(relleno = relleno) }
}
