package com.pikafit.usuario.membresia.infrastructure.web.mapper;

import com.pikafit.usuario.membresia.api.MembresiaActual;
import com.pikafit.usuario.membresia.domain.model.Membresia;
import com.pikafit.usuario.membresia.infrastructure.web.dto.response.MembresiaResponse;
import com.pikafit.usuario.plan.api.TextosPlan;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

/** Convierte lo que devuelven los casos de uso en el JSON que recibe la app (y nada más). */
@Component
public class MembresiaWebMapper {

    public MembresiaResponse respuesta(MembresiaActual actual, List<Membresia> historial) {
        return new MembresiaResponse(
                new MembresiaResponse.ActualResponse(actual.plan(), actual.estado().name().toLowerCase(Locale.ROOT),
                        actual.estado().texto(), actual.detalle(), actual.mensaje(), iso(actual.fechaInicio()),
                        iso(actual.fechaFin()), actual.diasRestantes()),
                historial.stream().map(MembresiaWebMapper::historial).toList());
    }

    private static MembresiaResponse.HistorialResponse historial(Membresia membresia) {
        return new MembresiaResponse.HistorialResponse(
                membresia.getPlanNombre(),
                membresia.tipoTexto(),
                TextosPlan.duracion(membresia.getDuracion(), membresia.getUnidadDuracion()),
                TextosPlan.soles(membresia.getPrecio()),
                iso(membresia.getFechaInicio()),
                iso(membresia.getFechaFin()));
    }

    private static String iso(LocalDate dia) {
        return dia == null ? null : dia.toString();
    }
}
