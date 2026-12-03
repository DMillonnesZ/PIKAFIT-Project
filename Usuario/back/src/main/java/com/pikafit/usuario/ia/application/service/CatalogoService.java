package com.pikafit.usuario.ia.application.service;

import com.pikafit.usuario.ia.application.dto.CatalogoDelSocio;
import com.pikafit.usuario.ia.application.dto.RutinaDelSocio;
import com.pikafit.usuario.ia.domain.model.Recomendacion;
import com.pikafit.usuario.ia.domain.repository.CatalogoRutinas;
import com.pikafit.usuario.ia.domain.repository.RecomendacionRepository;
import com.pikafit.usuario.shared.exception.NoEncontradoException;
import org.springframework.stereotype.Service;

/**
 * Las rutinas que el panel publica para la sede del socio, con las que recomienda su último análisis con IA. Las que la
 * IA restringe (podrían afectar su salud) no se le muestran.
 */
@Service
public class CatalogoService {

    static final String NO_EXISTE = "Esta rutina ya no está en el catálogo de tu sede.";
    static final String NO_PARA_TI = "Esta rutina no es para ti por ahora: podría afectar tu salud.";

    private final CatalogoRutinas catalogo;
    private final RecomendacionRepository recomendaciones;

    CatalogoService(CatalogoRutinas catalogo, RecomendacionRepository recomendaciones) {
        this.catalogo = catalogo;
        this.recomendaciones = recomendaciones;
    }

    public CatalogoDelSocio catalogo(String socioId, String sedeId) {
        Recomendacion analisis = recomendaciones.delSocio(socioId).orElse(null);
        return new CatalogoDelSocio(analisis != null, catalogo.deLaSede(sedeId).stream()
                .map(rutina -> RutinaDelSocio.de(rutina, analisis))
                .filter(rutina -> !rutina.restringida())
                .toList());
    }

    /**
     * Una rutina de su sede con sus ejercicios; si es de otra sede o se eliminó, no existe para él, y si la IA la
     * restringe tampoco se abre.
     */
    public RutinaDelSocio rutina(String socioId, String sedeId, String codigo) {
        Recomendacion analisis = recomendaciones.delSocio(socioId).orElse(null);
        RutinaDelSocio rutina = catalogo.deLaSede(sedeId).stream()
                .filter(candidata -> candidata.codigo().equals(codigo))
                .findFirst()
                .map(candidata -> RutinaDelSocio.de(candidata, analisis))
                .orElseThrow(() -> new NoEncontradoException(NO_EXISTE));
        if (rutina.restringida()) {
            throw new NoEncontradoException(NO_PARA_TI);
        }
        return rutina;
    }
}
