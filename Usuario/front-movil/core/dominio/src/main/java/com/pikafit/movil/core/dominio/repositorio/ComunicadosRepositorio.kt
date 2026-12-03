package com.pikafit.movil.core.dominio.repositorio

import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.modelo.Comunicado
import com.pikafit.movil.core.dominio.modelo.PaginaComunicados
import kotlinx.coroutines.flow.StateFlow

/** Los comunicados que el panel publica para su sede y para todas, y cuántos no ha visto. */
interface ComunicadosRepositorio {

    /** Cuántos se publicaron desde que abrió sus comunicados por última vez (el número sobre la campana). */
    val noLeidos: StateFlow<Int>

    /** Vuelve a contar los no leídos. */
    suspend fun contar()

    /** Abrió sus comunicados: el número vuelve a 0. */
    suspend fun marcarVistos()

    /** Del más reciente al más antiguo, de 20 en 20 (pagina empieza en 1). */
    suspend fun listar(pagina: Int): Resultado<PaginaComunicados>

    suspend fun detalle(identificador: String): Resultado<Comunicado>
}
