package com.pikafit.movil.feature.perfil.presentacion

import com.pikafit.movil.core.dominio.error.ErrorDominio
import com.pikafit.movil.core.dominio.modelo.Objetivo
import com.pikafit.movil.core.dominio.modelo.Perfil
import com.pikafit.movil.core.dominio.validacion.Validaciones

/** Botón de guardar: listo, girando mientras guarda y con el check de "Guardado" un momento. */
enum class EstadoGuardado { Listo, Guardando, Guardado }

/** Lo editable del formulario, como texto de los campos. */
data class Formulario(
    val telefono: String = "",
    /** "2000-05-31" o vacío. */
    val fechaNacimiento: String = "",
    val pesoKg: String = "",
    val alturaCm: String = "",
    val objetivo: Objetivo? = null,
    val alergias: String = "",
) {
    companion object {
        fun de(perfil: Perfil) = Formulario(
            telefono = soloNueveDigitos(perfil.telefono.orEmpty()),
            fechaNacimiento = perfil.fechaNacimiento.orEmpty(),
            pesoKg = perfil.pesoKg?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }.orEmpty(),
            alturaCm = perfil.alturaCm?.toString().orEmpty(),
            objetivo = perfil.objetivo,
            alergias = perfil.alergias.orEmpty(),
        )

        /** "+51 987-654 321" → "987654321": el +51 va fijo al lado y no se aceptan letras. */
        fun soloNueveDigitos(texto: String): String = texto.trim().removePrefix("+51").filter { it.isDigit() }.take(9)

        /** Peso mientras escribe: solo números y un decimal ("64,5" → "64.5"), hasta 3 cifras enteras. */
        fun soloPeso(texto: String): String {
            val partes = texto.replace(',', '.').filter { it.isDigit() || it == '.' }.split('.')
            val cifras = partes.first().take(3)
            return if (partes.size > 1) "$cifras.${partes.drop(1).joinToString("").take(1)}" else cifras
        }

        fun soloAltura(texto: String): String = texto.filter { it.isDigit() }.take(3)
    }
}

/** Contraseña: el formulario que se abre con "Cambiar". */
data class FormularioContrasena(
    val abierto: Boolean = false,
    val actual: String = "",
    val nueva: String = "",
    val confirmacion: String = "",
    val intentado: Boolean = false,
    val errorBack: ErrorDominio? = null,
    val guardado: EstadoGuardado = EstadoGuardado.Listo,
) {
    val errorActual: String? get() = (if (intentado) Validaciones.contrasena(actual) else null) ?: errorBack?.errorDe("actual")
    val errorNueva: String?
        get() = (if (intentado) Validaciones.nuevaContrasena(nueva) else null) ?: errorBack?.errores?.get("nueva")?.joinToString(" ")
    val errorConfirmacion: String? get() = if (intentado) Validaciones.confirmacion(confirmacion, nueva) else null
    val errorGeneral: String?
        get() = errorBack?.takeIf { it.errorDe("actual") == null && it.errorDe("nueva") == null }?.mensaje
}

data class PerfilEstado(
    val perfil: Perfil? = null,
    val error: String? = null,
    val formulario: Formulario = Formulario(),
    val intentado: Boolean = false,
    val errorBack: ErrorDominio? = null,
    val guardado: EstadoGuardado = EstadoGuardado.Listo,
    val subiendoFoto: Boolean = false,
    val errorFoto: String? = null,
    /** El check sobre la foto recién subida. */
    val fotoLista: Boolean = false,
    val contrasena: FormularioContrasena = FormularioContrasena(),
) {
    /** Lo que se revisa antes de enviar (el back revisa lo mismo y más). */
    val revision: Map<String, String>
        get() {
            if (!intentado) return emptyMap()
            val errores = mutableMapOf<String, String>()
            Validaciones.telefono(formulario.telefono)?.let { errores[TELEFONO] = it }
            val peso = formulario.pesoKg.toDoubleOrNull()
            if (formulario.pesoKg.isNotEmpty() && (peso == null || peso < PESO_MINIMO || peso > PESO_MAXIMO)) {
                errores[PESO] = "Ingresa tu peso en kilos (entre 25 y 300)."
            }
            val altura = formulario.alturaCm.toIntOrNull()
            if (formulario.alturaCm.isNotEmpty() && (altura == null || altura < ALTURA_MINIMA || altura > ALTURA_MAXIMA)) {
                errores[ALTURA] = "Ingresa tu altura en centímetros (entre 100 y 250)."
            }
            return errores
        }

    fun errorDe(campo: String): String? = revision[campo] ?: errorBack?.errorDe(campo)

    val cambiado: Boolean get() = perfil != null && formulario != Formulario.de(perfil)

    /** El mensaje del back que no es de un campo. */
    val errorGeneral: String? get() = errorBack?.takeIf { it.errores.isEmpty() }?.mensaje

    companion object {
        const val TELEFONO = "telefono"
        const val FECHA = "fecha_nacimiento"
        const val PESO = "peso_kg"
        const val ALTURA = "altura_cm"
        const val OBJETIVO = "objetivo"
        const val ALERGIAS = "alergias"
        private const val PESO_MINIMO = 25.0
        private const val PESO_MAXIMO = 300.0
        private const val ALTURA_MINIMA = 100
        private const val ALTURA_MAXIMA = 250
    }
}
