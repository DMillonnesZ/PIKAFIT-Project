package com.pikafit.movil.core.dominio.repositorio

import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.modelo.EstadoSesion
import com.pikafit.movil.core.dominio.modelo.Socio
import kotlinx.coroutines.flow.StateFlow

/** La sesión del socio: una sola fuente de verdad que comparten todas las pantallas. */
interface SesionRepositorio {

    val estado: StateFlow<EstadoSesion>

    /** Al abrir la app: recupera la sesión guardada (si la hay) y sus pendientes. */
    suspend fun recuperar()

    suspend fun iniciarSesion(correo: String, contrasena: String): Resultado<Socio>

    /** Con el token que entrega Google (solo cuentas ya activadas). */
    suspend fun iniciarConGoogle(idToken: String): Resultado<Socio>

    /** Último paso de la activación: crea la contraseña, acepta los términos y abre la sesión. */
    suspend fun activar(autorizacion: String, contrasena: String, aceptaTerminos: Boolean): Resultado<Socio>

    /** Vuelve a pedir quién es y sus pendientes (por ejemplo, cuando la clínica registra su atención). */
    suspend fun actualizar(): Resultado<Socio>

    /** Cierra la sesión en este celular; pase lo que pase con el back, borra los tokens. */
    suspend fun cerrarSesion()
}
