package com.pikafit.movil.core.dominio.modelo

/** vigente: hoy está dentro de su membresía. */
data class Membresia(val plan: String?, val vigente: Boolean)

/**
 * Perfil del socio. Nombres, correo, sede y membresía los registra el panel; él cambia su teléfono, su ficha (que la
 * IA usa para cuidarlo) y su foto. Lo que falta viene en null.
 */
data class Perfil(
    val identificador: String,
    val nombres: String,
    val apellidos: String,
    val correo: String,
    val telefono: String?,
    val sede: String?,
    val membresia: Membresia?,
    /** "2000-05-31". */
    val fechaNacimiento: String?,
    val pesoKg: Double?,
    val alturaCm: Int?,
    /** Índice de masa corporal (lo calcula el back). */
    val imc: Double?,
    val objetivo: Objetivo?,
    val alergias: String?,
    /** La foto como data URL (la sube el socio). */
    val fotoUrl: String?,
)

/** Lo que el socio puede cambiar: se envía el formulario completo (null quita el dato). */
data class CambiosPerfil(
    val telefono: String,
    val fechaNacimiento: String?,
    val pesoKg: Double?,
    val alturaCm: Int?,
    val objetivo: Objetivo?,
    val alergias: String?,
)
