package com.pikafit.movil.feature.comunicados.presentacion

import com.pikafit.movil.core.dominio.modelo.Comunicado
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Los comunicados de un día ("Hoy", "Ayer" o "Lunes, 30 de noviembre"). */
data class GrupoDia(val dia: String, val comunicados: List<Comunicado>)

private val ZONA: ZoneId = ZoneId.of("America/Lima")
private val ESPANOL: Locale = Locale.Builder().setLanguage("es").setRegion("PE").build()
private val DIA: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", ESPANOL)
private val HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", ESPANOL)

/** Publicado hace menos que esto: lleva la marca "Nuevo". */
private const val NUEVO_MS = 24 * 60 * 60 * 1000L

/** Agrupa por el día en que se publicaron, en el mismo orden (del más nuevo al más antiguo). */
fun agruparPorDia(comunicados: List<Comunicado>, ahoraMs: Long): List<GrupoDia> {
    val hoy = Instant.ofEpochMilli(ahoraMs).atZone(ZONA).toLocalDate()
    val grupos = mutableListOf<GrupoDia>()
    comunicados.forEach { comunicado ->
        val dia = comunicado.publicadoEnMs?.let { nombreDelDia(Instant.ofEpochMilli(it).atZone(ZONA).toLocalDate(), hoy) }
            ?: comunicado.fechaTexto
        val ultimo = grupos.lastOrNull()
        if (ultimo?.dia == dia) {
            grupos[grupos.lastIndex] = ultimo.copy(comunicados = ultimo.comunicados + comunicado)
        } else {
            grupos += GrupoDia(dia, listOf(comunicado))
        }
    }
    return grupos
}

private fun nombreDelDia(fecha: LocalDate, hoy: LocalDate): String = when (ChronoUnit.DAYS.between(fecha, hoy)) {
    0L -> "Hoy"
    1L -> "Ayer"
    else -> DIA.format(fecha).replaceFirstChar { it.uppercase() }
}

/** "3:45 p. m.", en la hora de Perú. */
fun horaDe(publicadoEnMs: Long): String = HORA.format(Instant.ofEpochMilli(publicadoEnMs).atZone(ZONA))

fun esNuevo(comunicado: Comunicado, ahoraMs: Long): Boolean =
    comunicado.publicadoEnMs?.let { ahoraMs - it < NUEVO_MS } == true
