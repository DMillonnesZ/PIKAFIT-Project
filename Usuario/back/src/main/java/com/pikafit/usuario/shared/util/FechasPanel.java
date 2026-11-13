package com.pikafit.usuario.shared.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Fechas y horas tal como las guarda el panel en Mongo: un día es la medianoche UTC de ese día y una hora es esa
 * hora del 1 de enero del año 1 en UTC. Se leen sin aplicar zona horaria para no correr el día ni la hora.
 */
public final class FechasPanel {

    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private FechasPanel() {
    }

    public static LocalDate dia(Instant guardado) {
        return guardado == null ? null : LocalDate.ofInstant(guardado, ZoneOffset.UTC);
    }

    public static LocalTime hora(Instant guardado) {
        return guardado == null ? null : LocalTime.ofInstant(guardado, ZoneOffset.UTC);
    }

    /** "25/11/2026", como en el panel. */
    public static String texto(LocalDate dia) {
        return dia == null ? "" : DIA.format(dia);
    }

    /** "06:00". */
    public static String texto(LocalTime hora) {
        return hora == null ? "" : HORA.format(hora);
    }
}
