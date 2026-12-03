package com.pikafit.movil

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.pikafit.movil.core.plataforma.avisos.AperturaAviso
import com.pikafit.movil.core.ui.plataforma.ActivadorUbicacion
import com.pikafit.movil.core.ui.plataforma.EscanerCodigo
import com.pikafit.movil.core.ui.plataforma.LocalActivadorUbicacion
import com.pikafit.movil.core.ui.plataforma.LocalEscanerCodigo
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

    @Inject
    lateinit var escaner: EscanerCodigo

    @Inject
    lateinit var activadorUbicacion: ActivadorUbicacion

    /** El comunicado de la notificación que tocó, hasta que la app lo abra. */
    private var comunicadoPendiente by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        // La app es siempre oscura: íconos claros en la barra de estado aunque el celular esté en modo claro
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        ocultarBarraDeNavegacion()
        // Solo al abrirse de verdad: al recrearse (por ejemplo al girar) ya lo abrió
        if (savedInstanceState == null) leerComunicado(intent)
        setContent {
            PikaFitTema {
                CompositionLocalProvider(
                    LocalSelectorCuentaGoogle provides selectorGoogle,
                    LocalEscanerCodigo provides escaner,
                    LocalActivadorUbicacion provides activadorUbicacion,
                ) {
                    PikaFitAppUi(
                        comunicadoPendiente = comunicadoPendiente,
                        onComunicadoAbierto = { comunicadoPendiente = null },
                    )
                }
            }
        }
    }

    /** Tocó una notificación con la app ya abierta. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        leerComunicado(intent)
    }

    private fun leerComunicado(intent: Intent?) {
        intent?.getStringExtra(AperturaAviso.EXTRA_COMUNICADO)?.let { comunicadoPendiente = it }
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
