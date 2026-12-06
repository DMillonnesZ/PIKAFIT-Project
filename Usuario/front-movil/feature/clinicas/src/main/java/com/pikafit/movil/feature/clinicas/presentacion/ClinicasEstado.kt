package com.pikafit.movil.feature.clinicas.presentacion

import com.pikafit.movil.core.dominio.modelo.Atencion
import com.pikafit.movil.core.dominio.modelo.ClinicaResumen
import com.pikafit.movil.core.dominio.modelo.ClinicasCercanas
import com.pikafit.movil.core.dominio.modelo.OrigenClinicas

/** Desde dónde ordenar: la ubicación del socio o su sede. */
enum class Orden { CercaDeMi, CercaDeMiSede }

/** Subir resultados: esperando, la barra con el avance, el "¡Listo!" o los motivos del rechazo. */
sealed interface EstadoSubida {
    data object Esperando : EstadoSubida
    data class Subiendo(val porcentaje: Int, val cantidad: Int) : EstadoSubida
    data class Lista(val cantidad: Int) : EstadoSubida
    data class Error(val mensajes: List<String>) : EstadoSubida
}

data class Celebracion(val titulo: String, val detalle: String)

/** Ya tiene la atención en otra clínica: antes de pedirla aquí se confirma el cambio. */
data class CambioDeClinica(val desde: String, val hacia: ClinicaResumen)

data class ClinicasEstado(
    val pendientes: List<String> = emptyList(),
    val datos: ClinicasCercanas? = null,
    val errorCarga: String? = null,
    val atencion: Atencion? = null,
    val pidiendo: String? = null,
    val cancelando: Boolean = false,
    val errorAccion: String? = null,
    val celebracion: Celebracion? = null,
    val cambio: CambioDeClinica? = null,
    val busqueda: String = "",
    val conServicio: Boolean = false,
    val orden: Orden = Orden.CercaDeMi,
    val ubicacionPermitida: Boolean = false,
    val subida: EstadoSubida = EstadoSubida.Esperando,
    val limiteSubida: String? = null,
    val avisoSeguir: Boolean = false,
) {
    val atencionPendiente: Atencion? get() = atencion?.takeIf { it.pendiente }

    val debeAtenderse: Boolean get() = "atencion" in pendientes

    /** Chequeo completo: "Continuar" entra al espacio del socio (la misma regla del back). */
    val chequeoCompleto: Boolean get() = pendientes.isEmpty()

    /** 0 pedir, 1 llegar a la recepción, 2 escanear el QR (ya está en la clínica), 3 subir resultados, 4 listo. */
    val pasoChequeo: Int
        get() {
            val pendiente = atencionPendiente
            return when {
                pendiente != null -> if (pendiente.enLaClinica) 2 else 1
                "atencion" in pendientes -> 0
                "resultados" in pendientes -> 3
                else -> 4
            }
        }

    val cargando: Boolean get() = datos == null && errorCarga == null

    val masCercanaArriba: Boolean get() = datos?.origen?.let { it != OrigenClinicas.SinUbicacion } == true

    /** Hay búsqueda o filtro: si no hay resultados se ofrece "Ver todas las clínicas". */
    val filtrando: Boolean get() = busqueda.isNotBlank() || conServicio
}
