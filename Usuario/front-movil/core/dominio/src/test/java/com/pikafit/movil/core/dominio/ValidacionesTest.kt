package com.pikafit.movil.core.dominio

import com.pikafit.movil.core.dominio.validacion.Validaciones
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidacionesTest {

    @Test
    fun correoVacioOMalEscrito() {
        assertEquals("Ingresa tu correo electrónico.", Validaciones.correo("  "))
        assertEquals("Ingresa un correo electrónico válido.", Validaciones.correo("ana@gmail"))
        assertNull(Validaciones.correo(" ana@gmail.com "))
    }

    @Test
    fun nuevaContrasenaSegura() {
        assertEquals("La contraseña debe tener al menos 8 caracteres.", Validaciones.nuevaContrasena("abc"))
        assertEquals("La contraseña no puede tener solo números.", Validaciones.nuevaContrasena("12345678"))
        assertNull(Validaciones.nuevaContrasena("Gimnasio-2026"))
    }

    @Test
    fun codigoDeSeisDigitos() {
        assertEquals("El código tiene 6 dígitos.", Validaciones.codigo("12a456"))
        assertNull(Validaciones.codigo("123456"))
    }
}
