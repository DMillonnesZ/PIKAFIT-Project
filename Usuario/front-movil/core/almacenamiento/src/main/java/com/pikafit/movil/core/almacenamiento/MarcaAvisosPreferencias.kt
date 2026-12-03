package com.pikafit.movil.core.almacenamiento

import android.content.Context
import androidx.core.content.edit
import com.pikafit.movil.core.datos.local.MarcaAvisos
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Desde cuándo avisar de comunicados nuevos (no es un dato sensible: no se cifra). */
internal class MarcaAvisosPreferencias @Inject constructor(@ApplicationContext contexto: Context) : MarcaAvisos {

    private val preferencias = contexto.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)

    override var desde: String?
        get() = preferencias.getString(DESDE, null)
        set(valor) = preferencias.edit { putString(DESDE, valor) }

    companion object {
        const val ARCHIVO = "avisos"
        private const val DESDE = "desde"
    }
}
