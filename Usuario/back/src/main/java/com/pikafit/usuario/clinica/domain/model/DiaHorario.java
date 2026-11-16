package com.pikafit.usuario.clinica.domain.model;

/** Un día del horario de la clínica, como lo guarda el panel: {"dia": "lunes", "abierto": true, "apertura": "08:00", "cierre": "18:00"}. */
public record DiaHorario(String dia, boolean abierto, String apertura, String cierre) {
}
