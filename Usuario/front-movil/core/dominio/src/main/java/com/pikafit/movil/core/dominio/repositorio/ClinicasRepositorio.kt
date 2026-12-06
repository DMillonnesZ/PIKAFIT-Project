package com.pikafit.movil.core.dominio.repositorio

import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.modelo.Atencion
import com.pikafit.movil.core.dominio.modelo.ClinicasCercanas
import com.pikafit.movil.core.dominio.modelo.ComoLlegar
import com.pikafit.movil.core.dominio.modelo.DetalleClinica
import com.pikafit.movil.core.dominio.modelo.Punto

/** Clínicas afiliadas y la atención del chequeo general. */
interface ClinicasRepositorio {

    /** De la más cercana a la más lejana; el back aplica la búsqueda (nombre o distrito) y el filtro. */
    suspend fun cercanas(punto: Punto?, buscar: String, conServicio: Boolean): Resultado<ClinicasCercanas>

    suspend fun detalle(identificador: String, punto: Punto?): Resultado<DetalleClinica>

    suspend fun comoLlegar(identificador: String, punto: Punto?): Resultado<ComoLlegar>

    /** Vale hasta el fin del día y reemplaza la que tuviera pendiente en otra clínica. */
    suspend fun pedirAtencion(identificador: String): Resultado<Atencion>

    /** La pendiente de hoy o null. Con la ubicación, el back dice si ya llegó a la clínica. */
    suspend fun atencionActual(punto: Punto?): Resultado<Atencion?>

    /** El texto del QR que muestra la recepción: registra la atención. */
    suspend fun escanearQr(qr: String): Resultado<Atencion>

    suspend fun cancelarAtencion(): Resultado<Unit>
}
