package com.pikafit.usuario.sede.api;

/** Para el inicio de la app: la sede del socio, su horario ("06:00 – 22:00") y si está abierta ahora. */
public record HorarioSede(String nombre, String horario, boolean abiertaAhora) {
}
