package com.pikafit.usuario.ia.infrastructure.web.mapper;

import com.pikafit.usuario.ia.application.dto.CatalogoDelSocio;
import com.pikafit.usuario.ia.application.dto.EstadoRecomendacion;
import com.pikafit.usuario.ia.application.dto.RutinaDelSocio;
import com.pikafit.usuario.ia.domain.model.Recomendacion;
import com.pikafit.usuario.ia.domain.model.Recomendacion.Motivo;
import com.pikafit.usuario.ia.domain.model.RutinaCatalogo;
import com.pikafit.usuario.ia.infrastructure.web.dto.response.CatalogoResponse;
import com.pikafit.usuario.ia.infrastructure.web.dto.response.RecomendacionResponse;
import com.pikafit.usuario.ia.infrastructure.web.dto.response.RecomendacionResponse.RutinaResponse;
import com.pikafit.usuario.ia.infrastructure.web.dto.response.RutinaDetalleResponse;
import com.pikafit.usuario.ia.infrastructure.web.dto.response.RutinaDetalleResponse.EjercicioResponse;
import com.pikafit.usuario.shared.web.ArchivosPanel;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Component;

/**
 * Convierte el análisis y el catálogo en el JSON de la app: las rutinas que ya no existen en el gimnasio no se muestran.
 */
@Component
public class RecomendacionWebMapper {

    private final ArchivosPanel archivos;

    RecomendacionWebMapper(ArchivosPanel archivos) {
        this.archivos = archivos;
    }

    public RecomendacionResponse respuesta(EstadoRecomendacion estado) {
        Recomendacion analisis = estado.recomendacion();
        if (analisis == null) {
            return new RecomendacionResponse(estado.disponible(), estado.conResultados(), false, null, null, null,
                    null, null, null);
        }
        return new RecomendacionResponse(
                estado.disponible(),
                estado.conResultados(),
                estado.desactualizada(),
                analisis.resumen(),
                analisis.cuidados(),
                analisis.objetivo(),
                RutinaCatalogo.objetivoTexto(analisis.objetivo()),
                analisis.generadaEn().truncatedTo(ChronoUnit.SECONDS).toString(),
                rutinas(analisis.recomendadas(), estado.rutinas(), RutinaDelSocio.RECOMENDADA));
    }

    public CatalogoResponse catalogo(CatalogoDelSocio catalogo) {
        return new CatalogoResponse(catalogo.analizada(), catalogo.rutinas().stream()
                .map(rutina -> rutina(rutina.rutina(), rutina.estado(), rutina.motivo()))
                .toList());
    }

    public RutinaDetalleResponse detalle(RutinaDelSocio delSocio) {
        RutinaCatalogo rutina = delSocio.rutina();
        return new RutinaDetalleResponse(
                rutina.codigo(),
                rutina.nombre(),
                rutina.descripcion().isBlank() ? null : rutina.descripcion(),
                rutina.objetivo(),
                RutinaCatalogo.objetivoTexto(rutina.objetivo()),
                rutina.nivel(),
                RutinaCatalogo.nivelTexto(rutina.nivel()),
                rutina.duracionMinutos(),
                portadaUrl(rutina),
                portadaTipo(rutina),
                delSocio.estado(),
                delSocio.motivo(),
                rutina.ejercicios().stream().map(ejercicio -> new EjercicioResponse(
                        ejercicio.nombre(),
                        ejercicio.maquina().isBlank() ? null : ejercicio.maquina(),
                        archivos.url("maquinas", ejercicio.maquinaFoto()),
                        ejercicio.series(),
                        ejercicio.repeticiones(),
                        ejercicio.descansoSegundos(),
                        archivos.url("rutinas", ejercicio.medio()),
                        ejercicio.medioTipo().isBlank() ? null : ejercicio.medioTipo())).toList());
    }

    private List<RutinaResponse> rutinas(List<Motivo> motivos, Map<String, RutinaCatalogo> catalogo, String estado) {
        return motivos.stream()
                .map(motivo -> {
                    RutinaCatalogo rutina = catalogo.get(motivo.rutina());
                    return rutina == null ? null : rutina(rutina, estado, motivo.motivo());
                })
                .filter(Objects::nonNull)
                .toList();
    }

    /** Su portada o, si no tiene, la del primer ejercicio con foto, GIF o video. */
    private String portadaUrl(RutinaCatalogo rutina) {
        RutinaCatalogo.Ejercicio ejercicio = rutina.portadaDeEjercicio();
        return archivos.url("rutinas", ejercicio == null ? rutina.portada() : ejercicio.medio());
    }

    private static String portadaTipo(RutinaCatalogo rutina) {
        RutinaCatalogo.Ejercicio ejercicio = rutina.portadaDeEjercicio();
        String tipo = ejercicio == null ? rutina.portadaTipo() : ejercicio.medioTipo();
        return tipo.isBlank() ? null : tipo;
    }

    private RutinaResponse rutina(RutinaCatalogo rutina, String estado, String motivo) {
        return new RutinaResponse(
                rutina.codigo(),
                rutina.nombre(),
                rutina.descripcion().isBlank() ? null : rutina.descripcion(),
                rutina.objetivo(),
                RutinaCatalogo.objetivoTexto(rutina.objetivo()),
                rutina.nivel(),
                RutinaCatalogo.nivelTexto(rutina.nivel()),
                rutina.duracionMinutos(),
                rutina.ejercicios().size(),
                portadaUrl(rutina),
                portadaTipo(rutina),
                estado,
                motivo);
    }
}
