package com.pikafit.movil.core.almacenamiento

import android.content.Context
import androidx.core.content.edit
import com.pikafit.movil.core.red.FuenteTokens
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Tokens de la sesión cifrados con el Keystore. Se leen del disco una sola vez y quedan en memoria; el archivo está
 * excluido de las copias de seguridad.
 */
@Singleton
internal class TokensCifrados @Inject constructor(@ApplicationContext contexto: Context) : FuenteTokens {

    private val preferencias = contexto.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)
    private val cifrador = CifradorKeystore(ALIAS)

    @Volatile
    private var cache: Pair<String?, String?>? = null

    private fun leer(): Pair<String?, String?> = cache ?: synchronized(this) {
        cache ?: Pair(
            preferencias.getString(ACCESO, null)?.let(cifrador::descifrar),
            preferencias.getString(RENOVACION, null)?.let(cifrador::descifrar),
        ).also { cache = it }
    }

    override val acceso: String? get() = leer().first
    override val renovacion: String? get() = leer().second

    override fun guardar(acceso: String, renovacion: String) {
        synchronized(this) {
            cache = Pair(acceso, renovacion)
            preferencias.edit {
                putString(ACCESO, cifrador.cifrar(acceso))
                putString(RENOVACION, cifrador.cifrar(renovacion))
            }
        }
    }

    override fun limpiar() {
        synchronized(this) {
            cache = Pair(null, null)
            preferencias.edit { clear() }
        }
    }

    companion object {
        /** Nombre del archivo, para excluirlo de las copias de seguridad. */
        const val ARCHIVO = "sesion_cifrada"
        private const val ALIAS = "pikafit_sesion"
        private const val ACCESO = "acceso"
        private const val RENOVACION = "renovacion"
    }
}
