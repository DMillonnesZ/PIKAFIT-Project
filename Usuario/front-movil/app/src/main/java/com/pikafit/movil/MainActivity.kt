package com.pikafit.movil

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import com.pikafit.movil.core.ui.plataforma.LocalSelectorCuentaGoogle
import com.pikafit.movil.core.ui.tema.PikaFitTema
import com.pikafit.movil.ui.PikaFitAppUi

/** Única actividad: dibuja la app con Compose y le entrega lo que necesita de la plataforma. */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val contenedor = (application as PikaFitApp).contenedor
        setContent {
            PikaFitTema {
                CompositionLocalProvider(LocalSelectorCuentaGoogle provides contenedor.selectorGoogle) {
                    PikaFitAppUi(contenedor)
                }
            }
        }
    }
}
