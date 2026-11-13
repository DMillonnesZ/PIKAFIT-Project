package com.pikafit.usuario.maquina.domain;

import java.util.Collection;
import java.util.List;
import org.bson.types.ObjectId;
import org.springframework.data.repository.Repository;

/** Solo lectura. Una opción desactivada en el panel conserva su nombre en las máquinas que ya la tienen. */
public interface OpcionMaquinaRepository extends Repository<OpcionMaquina, ObjectId> {

    List<OpcionMaquina> findByIdIn(Collection<ObjectId> ids);
}
