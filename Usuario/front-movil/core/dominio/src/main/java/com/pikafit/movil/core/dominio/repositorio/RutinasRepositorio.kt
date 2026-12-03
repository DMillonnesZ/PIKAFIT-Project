package com.pikafit.movil.core.dominio.repositorio

import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.modelo.CatalogoRutinas
import com.pikafit.movil.core.dominio.modelo.Objetivo
import com.pikafit.movil.core.dominio.modelo.Recomendacion
import com.pikafit.movil.core.dominio.modelo.RutinaDetalle

/** Rutinas del gimnasio y el análisis de la IA (lo hace y lo guarda el back). */
interface RutinasRepositorio {

    suspend fun recomendacion(): Resultado<Recomendacion>

    suspend fun catalogo(): Resultado<CatalogoRutinas>

    suspend fun detalle(codigo: String): Resultado<RutinaDetalle>

    /** Lee sus resultados con la IA (puede tardar hasta un minuto). Sin objetivo, la IA elige. */
    suspend fun analizar(objetivo: Objetivo?): Resultado<Recomendacion>
}
