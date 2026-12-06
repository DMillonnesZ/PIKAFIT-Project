package com.pikafit.usuario.ia.application.service;

import com.pikafit.usuario.ia.application.dto.CatalogoDelSocio;
import com.pikafit.usuario.ia.application.dto.RutinaDelSocio;
import com.pikafit.usuario.ia.domain.model.Recomendacion;
import com.pikafit.usuario.ia.domain.model.RutinaCatalogo;
import com.pikafit.usuario.ia.domain.repository.CatalogoRutinas;
import com.pikafit.usuario.ia.domain.repository.RecomendacionRepository;
import com.pikafit.usuario.ia.domain.service.GarantiaRecomendadas;
import java.util.List;
import com.pikafit.usuario.shared.exception.NoEncontradoException;
import org.springframework.stereotype.Service;

/**
 * Las rutinas que el panel publica para todo el gimnasio, con las que recomienda su último análisis con IA. Las que la
 * IA restringe (podrían afectar su salud) no se le muestran.
 */
@Service
public class CatalogoService {

    static final String NO_EXISTE = "Esta rutina ya no está en el catálogo del gimnasio.";
    static final String NO_PARA_TI = "Esta rutina no es para ti por ahora: podría afectar tu salud.";

    private final CatalogoRutinas catalogo;
    private final RecomendacionRepository recomendaciones;

    CatalogoService(CatalogoRutinas catalogo, RecomendacionRepository recomendaciones) {
        this.catalogo = catalogo;
        this.recomendaciones = recomendaciones;
    }

    public CatalogoDelSocio catalogo(String socioId) {
        List<RutinaCatalogo> publicadas = catalogo.publicadas();
        Recomendacion analisis = analisis(socioId, publicadas);
        return new CatalogoDelSocio(analisis != null, publicadas.stream()
                .map(rutina -> RutinaDelSocio.de(rutina, analisis))
                .filter(rutina -> !rutina.restringida())
                .toList());
    }

    /**
     * Una rutina del gimnasio con sus ejercicios; si se eliminó, no existe para él, y si la IA la restringe tampoco se
     * abre.
     */
    public RutinaDelSocio rutina(String socioId, String codigo) {
        List<RutinaCatalogo> publicadas = catalogo.publicadas();
        Recomendacion analisis = analisis(socioId, publicadas);
        RutinaDelSocio rutina = publicadas.stream()
                .filter(candidata -> candidata.codigo().equals(codigo))
                .findFirst()
                .map(candidata -> RutinaDelSocio.de(candidata, analisis))
                .orElseThrow(() -> new NoEncontradoException(NO_EXISTE));
        if (rutina.restringida()) {
            throw new NoEncontradoException(NO_PARA_TI);
        }
        return rutina;
    }

    /** Su último análisis, siempre con rutinas recomendadas si el gimnasio tiene rutinas. */
    private Recomendacion analisis(String socioId, List<RutinaCatalogo> publicadas) {
        return GarantiaRecomendadas.completar(recomendaciones.delSocio(socioId).orElse(null), publicadas);
    }
}
