package com.pikafit.usuario.membresia.application;

import com.pikafit.usuario.membresia.api.EstadoMembresia;
import com.pikafit.usuario.membresia.api.MembresiaActual;
import com.pikafit.usuario.membresia.api.MembresiaConsulta;
import com.pikafit.usuario.membresia.domain.Membresia;
import com.pikafit.usuario.membresia.domain.MembresiaRepository;
import com.pikafit.usuario.parametro.api.Parametro;
import com.pikafit.usuario.parametro.api.ParametroConsulta;
import com.pikafit.usuario.shared.util.FechasPanel;
import com.pikafit.usuario.socio.api.PlanDelSocio;
import com.pikafit.usuario.socio.api.SocioConsulta;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Service;

/** La membresía actual (del documento del socio) y su historial (colección "membresias"). */
@Service
public class MembresiaService implements MembresiaConsulta {

    private static final String RENOVAR = "Acércate a tu sede para renovar tu plan.";

    private final SocioConsulta socios;
    private final MembresiaRepository membresias;
    private final ParametroConsulta parametros;
    private final Clock reloj;

    MembresiaService(SocioConsulta socios, MembresiaRepository membresias, ParametroConsulta parametros,
                     Clock reloj) {
        this.socios = socios;
        this.membresias = membresias;
        this.parametros = parametros;
        this.reloj = reloj;
    }

    @Override
    public Optional<MembresiaActual> actual(String socioId) {
        return socios.plan(socioId).map(this::actual);
    }

    /** Del más reciente al más antiguo. */
    public List<Membresia> historial(String socioId) {
        return ObjectId.isValid(socioId) ? membresias.findBySocioIdOrderByFechaInicioDesc(new ObjectId(socioId))
                : List.of();
    }

    private MembresiaActual actual(PlanDelSocio plan) {
        LocalDate hoy = LocalDate.now(reloj);
        LocalDate inicio = plan.fechaInicio();
        LocalDate fin = plan.fechaFin();
        EstadoMembresia estado = EstadoMembresia.de(inicio, fin, hoy,
                parametros.valor(Parametro.DIAS_AVISO_VENCIMIENTO));
        Integer dias = estado.habilitada() ? (int) ChronoUnit.DAYS.between(hoy, fin) : null;
        String detalle = switch (estado) {
            case POR_INICIAR -> "Inicia el " + FechasPanel.texto(inicio);
            case VENCIDA -> "Venció el " + FechasPanel.texto(fin);
            case POR_VENCER -> dias == 0 ? "Vence hoy" : dias == 1 ? "Vence mañana" : "Vence en " + dias + " días";
            case VIGENTE -> "Vigente hasta el " + FechasPanel.texto(fin);
        };
        String mensaje = switch (estado) {
            case POR_VENCER -> "Tu plan está por vencer. " + RENOVAR;
            case VENCIDA -> "Tu plan venció. " + RENOVAR;
            case POR_INICIAR -> "Tu plan aún no empieza.";
            case VIGENTE -> null;
        };
        return new MembresiaActual(plan.planNombre(), estado, detalle, mensaje, inicio, fin, dias);
    }
}
