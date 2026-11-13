package com.pikafit.usuario.sede.application;

import com.pikafit.usuario.sede.domain.Sede;
import com.pikafit.usuario.sede.domain.SedeRepository;
import java.text.Collator;
import java.time.Clock;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

/** Las sedes del gimnasio para el socio: la suya primero y luego el resto por nombre. */
@Service
public class SedeService {

    private static final Collator ORDEN_ALFABETICO = Collator.getInstance(Locale.forLanguageTag("es-PE"));

    private final SedeRepository sedes;
    private final Clock reloj;

    SedeService(SedeRepository sedes, Clock reloj) {
        this.sedes = sedes;
        this.reloj = reloj;
    }

    public List<SedeDelGimnasio> listar(String miSedeId) {
        LocalTime ahora = LocalTime.now(reloj);
        return sedes.findByActivaTrueAndEliminadaFalse().stream()
                .map(sede -> new SedeDelGimnasio(sede, sede.getId().toHexString().equals(miSedeId),
                        sede.abiertaA(ahora)))
                .sorted(Comparator.comparing((SedeDelGimnasio sede) -> !sede.esMiSede())
                        .thenComparing(sede -> sede.sede().getNombre(), ORDEN_ALFABETICO))
                .toList();
    }

    public record SedeDelGimnasio(Sede sede, boolean esMiSede, boolean abiertaAhora) {
    }
}
