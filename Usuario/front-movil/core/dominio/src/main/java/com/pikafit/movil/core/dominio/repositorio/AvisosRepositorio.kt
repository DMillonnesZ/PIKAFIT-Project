package com.pikafit.movil.core.dominio.repositorio

import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.modelo.Aviso

/** Comunicados nuevos para avisar con la app cerrada. */
interface AvisosRepositorio {

    /** Los publicados desde la última revisión; vacío si no hay sesión guardada. */
    suspend fun nuevos(): Resultado<List<Aviso>>
}
