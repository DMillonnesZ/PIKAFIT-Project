package com.pikafit.movil

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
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
        // La app es siempre oscura: íconos claros en la barra de estado aunque el celular esté en modo claro
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        ocultarBarraDeNavegacion()
        setContent {
            PikaFitTema {
                CompositionLocalProvider(LocalSelectorCuentaGoogle provides selectorGoogle) {
                    PikaFitAppUi()
                }
            }
        }
    }

    /** Android vuelve a mostrarla al volver a la app (o tras un diálogo): se oculta de nuevo. */
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) ocultarBarraDeNavegacion()
    }

    /** Pantalla completa: sin los botones de navegación del sistema; aparecen un momento al deslizar desde abajo. */
    private fun ocultarBarraDeNavegacion() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.navigationBars())
        }
    }
}
