package com.pikafit.movil.core.dominio.modelo

/** Comunicado con "Avisar al celular": se muestra como notificación del sistema en el canal de su tipo. */
data class Aviso(
    val identificador: String,
    val titulo: String,
    val mensaje: String,
    val tipo: String,
    val tipoTexto: String,
)
