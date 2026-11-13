package com.pikafit.usuario.sede.infrastructure.web;

import com.pikafit.usuario.sede.application.SedeService;
import com.pikafit.usuario.sede.application.SedeService.SedeDelGimnasio;
import com.pikafit.usuario.sede.domain.Sede;
import com.pikafit.usuario.shared.security.SocioAutenticado;
import com.pikafit.usuario.shared.util.Identificadores;
import com.pikafit.usuario.shared.util.MapasGoogle;
import com.pikafit.usuario.shared.web.ArchivosPanel;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Sedes", description = "Locales del gimnasio")
@RestController
@RequestMapping("/api/v1/sedes")
class SedeController {

    private final SedeService sedes;
    private final ArchivosPanel archivos;

    SedeController(SedeService sedes, ArchivosPanel archivos) {
        this.sedes = sedes;
        this.archivos = archivos;
    }

    @Operation(summary = "Sedes del gimnasio", description = "La sede del socio primero (es_mi_sede).")
    @GetMapping
    List<SedeResponse> listar(@AuthenticationPrincipal SocioAutenticado socio) {
        return sedes.listar(socio.sedeId()).stream().map(this::respuesta).toList();
    }

    private SedeResponse respuesta(SedeDelGimnasio item) {
        Sede sede = item.sede();
        return new SedeResponse(
                Identificadores.armar(sede.getCodigo(), sede.getNombre()),
                sede.getNombre(),
                sede.getDescripcion(),
                sede.getDireccion(),
                sede.getDistrito(),
                sede.getProvincia(),
                sede.getDepartamento(),
                sede.getLatitud(),
                sede.getLongitud(),
                sede.getTelefono(),
                sede.getTelefonoSecundario(),
                sede.getCorreo(),
                sede.horarioTexto(),
                item.abiertaAhora(),
                item.esMiSede(),
                archivos.url("sedes", sede.getFoto()),
                MapasGoogle.ruta(sede.getLatitud(), sede.getLongitud(), sede.getDireccion(), sede.getDistrito(),
                        sede.getProvincia()));
    }
}
