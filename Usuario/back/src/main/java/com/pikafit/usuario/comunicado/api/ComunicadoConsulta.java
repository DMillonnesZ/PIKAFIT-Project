package com.pikafit.usuario.comunicado.api;

import java.util.List;

/** Fachada pública de Comunicados. */
public interface ComunicadoConsulta {

    /** Los más recientes que ve el socio de esa sede. foto es el nombre del archivo (sin URL). */
    List<ComunicadoResumen> recientes(String sedeId, int cantidad);
}
