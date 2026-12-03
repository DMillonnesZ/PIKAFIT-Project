package com.pikafit.movil.core.plataforma.google

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.pikafit.movil.core.ui.plataforma.EleccionGoogle
import com.pikafit.movil.core.ui.plataforma.SelectorCuentaGoogle
import javax.inject.Inject

/**
 * "Continuar con Google" con Credential Manager. El token que entrega Google lo verifica el back (mismo ID de cliente
 * web que GOOGLE_CLIENT_IDS); la app nunca lo guarda.
 */
internal class SelectorGoogleCredenciales @Inject constructor(configuracion: ConfiguracionGoogle) : SelectorCuentaGoogle {

    private val idClienteWeb = configuracion.idClienteWeb

    override val disponible: Boolean get() = idClienteWeb.isNotBlank()

    override suspend fun elegir(contexto: Context): EleccionGoogle {
        val peticion = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(idClienteWeb).build())
            .build()
        return try {
            val credencial = CredentialManager.create(contexto).getCredential(contexto, peticion).credential
            if (credencial is CustomCredential &&
                credencial.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val google = GoogleIdTokenCredential.createFrom(credencial.data)
                EleccionGoogle.Elegida(idToken = google.idToken, correo = google.id)
            } else {
                EleccionGoogle.Fallida(NO_SE_PUDO)
            }
        } catch (cancelada: GetCredentialCancellationException) {
            EleccionGoogle.Cancelada
        } catch (error: GetCredentialException) {
            EleccionGoogle.Fallida(NO_SE_PUDO)
        } catch (error: GoogleIdTokenParsingException) {
            EleccionGoogle.Fallida(NO_SE_PUDO)
        }
    }

    private companion object {
        const val NO_SE_PUDO = "No se pudo iniciar con Google. Inténtalo de nuevo o usa tu correo y contraseña."
    }
}
