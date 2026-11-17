package com.pikafit.usuario.cuenta.domain.repository;

import com.pikafit.usuario.cuenta.domain.model.IntentosAcceso;
import java.util.Optional;

/** Puerto: los fallos de inicio de sesión por correo + IP y por correo en todas las IP. */
public interface IntentosAccesoRepository {

    Optional<IntentosAcceso> buscar(String correo, String ip);

    /** Crea o reemplaza el registro de ese correo + IP. */
    void guardar(IntentosAcceso intentos);

    /** Borra los fallos y bloqueos del correo en todas las IP (inicio correcto o contraseña nueva). */
    void borrarDelCorreo(String correo);
}
