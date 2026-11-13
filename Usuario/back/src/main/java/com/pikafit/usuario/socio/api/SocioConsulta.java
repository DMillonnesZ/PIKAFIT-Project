package com.pikafit.usuario.socio.api;

import java.util.Optional;

/** Fachada pública del Socio. */
public interface SocioConsulta {

    Optional<SocioResumen> porId(String id);

    /** El correo se compara en minúsculas, igual que lo guarda el panel. */
    Optional<SocioResumen> porCorreo(String correo);

    /** Plan y fechas de su membresía actual. */
    Optional<PlanDelSocio> plan(String id);
}
