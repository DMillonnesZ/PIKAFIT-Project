package com.pikafit.movil.core.dominio.modelo

/** Pase de un solo uso que el lector de la sede lee para registrar la asistencia. */
data class Pase(
    val qr: String,
    /** Milisegundos epoch en que vence: al llegar, se pide otro. */
    val expiraEnMs: Long,
)
