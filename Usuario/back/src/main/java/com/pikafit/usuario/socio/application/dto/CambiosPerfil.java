package com.pikafit.usuario.socio.application.dto;

/** Lo que el socio quiere cambiar; null en un campo significa "no se toca". */
public record CambiosPerfil(String nombres, String apellidos, String telefono) {
}
