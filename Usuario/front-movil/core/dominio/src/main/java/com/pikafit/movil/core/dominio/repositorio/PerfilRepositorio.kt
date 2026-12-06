package com.pikafit.movil.core.dominio.repositorio

import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.modelo.ArchivoLocal
import com.pikafit.movil.core.dominio.modelo.CambiosPerfil
import com.pikafit.movil.core.dominio.modelo.Perfil

/** Perfil del socio: sus datos, su ficha (la usa la IA), su foto y el cambio de contraseña. */
interface PerfilRepositorio {

    suspend fun obtener(): Resultado<Perfil>

    /** Guarda el formulario completo y devuelve el perfil actualizado (con la edad y el IMC calculados). */
    suspend fun guardar(cambios: CambiosPerfil): Resultado<Perfil>

    suspend fun subirFoto(foto: ArchivoLocal): Resultado<Perfil>

    suspend fun quitarFoto(): Resultado<Perfil>

    /** El back cierra las demás sesiones y abre una nueva para este celular: se guardan sus tokens. */
    suspend fun cambiarContrasena(actual: String, nueva: String): Resultado<Unit>
}
