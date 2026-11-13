package com.pikafit.usuario.membresia.domain;

import java.util.List;
import org.bson.types.ObjectId;
import org.springframework.data.repository.Repository;

/** Solo lectura: no hereda save ni delete, así la app no puede modificar las membresías del panel. */
public interface MembresiaRepository extends Repository<Membresia, ObjectId> {

    List<Membresia> findBySocioIdOrderByFechaInicioDesc(ObjectId socioId);
}
