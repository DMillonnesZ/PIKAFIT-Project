package com.pikafit.usuario.clinica.application.port;

import com.pikafit.usuario.clinica.domain.model.Coordenadas;
import com.pikafit.usuario.clinica.domain.model.ModoViaje;
import com.pikafit.usuario.clinica.domain.model.Ruta;
import java.util.Optional;

/** Puerto hacia el servicio que calcula rutas por calles (en auto y a pie). */
public interface ProveedorRutas {

    /** Vacío si el servicio no responde, no encuentra una ruta o no calcula ese modo. Nunca lanza errores. */
    Optional<Ruta> calcular(ModoViaje modo, Coordenadas origen, Coordenadas destino);
}
