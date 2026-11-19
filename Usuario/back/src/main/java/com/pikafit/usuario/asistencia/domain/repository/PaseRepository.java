package com.pikafit.usuario.asistencia.domain.repository;

import com.pikafit.usuario.asistencia.domain.model.PaseSocio;

/** Puerto: los pases del socio. */
public interface PaseRepository {

    /** Guarda el pase nuevo y anula los anteriores del socio que aún no se usaron: solo vale el último. */
    void reemplazar(PaseSocio pase);
}
