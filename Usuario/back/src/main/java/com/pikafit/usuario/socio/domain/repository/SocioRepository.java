package com.pikafit.usuario.socio.domain.repository;

import com.pikafit.usuario.socio.domain.model.Socio;
import java.time.Instant;
import java.util.Optional;

/** Puerto: lo que el dominio necesita de los socios, sin saber dónde están guardados. */
public interface SocioRepository {

    Optional<Socio> porId(String id);

    /** El correo se compara en minúsculas, igual que lo guarda el panel. */
    Optional<Socio> porCorreo(String correo);

    /** Lo único que la app modifica del socio. Un valor null deja ese dato como está. */
    void actualizarPerfil(String id, String nombres, String apellidos, String telefono, Instant ahora);
}
