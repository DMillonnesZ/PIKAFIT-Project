package com.pikafit.usuario.socio.domain.repository;

import com.pikafit.usuario.socio.domain.model.Socio;
import java.time.Instant;
import java.util.Optional;

/** Puerto: lo que el dominio necesita de los socios, sin saber dónde están guardados. */
public interface SocioRepository {

    Optional<Socio> porId(String id);

    /** El correo se compara en minúsculas, igual que lo guarda el panel. */
    Optional<Socio> porCorreo(String correo);

    /** Lo único que la app modifica del socio: su teléfono. */
    void actualizarTelefono(String id, String telefono, Instant ahora);
}
