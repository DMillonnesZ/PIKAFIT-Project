package com.pikafit.usuario.maquina.domain.repository;

import com.pikafit.usuario.maquina.domain.model.Maquina;
import java.util.List;
import java.util.Optional;

/** Puerto: lo que el dominio necesita leer de las máquinas, sin saber dónde están guardadas. */
public interface MaquinaRepository {

    /** Las operativas y no eliminadas de esa sede. */
    List<Maquina> operativasDeSede(String sedeId);

    /** La máquina con ese token de QR (puede estar eliminada o en otra sede: lo decide el servicio). */
    Optional<Maquina> porQr(String token);
}
