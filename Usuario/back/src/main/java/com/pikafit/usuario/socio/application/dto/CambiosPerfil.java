package com.pikafit.usuario.socio.application.dto;

import java.time.LocalDate;

/** Lo que el socio puede cambiar de su perfil: su teléfono y su ficha. Un dato null o vacío se quita. */
public record CambiosPerfil(String telefono, LocalDate fechaNacimiento, Double pesoKg, Integer alturaCm,
                            String objetivo, String alergias) {
}
