package com.pikafit.usuario.membresia.domain.repository;

import com.pikafit.usuario.membresia.domain.model.Membresia;
import java.util.List;

/** Puerto: el historial de membresías del socio, sin saber dónde está guardado. */
public interface MembresiaRepository {

    /** De la más reciente a la más antigua. */
    List<Membresia> delSocio(String socioId);
}
