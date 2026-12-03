package com.pikafit.movil.core.ui.tema

import androidx.compose.ui.graphics.Color

/** Los colores de tokens.css de la web: ninguna pantalla escribe un color a mano. Planos, sin brillos. */
object Colores {
    // Marca
    val Primario = Color(0xFFFCF400)
    val PrimarioClaro = Color(0xFFFFF85C)
    val PrimarioSuave = Color(0x1FFCF400)
    val PrimarioBorde = Color(0x52FCF400)
    val TextoSobrePrimario = Color(0xFF111111)

    // Superficies
    val Fondo = Color(0xFF0A0A0A)
    val Superficie = Color(0xFF141414)
    val SuperficieHover = Color(0xFF1A1A1A)
    val SuperficieElevada = Color(0xFF1C1C1C)
    val Borde = Color(0x33FFFFFF)
    val BordeSuave = Color(0x14FFFFFF)
    val VeloFoto = Color(0xB80A0A0A)
    val VeloAviso = Color(0xB8050505)
    /** Barra fija sobre el contenido. */
    val Barra = Color(0xDB0A0A0A)

    // Texto
    val Texto = Color(0xFFFFF8EC)
    val TextoFuerte = Color(0xFFFFFFFF)
    val TextoSuave = Color(0xFFE9E4DD)
    val TextoTenue = Color(0xFFA8968A)
    val TextoSecundario = Color(0xFFA1A1AA)
    val TextoPlaceholder = Color(0xFF9A9590)

    // Estados
    val Error = Color(0xFFFF6A3D)
    val ErrorTexto = Color(0xFFFFC2AE)
    val ErrorFondo = Color(0x24FF6A3D)
    val ErrorBorde = Color(0x61FF6A3D)
    val AvisoTexto = Color(0xFFFFF9B8)
    val Peligro = Color(0xFFFF4D4F)
    val Exito = Color(0xFF3DDC84)
    val ExitoFondo = Color(0x1F3DDC84)
    val ExitoBorde = Color(0x593DDC84)

    /** Atención pedida: ámbar (amarillo hacia naranja). */
    val Ambar = Color(0xFFF2A300)
    val AmbarClaro = Color(0xFFFFC21A)
    val AmbarBrillo = Color(0x66F2A300)
    /** Fondo de las insignias y flechas sobre fotos. */
    val VeloInsignia = Color(0xC70A0A0A)

    // Mapa
    val MapaFondo = Color(0xFF1B1D20)
    /** Punto azul de "Mi ubicación", como en los mapas del celular. */
    val Ubicacion = Color(0xFF3B82F6)
    val UbicacionHalo = Color(0x473B82F6)
    val NeutroSuave = Color(0x14FFFFFF)
}
