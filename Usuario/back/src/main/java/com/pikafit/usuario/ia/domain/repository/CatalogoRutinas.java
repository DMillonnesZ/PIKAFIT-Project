package com.pikafit.usuario.ia.domain.repository;

import com.pikafit.usuario.ia.domain.model.RutinaCatalogo;
import java.util.List;

/** Puerto: las rutinas publicadas de una sede (las sube el panel), de la más nueva a la más antigua. */
public interface CatalogoRutinas {

    List<RutinaCatalogo> deLaSede(String sedeId);
}
