package com.pikafit.movil.core.almacenamiento

import android.content.Context
import androidx.core.content.edit
import com.pikafit.movil.core.datos.local.PreferenciasCoach
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** El modelo del Coach IA que eligió (no es un dato sensible: no se cifra). */
internal class PreferenciasCoachLocales @Inject constructor(@ApplicationContext contexto: Context) : PreferenciasCoach {

    private val preferencias = contexto.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)

    override var modelo: String?
        get() = preferencias.getString(MODELO, null)
        set(valor) = preferencias.edit { putString(MODELO, valor) }

    private companion object {
        const val ARCHIVO = "coach"
        const val MODELO = "modelo"
    }
}
