package com.pikafit.movil.core.dominio.validacion

/**
 * Validaciones de los campos, con los mismos textos que la web y el back. Cada función devuelve el mensaje que se
 * muestra en rojo debajo del campo, o null si está bien. Lo que solo sabe el back (contraseña común o parecida a sus
 * datos) llega en su respuesta y se muestra en el mismo lugar.
 */
object Validaciones {

    private val FORMATO_CORREO = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    private val SOLO_NUMEROS = Regex("^\\d+$")
    private val CODIGO = Regex("^\\d{6}$")
    private val TELEFONO = Regex("^\\d{9}$")

    const val LARGO_CODIGO = 6
    const val MINIMO_CONTRASENA = 8

    fun correo(correo: String): String? {
        val limpio = correo.trim()
        return when {
            limpio.isEmpty() -> "Ingresa tu correo electrónico."
            !FORMATO_CORREO.matches(limpio) -> "Ingresa un correo electrónico válido."
            else -> null
        }
    }

    fun contrasena(contrasena: String): String? =
        if (contrasena.isEmpty()) "Ingresa tu contraseña." else null

    fun nuevaContrasena(contrasena: String): String? = when {
        contrasena.isEmpty() -> "Ingresa la nueva contraseña."
        contrasena.length < MINIMO_CONTRASENA -> "La contraseña debe tener al menos 8 caracteres."
        SOLO_NUMEROS.matches(contrasena) -> "La contraseña no puede tener solo números."
        else -> null
    }

    fun confirmacion(confirmacion: String, contrasena: String): String? = when {
        confirmacion.isEmpty() -> "Confirma la nueva contraseña."
        confirmacion != contrasena -> "Las contraseñas no coinciden."
        else -> null
    }

    /** Vacío está bien (lo exige el back al guardar); si lo escribe, 9 dígitos sin el +51. */
    fun telefono(telefono: String): String? {
        val limpio = telefono.replace(Regex("[\\s\\-()]"), "").removePrefix("+51")
        return if (limpio.isNotEmpty() && !TELEFONO.matches(limpio)) "El teléfono debe tener 9 dígitos." else null
    }

    fun codigo(codigo: String): String? = when {
        codigo.isEmpty() -> "Ingresa el código que recibiste por correo."
        !CODIGO.matches(codigo) -> "El código tiene 6 dígitos."
        else -> null
    }
}
