package com.pikafit.usuario.socio.api;

/** Datos del socio que necesitan otros módulos (la cuenta, la asistencia, la salud). */
public record SocioResumen(String id, String identificador, String correo, String nombres, String apellidos,
                           boolean activo, String sedeId) {
}
