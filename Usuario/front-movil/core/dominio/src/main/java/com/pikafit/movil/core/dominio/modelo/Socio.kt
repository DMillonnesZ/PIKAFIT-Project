package com.pikafit.movil.core.dominio.modelo

/** El socio conectado y lo que le falta hacer antes de entrar a su espacio ("terminos", "atencion", "resultados"). */
data class Socio(
    val identificador: String,
    val nombres: String,
    val apellidos: String,
    val correo: String,
    val pendientes: List<String>,
) {
    /**
     * Chequeo general completo: sin pendientes (se atendió en una clínica y tiene resultados vigentes). Solo entonces
     * "Continuar" lleva al espacio del socio: es la misma regla con la que el back abre esas rutas.
     */
    val chequeoCompleto: Boolean get() = pendientes.isEmpty()
}
