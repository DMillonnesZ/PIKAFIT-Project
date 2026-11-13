package com.pikafit.usuario.membresia.infrastructure.web;

import com.pikafit.usuario.membresia.api.MembresiaActual;
import com.pikafit.usuario.membresia.application.MembresiaService;
import com.pikafit.usuario.membresia.domain.Membresia;
import com.pikafit.usuario.plan.api.TextosPlan;
import com.pikafit.usuario.shared.exception.NoEncontradoException;
import com.pikafit.usuario.shared.security.SocioAutenticado;
import com.pikafit.usuario.shared.util.FechasPanel;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.Locale;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Membresía", description = "Plan actual del socio y su historial")
@RestController
@RequestMapping("/api/v1/membresia")
class MembresiaController {

    private final MembresiaService membresias;

    MembresiaController(MembresiaService membresias) {
        this.membresias = membresias;
    }

    @Operation(summary = "Mi membresía", description = "Estado del plan actual y los planes que tomó antes.")
    @GetMapping
    MembresiaResponse ver(@AuthenticationPrincipal SocioAutenticado socio) {
        MembresiaActual actual = membresias.actual(socio.socioId())
                .orElseThrow(() -> new NoEncontradoException("No encontramos tu membresía."));
        return new MembresiaResponse(
                new MembresiaResponse.ActualResponse(actual.plan(), actual.estado().name().toLowerCase(Locale.ROOT),
                        actual.estado().texto(), actual.detalle(), actual.mensaje(), iso(actual.fechaInicio()),
                        iso(actual.fechaFin()), actual.diasRestantes()),
                membresias.historial(socio.socioId()).stream().map(MembresiaController::historial).toList());
    }

    private static MembresiaResponse.HistorialResponse historial(Membresia membresia) {
        return new MembresiaResponse.HistorialResponse(
                membresia.getPlanNombre(),
                membresia.tipoTexto(),
                TextosPlan.duracion(membresia.getDuracion(), membresia.getUnidadDuracion()),
                TextosPlan.soles(membresia.getPrecio()),
                iso(FechasPanel.dia(membresia.getFechaInicio())),
                iso(FechasPanel.dia(membresia.getFechaFin())));
    }

    private static String iso(LocalDate dia) {
        return dia == null ? null : dia.toString();
    }
}
