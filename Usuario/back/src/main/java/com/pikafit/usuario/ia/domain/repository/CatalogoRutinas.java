package com.pikafit.usuario.ia.domain.repository;

import com.pikafit.usuario.ia.domain.model.RutinaCatalogo;
import java.util.List;

/**
 * Puerto: las rutinas publicadas del gimnasio (las sube el panel), de la más nueva a la más antigua. El catálogo es
 * de todo el gimnasio: cualquier socio entrena con cualquiera de ellas, sea cual sea su sede.
 */
public interface CatalogoRutinas {

    List<RutinaCatalogo> publicadas();
}
