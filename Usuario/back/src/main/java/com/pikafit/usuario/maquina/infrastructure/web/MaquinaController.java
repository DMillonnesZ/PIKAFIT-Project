package com.pikafit.usuario.maquina.infrastructure.web;

import com.pikafit.usuario.maquina.application.MaquinaService;
import com.pikafit.usuario.maquina.application.MaquinaService.MaquinaVista;
import com.pikafit.usuario.maquina.application.MaquinaService.MaquinasDeLaSede;
import com.pikafit.usuario.maquina.domain.Impacto;
import com.pikafit.usuario.maquina.domain.Maquina;
import com.pikafit.usuario.maquina.domain.OpcionMaquina;
import com.pikafit.usuario.shared.security.SocioAutenticado;
import com.pikafit.usuario.shared.util.Identificadores;
import com.pikafit.usuario.shared.web.ArchivosPanel;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Máquinas", description = "Máquinas operativas de la sede del socio")
@RestController
@RequestMapping("/api/v1/maquinas")
class MaquinaController {

    private final MaquinaService maquinas;
    private final ArchivosPanel archivos;

    MaquinaController(MaquinaService maquinas, ArchivosPanel archivos) {
        this.maquinas = maquinas;
        this.archivos = archivos;
    }

    @Operation(summary = "Máquinas de mi sede", description = "Solo las operativas. Se pueden filtrar por categoría "
            + "o grupo muscular con el identificador que viene en categorias o grupos.")
    @GetMapping
    MaquinasResponse listar(@AuthenticationPrincipal SocioAutenticado socio,
                            @RequestParam(required = false) String categoria,
                            @RequestParam(required = false) String grupo) {
        MaquinasDeLaSede resultado = maquinas.listar(socio.sedeId(), categoria, grupo);
        return new MaquinasResponse(resultado.maquinas().size(), filtros(resultado.categorias()),
                filtros(resultado.grupos()), resultado.maquinas().stream().map(this::respuesta).toList());
    }

    @Operation(summary = "Máquina escaneada", description = "Con el texto del QR (pikafit:maquina:<token>).")
    @GetMapping("/qr")
    MaquinaResponse porQr(@AuthenticationPrincipal SocioAutenticado socio,
                          @Parameter(description = "Texto leído del QR") @RequestParam String codigo) {
        return respuesta(maquinas.porQr(socio.sedeId(), codigo));
    }

    private MaquinaResponse respuesta(MaquinaVista vista) {
        Maquina maquina = vista.maquina();
        Impacto impacto = Impacto.de(maquina.getImpacto());
        return new MaquinaResponse(
                Identificadores.armar(maquina.getCodigo(), maquina.getNombre()),
                maquina.getNombre(),
                maquina.getMarca(),
                vista.categoria() == null ? null : vista.categoria().getNombre(),
                vista.grupos().stream().map(OpcionMaquina::getNombre).toList(),
                new MaquinaResponse.ImpactoResponse(impacto.codigo(), impacto.texto(), impacto.descripcion()),
                archivos.url("maquinas", maquina.getFoto()));
    }

    private static List<MaquinasResponse.FiltroResponse> filtros(List<OpcionMaquina> opciones) {
        return opciones.stream()
                .map(opcion -> new MaquinasResponse.FiltroResponse(MaquinaService.identificador(opcion),
                        opcion.getNombre()))
                .toList();
    }
}
