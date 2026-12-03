package com.pikafit.movil.ui

import android.Manifest
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.pikafit.movil.core.ui.plataforma.rememberPedirUbicacion

/**
 * Al entrar con su sesión, una vez por apertura, pide en un solo aviso la ubicación (para las clínicas más cercanas)
 * y las notificaciones (Android 13 o más); con la ubicación dada, pide encenderla si está apagada. Si niega algo, la
 * app sigue igual: las distancias salen desde su sede y no llegan avisos de comunicados.
 */
@Composable
fun PermisosSocio() {
    val extras = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        listOf(Manifest.permission.POST_NOTIFICATIONS)
    } else {
        emptyList()
    }
    val pedir = rememberPedirUbicacion(extras = extras)
    var pedido by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!pedido) {
            pedido = true
            pedir()
        }
    }
}
