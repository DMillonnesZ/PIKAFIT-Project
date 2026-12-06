package com.pikafit.usuario.maquina.infrastructure.web.dto.response;

import java.util.List;

/** Una máquina operativa de la sede del socio. */
public record MaquinaResponse(
        String identificador,
        String nombre,
        String marca,
        String categoria,
        List<String> grupos,
        ImpactoResponse impacto,
        String fotoUrl) {

    /** codigo: bajo, moderado o alto; texto y descripción listos para mostrar. */
    public record ImpactoResponse(String codigo, String texto, String descripcion) {
    }
}
