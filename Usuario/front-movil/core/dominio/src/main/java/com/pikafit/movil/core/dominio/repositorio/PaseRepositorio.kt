package com.pikafit.movil.core.dominio.repositorio

import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.modelo.Pase

/** El pase de asistencia del socio. */
interface PaseRepositorio {
    /** Uno nuevo (el anterior deja de servir). */
    suspend fun generar(): Resultado<Pase>
}
