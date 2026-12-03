package com.pikafit.movil.core.dominio.repositorio

import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.modelo.ArchivoLocal
import com.pikafit.movil.core.dominio.modelo.MisResultados
import com.pikafit.movil.core.dominio.modelo.ProgresoSubida
import kotlinx.coroutines.flow.Flow

/** Resultados médicos del socio (PDF). */
interface ResultadosRepositorio {

    suspend fun ver(): Resultado<MisResultados>

    /** Sube los PDF con el avance real; si el back rechaza uno, no se guarda ninguno. */
    fun subir(archivos: List<ArchivoLocal>): Flow<ProgresoSubida>
}
