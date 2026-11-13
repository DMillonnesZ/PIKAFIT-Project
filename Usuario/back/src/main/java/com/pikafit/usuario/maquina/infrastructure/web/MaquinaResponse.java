package com.pikafit.usuario.maquina.infrastructure.web;

import java.util.List;

/** Una máquina operativa de la sede del socio. */
record MaquinaResponse(
        String identificador,
        String nombre,
        String marca,
        String categoria,
        List<String> grupos,
        ImpactoResponse impacto,
        String fotoUrl) {

    /** codigo: bajo, moderado o alto; texto y descripción listos para mostrar. */
    record ImpactoResponse(String codigo, String texto, String descripcion) {
    }
}
