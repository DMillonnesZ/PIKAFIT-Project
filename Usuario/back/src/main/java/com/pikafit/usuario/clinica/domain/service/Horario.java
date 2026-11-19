package com.pikafit.usuario.clinica.domain.service;

import com.pikafit.usuario.clinica.domain.model.DiaHorario;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Textos y reglas del horario de atención, iguales a clinicas/horarios.py del panel. */
public final class Horario {

    public static final Map<String, String> NOMBRES = Map.of(
            "lunes", "Lunes", "martes", "Martes", "miercoles", "Miércoles", "jueves", "Jueves",
            "viernes", "Viernes", "sabado", "Sábado", "domingo", "Domingo");
    private static final Map<String, String> CORTOS = Map.of(
            "lunes", "Lun", "martes", "Mar", "miercoles", "Mié", "jueves", "Jue",
            "viernes", "Vie", "sabado", "Sáb", "domingo", "Dom");
    private static final List<String> DIAS =
            List.of("lunes", "martes", "miercoles", "jueves", "viernes", "sabado", "domingo");

    private Horario() {
    }

    /** Días seguidos con el mismo horario en un tramo: "Lun – Vie 08:00–18:00 · Sáb 08:00–13:00". */
    public static String resumen(List<DiaHorario> horario) {
        List<String[]> tramos = new ArrayList<>();  // [primer día, último día, horas]; null = día cerrado
        for (DiaHorario dia : horario) {
            if (!dia.abierto()) {
                tramos.add(null);
                continue;
            }
            String horas = dia.apertura() + "–" + dia.cierre();
            String[] ultimo = tramos.isEmpty() ? null : tramos.getLast();
            if (ultimo != null && ultimo[2].equals(horas)) {
                ultimo[1] = dia.dia();
            } else {
                tramos.add(new String[] {dia.dia(), dia.dia(), horas});
            }
        }
        List<String> partes = new ArrayList<>();
        for (String[] tramo : tramos) {
            if (tramo == null) {
                continue;
            }
            String dias = tramo[0].equals(tramo[1]) ? CORTOS.get(tramo[0])
                    : CORTOS.get(tramo[0]) + " – " + CORTOS.get(tramo[1]);
            partes.add(dias + " " + tramo[2]);
        }
        return partes.isEmpty() ? "Sin horario" : String.join(" · ", partes);
    }

    /** Si la clínica atiende en ese momento (hora de Lima). Un horario mal guardado cuenta como cerrado. */
    public static boolean abierta(List<DiaHorario> horario, LocalDateTime momento) {
        String hoy = DIAS.get(momento.getDayOfWeek().getValue() - DayOfWeek.MONDAY.getValue());
        LocalTime hora = momento.toLocalTime();
        return horario.stream()
                .filter(dia -> dia.abierto() && hoy.equals(dia.dia()))
                .anyMatch(dia -> {
                    try {
                        return !hora.isBefore(LocalTime.parse(dia.apertura()))
                                && hora.isBefore(LocalTime.parse(dia.cierre()));
                    } catch (DateTimeParseException | NullPointerException error) {
                        return false;
                    }
                });
    }
}
