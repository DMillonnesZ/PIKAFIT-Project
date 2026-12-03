package com.pikafit.movil

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import com.pikafit.movil.core.ui.plataforma.LocalSelectorCuentaGoogle
import com.pikafit.movil.core.ui.plataforma.SelectorCuentaGoogle
import com.pikafit.movil.core.ui.tema.PikaFitTema
import com.pikafit.movil.ui.PikaFitAppUi
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** Única actividad: dibuja la app con Compose y le entrega lo que necesita de la plataforma. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var selectorGoogle: SelectorCuentaGoogle

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            PikaFitTema {
                CompositionLocalProvider(LocalSelectorCuentaGoogle provides selectorGoogle) {
                    PikaFitAppUi()
                }
            }
        }
    }
}
