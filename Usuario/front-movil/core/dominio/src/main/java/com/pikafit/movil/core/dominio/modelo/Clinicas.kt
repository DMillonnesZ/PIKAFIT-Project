package com.pikafit.movil.core.dominio.modelo

/** Ubicación del socio; sin ella el back mide las distancias desde su sede. */
data class Punto(val latitud: Double, val longitud: Double)

/** Desde dónde se midieron las distancias. */
enum class OrigenClinicas { Ubicacion, Sede, SinUbicacion }

data class ClinicaResumen(
    val identificador: String,
    val nombre: String,
    val direccion: String,
    val distrito: String,
    /** "1,2 km", listo para mostrar; null sin ubicación ni sede. */
    val distanciaTexto: String?,
    val horarioResumen: String,
    val abiertaAhora: Boolean,
    val fotoUrl: String?,
)

/** Las clínicas de la más cercana a la más lejana; el mensaje lo da el back (también cuando no hay ninguna). */
data class ClinicasCercanas(
    val origen: OrigenClinicas,
    val mensaje: String,
    val clinicas: List<ClinicaResumen>,
)

data class DiaHorario(val nombre: String, val abierto: Boolean, val apertura: String?, val cierre: String?)

data class DetalleClinica(
    val identificador: String,
    val nombre: String,
    val descripcion: String,
    val direccion: String,
    val distrito: String,
    val provincia: String,
    val telefono: String?,
    val fotoUrl: String?,
    val horario: List<DiaHorario>,
    val abiertaAhora: Boolean,
    /** Pasos del chequeo: el QR primero y luego los requisitos de la clínica. */
    val guia: List<String>,
    /** Abre la clínica en Google Maps. */
    val mapaUrl: String,
    val distanciaTexto: String?,
)

/** Una indicación de la ruta; icono lo elige el back ("derecha", "ovalo", "bus"…). */
data class Indicacion(val texto: String, val distanciaTexto: String?, val icono: String)

/** Cómo llegar en un modo de viaje (auto, transporte público o a pie). */
data class OpcionRuta(
    val modo: String,
    val nombre: String,
    val disponible: Boolean,
    val duracionTexto: String?,
    val distanciaTexto: String?,
    val indicaciones: List<Indicacion>,
    val mapaUrl: String,
    val mensaje: String?,
    /** Puntos para dibujar la ruta en el mapa; vacío si no se pudo calcular (solo van los marcadores). */
    val trazo: List<Punto>,
)

/** Un extremo de la ruta: de dónde sale (su ubicación o su sede) o la clínica. */
data class PuntoRuta(val nombre: String, val punto: Punto)

data class ComoLlegar(
    val desdeSede: Boolean,
    val desde: PuntoRuta,
    val hasta: PuntoRuta,
    val mensaje: String,
    val opciones: List<OpcionRuta>,
)

/** La atención de hoy en una clínica: pendiente hasta que el socio escanea el QR de la recepción. */
data class Atencion(
    val codigo: String,
    val clinicaIdentificador: String?,
    val clinicaNombre: String,
    val pendiente: Boolean,
    val mensaje: String,
    /** Solo si se envió la ubicación: ya está en la clínica (toca escanear el QR). */
    val enLaClinica: Boolean,
)
