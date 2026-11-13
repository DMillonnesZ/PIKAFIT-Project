package com.pikafit.usuario.maquina.domain;

import java.util.List;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.data.repository.Repository;

/** Solo lectura: la app no modifica las máquinas del panel. */
public interface MaquinaRepository extends Repository<Maquina, ObjectId> {

    List<Maquina> findBySedeIdAndEstadoAndEliminadaFalse(ObjectId sedeId, String estado);

    Optional<Maquina> findByQrToken(String qrToken);
}
