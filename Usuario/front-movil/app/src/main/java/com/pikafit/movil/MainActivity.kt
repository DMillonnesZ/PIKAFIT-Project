package com.pikafit.movil

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.pikafit.movil.ui.health.HealthScreen
import com.pikafit.movil.ui.theme.PikaFitTheme

class MainActivity : ComponentActivity() {

    // Si el socio los niega, la app sigue: sin avisos o sin escanear QR hasta que los active en Ajustes
    private val pedirPermisos = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) pedirPermisosFaltantes()
        setContent {
            PikaFitTheme {
                HealthScreen()
            }
        }
    }

    /** Avisos de comunicados (Android 13 o más) y cámara trasera para escanear los QR de la recepción. */
    private fun pedirPermisosFaltantes() {
        val permisos = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
            add(Manifest.permission.CAMERA)
        }.filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        if (permisos.isNotEmpty()) pedirPermisos.launch(permisos.toTypedArray())
    }
}
