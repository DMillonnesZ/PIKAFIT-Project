package com.pikafit.movil.feature.clinicas.ui.componentes

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import android.text.TextPaint
import android.text.TextUtils
import android.view.MotionEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.pikafit.movil.core.dominio.modelo.Punto
import com.pikafit.movil.core.dominio.modelo.PuntoRuta
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

private const val ZOOM_MAXIMO_ENCUADRE = 17.0
private const val MARGEN_ENCUADRE_DP = 36

/**
 * Mapa con la ruta hasta la clínica, como el de la web: calles de OpenStreetMap pasadas a tonos oscuros, la ruta en
 * amarillo, la clínica con su nombre y el punto de partida (azul "Mi ubicación" o la sede). El punto azul sigue al
 * socio sin volver a encuadrar el mapa.
 */
@Composable
fun MapaRuta(
    desde: PuntoRuta,
    hasta: PuntoRuta,
    desdeUbicacion: Boolean,
    trazo: List<Punto>,
    enVivo: Punto?,
    modifier: Modifier = Modifier,
) {
    val contexto = LocalContext.current
    val ciclo = LocalLifecycleOwner.current
    val mapa = remember { crearMapa(contexto) }
    val capas = remember { CapasRuta() }

    // El mapa sigue el ciclo de la pantalla (descargas de teselas) y se libera al salir
    DisposableEffect(ciclo, mapa) {
        val observador = LifecycleEventObserver { _, evento ->
            when (evento) {
                Lifecycle.Event.ON_RESUME -> mapa.onResume()
                Lifecycle.Event.ON_PAUSE -> mapa.onPause()
                else -> Unit
            }
        }
        ciclo.lifecycle.addObserver(observador)
        onDispose {
            ciclo.lifecycle.removeObserver(observador)
            mapa.onDetach()
        }
    }

    LaunchedEffect(mapa, desde, hasta, desdeUbicacion, trazo) {
        capas.dibujar(mapa, contexto, desde, hasta, desdeUbicacion, trazo)
    }
    LaunchedEffect(mapa, enVivo, desdeUbicacion) {
        if (desdeUbicacion && enVivo != null) capas.moverOrigen(mapa, enVivo)
    }

    Box(
        modifier = modifier
            .background(Colores.MapaFondo)
            .semantics { contentDescription = "Mapa de la ruta desde ${desde.nombre} hasta ${hasta.nombre}" },
    ) {
        AndroidView(factory = { mapa }, modifier = Modifier.matchParentSize())
        // Los créditos de OpenStreetMap son obligatorios
        Text(
            "© OpenStreetMap",
            color = Colores.TextoSecundario,
            fontFamily = Figtree,
            fontSize = 10.sp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .background(Colores.VeloAviso)
                .padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@SuppressLint("ClickableViewAccessibility") // solo evita que la página se desplace al mover el mapa
private fun crearMapa(contexto: Context): MapView {
    Configuration.getInstance().apply {
        userAgentValue = contexto.packageName
        osmdroidBasePath = File(contexto.cacheDir, "osmdroid")
        osmdroidTileCache = File(osmdroidBasePath, "teselas")
    }
    return MapView(contexto).apply {
        setTileSource(TileSourceFactory.MAPNIK)
        setMultiTouchControls(true)
        isTilesScaledToDpi = true
        minZoomLevel = 4.0
        maxZoomLevel = 19.0
        zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
        setBackgroundColor(Colores.MapaFondo.toArgb())
        overlayManager.tilesOverlay.apply {
            loadingBackgroundColor = Colores.MapaFondo.toArgb()
            loadingLineColor = Colores.MapaFondo.toArgb()
            setColorFilter(ColorMatrixColorFilter(filtroOscuro()))
        }
        setOnTouchListener { vista, evento ->
            if (evento.action == MotionEvent.ACTION_DOWN) vista.parent?.requestDisallowInterceptTouchEvent(true)
            false
        }
    }
}

/** Lo que se dibuja sobre el mapa: se reemplaza al cambiar la ruta o el modo. */
private class CapasRuta {
    private var halo: Polyline? = null
    private var linea: Polyline? = null
    private var clinica: Marker? = null
    private var origen: Marker? = null

    fun dibujar(
        mapa: MapView,
        contexto: Context,
        desde: PuntoRuta,
        hasta: PuntoRuta,
        desdeUbicacion: Boolean,
        trazo: List<Punto>,
    ) {
        listOfNotNull(halo, linea, clinica, origen).forEach { mapa.overlays.remove(it) }
        val densidad = contexto.resources.displayMetrics.density
        val inicio = desde.punto.aGeo()
        val fin = hasta.punto.aGeo()
        val puntos = trazo.map { it.aGeo() }

        // Sin ruta calculada solo van los dos marcadores: una línea recta cruzaría casas y confundiría
        if (puntos.size > 1) {
            halo = linea(puntos, Colores.Primario.copy(alpha = 0.45f).toArgb(), 12f * densidad).also { mapa.overlays.add(it) }
            linea = linea(puntos, Colores.Primario.toArgb(), 5f * densidad).also { mapa.overlays.add(it) }
        } else {
            halo = null
            linea = null
        }
        clinica = Marker(mapa).apply {
            position = fin
            icon = BitmapDrawable(contexto.resources, Marcas.clinica(contexto, hasta.nombre))
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            setInfoWindow(null)
            setOnMarkerClickListener { _, _ -> true }
            title = hasta.nombre
        }.also { mapa.overlays.add(it) }
        origen = Marker(mapa).apply {
            position = inicio
            val marca = Marcas.origen(contexto, if (desdeUbicacion) "Mi ubicación" else desde.nombre, desdeUbicacion)
            icon = BitmapDrawable(contexto.resources, marca.imagen)
            setAnchor(Marker.ANCHOR_CENTER, marca.anclaY)
            setInfoWindow(null)
            setOnMarkerClickListener { _, _ -> true }
            title = desde.nombre
        }.also { mapa.overlays.add(it) }

        val todos = puntos + inicio + fin
        val encuadrar = {
            mapa.zoomToBoundingBox(BoundingBox.fromGeoPointsSafe(todos), false, (MARGEN_ENCUADRE_DP * densidad).toInt())
            if (mapa.zoomLevelDouble > ZOOM_MAXIMO_ENCUADRE) mapa.controller.setZoom(ZOOM_MAXIMO_ENCUADRE)
        }
        if (mapa.isLayoutOccurred) encuadrar() else mapa.addOnFirstLayoutListener { _, _, _, _, _ -> encuadrar() }
        mapa.invalidate()
    }

    fun moverOrigen(mapa: MapView, punto: Punto) {
        origen?.position = punto.aGeo()
        mapa.invalidate()
    }

    private fun linea(puntos: List<GeoPoint>, color: Int, ancho: Float) = Polyline().apply {
        setPoints(puntos)
        outlinePaint.apply {
            this.color = color
            strokeWidth = ancho
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            isAntiAlias = true
        }
    }
}

private fun Punto.aGeo() = GeoPoint(latitud, longitud)

/** Marcadores dibujados como en la web (no usan HTML: se pintan una vez en un bitmap). */
private object Marcas {

    class Marca(val imagen: Bitmap, val anclaY: Float)

    /** Pin amarillo con una cruz y el nombre de la clínica, con un piquito que apunta a ella. */
    fun clinica(contexto: Context, nombre: String): Bitmap {
        val d = contexto.resources.displayMetrics.density
        val texto = pinceles(contexto, 12f * d, Colores.TextoSobrePrimario.toArgb())
        val circulo = 22f * d
        val borde = 2f * d
        val piquito = 7f * d
        val nombreCorto = TextUtils.ellipsize(nombre, texto, 180f * d, TextUtils.TruncateAt.END).toString()
        val ancho = borde * 2 + 4f * d + circulo + 6f * d + texto.measureText(nombreCorto) + 10f * d
        val alto = borde * 2 + 4f * d * 2 + circulo
        val bitmap = Bitmap.createBitmap(ancho.toInt() + 1, (alto + piquito).toInt() + 1, Bitmap.Config.ARGB_8888)
        val lienzo = Canvas(bitmap)
        val relleno = Paint(Paint.ANTI_ALIAS_FLAG)

        // Píldora con borde oscuro
        relleno.color = Colores.TextoSobrePrimario.toArgb()
        lienzo.drawRoundRect(RectF(0f, 0f, ancho, alto), alto / 2, alto / 2, relleno)
        relleno.color = Colores.Primario.toArgb()
        lienzo.drawRoundRect(RectF(borde, borde, ancho - borde, alto - borde), alto / 2, alto / 2, relleno)
        // Piquito
        relleno.color = Colores.TextoSobrePrimario.toArgb()
        lienzo.drawPath(
            Path().apply {
                moveTo(ancho / 2 - piquito, alto - 1)
                lineTo(ancho / 2 + piquito, alto - 1)
                lineTo(ancho / 2, alto + piquito)
                close()
            },
            relleno,
        )
        // Círculo oscuro con la cruz amarilla
        val cx = borde + 4f * d + circulo / 2
        val cy = alto / 2
        lienzo.drawCircle(cx, cy, circulo / 2, relleno)
        val cruz = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Colores.Primario.toArgb()
            strokeWidth = 2.6f * d
            strokeCap = Paint.Cap.ROUND
        }
        val brazo = 4.5f * d
        lienzo.drawLine(cx - brazo, cy, cx + brazo, cy, cruz)
        lienzo.drawLine(cx, cy - brazo, cx, cy + brazo, cruz)
        // Nombre
        val x = cx + circulo / 2 + 6f * d
        lienzo.drawText(nombreCorto, x, cy - (texto.descent() + texto.ascent()) / 2, texto)
        return bitmap
    }

    /** Punto de partida: azul con halo ("Mi ubicación") o gris (la sede), con su nombre en una etiqueta azul debajo. */
    fun origen(contexto: Context, etiqueta: String, enVivo: Boolean): Marca {
        val d = contexto.resources.displayMetrics.density
        val texto = pinceles(contexto, 12f * d, Colores.TextoFuerte.toArgb())
        val etiquetaCorta = TextUtils.ellipsize(etiqueta, texto, 180f * d, TextUtils.TruncateAt.END).toString()
        val halo = 8f * d
        val punto = 16f * d
        val bordePunto = 3f * d
        val altoEtiqueta = 20f * d
        val anchoEtiqueta = texto.measureText(etiquetaCorta) + 16f * d
        val ancho = maxOf(anchoEtiqueta, punto + halo * 2)
        val centroY = halo + punto / 2
        val alto = centroY + punto / 2 + 6f * d + altoEtiqueta
        val bitmap = Bitmap.createBitmap(ancho.toInt() + 1, alto.toInt() + 1, Bitmap.Config.ARGB_8888)
        val lienzo = Canvas(bitmap)
        val relleno = Paint(Paint.ANTI_ALIAS_FLAG)
        val cx = ancho / 2

        if (enVivo) {
            relleno.color = Colores.UbicacionHalo.toArgb()
            lienzo.drawCircle(cx, centroY, punto / 2 + halo, relleno)
        }
        relleno.color = Colores.TextoFuerte.toArgb()
        lienzo.drawCircle(cx, centroY, punto / 2, relleno)
        relleno.color = (if (enVivo) Colores.Ubicacion else Colores.TextoSecundario).toArgb()
        lienzo.drawCircle(cx, centroY, punto / 2 - bordePunto, relleno)

        val arriba = centroY + punto / 2 + 6f * d
        relleno.color = Colores.Ubicacion.toArgb()
        lienzo.drawRoundRect(
            RectF(cx - anchoEtiqueta / 2, arriba, cx + anchoEtiqueta / 2, arriba + altoEtiqueta),
            altoEtiqueta / 2,
            altoEtiqueta / 2,
            relleno,
        )
        lienzo.drawText(
            etiquetaCorta,
            cx - texto.measureText(etiquetaCorta) / 2,
            arriba + altoEtiqueta / 2 - (texto.descent() + texto.ascent()) / 2,
            texto,
        )
        return Marca(bitmap, anclaY = centroY / alto)
    }

    private fun pinceles(contexto: Context, tamano: Float, color: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = tamano
        this.color = color
        typeface = ResourcesCompat.getFont(contexto, R.font.figtree_extrabold)
    }
}

/**
 * Calles claras pasadas a tonos oscuros, igual que el filtro de la web:
 * invert(1) hue-rotate(180deg) brightness(0.95) contrast(0.85) saturate(0.4).
 */
private fun filtroOscuro(): android.graphics.ColorMatrix {
    fun matriz(a: FloatArray) = android.graphics.ColorMatrix(a)
    val invertir = matriz(floatArrayOf(-1f, 0f, 0f, 0f, 255f, 0f, -1f, 0f, 0f, 255f, 0f, 0f, -1f, 0f, 255f, 0f, 0f, 0f, 1f, 0f))
    val angulo = Math.toRadians(180.0)
    val c = cos(angulo).toFloat()
    val s = sin(angulo).toFloat()
    val tono = matriz(
        floatArrayOf(
            0.213f + c * 0.787f - s * 0.213f, 0.715f - c * 0.715f - s * 0.715f, 0.072f - c * 0.072f + s * 0.928f, 0f, 0f,
            0.213f - c * 0.213f + s * 0.143f, 0.715f + c * 0.285f + s * 0.140f, 0.072f - c * 0.072f - s * 0.283f, 0f, 0f,
            0.213f - c * 0.213f - s * 0.787f, 0.715f - c * 0.715f + s * 0.715f, 0.072f + c * 0.928f + s * 0.072f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        ),
    )
    val brillo = 0.95f
    val luz = matriz(floatArrayOf(brillo, 0f, 0f, 0f, 0f, 0f, brillo, 0f, 0f, 0f, 0f, 0f, brillo, 0f, 0f, 0f, 0f, 0f, 1f, 0f))
    val k = 0.85f
    val desplazamiento = (0.5f - 0.5f * k) * 255f
    val contraste = matriz(
        floatArrayOf(k, 0f, 0f, 0f, desplazamiento, 0f, k, 0f, 0f, desplazamiento, 0f, 0f, k, 0f, desplazamiento, 0f, 0f, 0f, 1f, 0f),
    )
    val saturacion = android.graphics.ColorMatrix().apply { setSaturation(0.4f) }
    return invertir.apply {
        postConcat(tono)
        postConcat(luz)
        postConcat(contraste)
        postConcat(saturacion)
    }
}
