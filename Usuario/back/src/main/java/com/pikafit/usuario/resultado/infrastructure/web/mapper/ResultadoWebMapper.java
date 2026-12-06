package com.pikafit.usuario.resultado.infrastructure.web.mapper;

import com.pikafit.usuario.resultado.application.dto.MisResultados;
import com.pikafit.usuario.resultado.domain.service.ReglasArchivo;
import com.pikafit.usuario.resultado.infrastructure.web.dto.response.MisResultadosResponse;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import org.springframework.stereotype.Component;

/** Convierte lo que devuelven los casos de uso en el JSON que recibe la app (y nada más). */
@Component
public class ResultadoWebMapper {

    public MisResultadosResponse respuesta(MisResultados mis) {
        return new MisResultadosResponse(
                mis.estado().situacion().name().toLowerCase(Locale.ROOT),
                mis.estado().vigenteHasta() == null ? null : mis.estado().vigenteHasta().toString(),
                mis.estado().mensaje(),
                mis.maximoArchivos(),
                mis.tamanoMaximoMb(),
                mis.archivos().stream()
                        .map(archivo -> new MisResultadosResponse.ArchivoResponse(archivo.codigo(), archivo.nombre(),
                                archivo.tamanoBytes(), ReglasArchivo.tamanoTexto(archivo.tamanoBytes()),
                                archivo.subidoEn().truncatedTo(ChronoUnit.SECONDS).toString()))
                        .toList());
    }
}
