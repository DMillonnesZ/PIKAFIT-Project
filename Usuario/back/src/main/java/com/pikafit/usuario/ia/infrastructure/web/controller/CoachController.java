package com.pikafit.usuario.ia.infrastructure.web.controller;

import com.pikafit.usuario.ia.application.port.ModeloIa;
import com.pikafit.usuario.ia.application.service.CoachService;
import com.pikafit.usuario.ia.infrastructure.web.dto.request.CoachRequest;
import com.pikafit.usuario.ia.infrastructure.web.dto.response.CoachResponse;
import com.pikafit.usuario.ia.infrastructure.web.dto.response.TranscripcionResponse;
import com.pikafit.usuario.shared.security.SocioAutenticado;
import com.pikafit.usuario.shared.web.RutasApi;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "Coach IA", description = "Coach de nutrición con IA que respeta los cuidados de salud del socio")
@RestController
@RequestMapping(RutasApi.COACH)
public class CoachController {

    private final CoachService coach;

    CoachController(CoachService coach) {
        this.coach = coach;
    }

    @Operation(summary = "Preguntarle al coach", description = "multipart/form-data: \"conversacion\" (JSON con hasta 20 "
            + "mensajes, el último del socio, y \"modelo\": rapido, equilibrado o profundo) y \"adjuntos\" (hasta 3 fotos JPG, PNG o WebP o PDF de 4 MB).")
    @PostMapping(path = "/mensajes", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    CoachResponse responder(@AuthenticationPrincipal SocioAutenticado socio,
                            @Valid @RequestPart("conversacion") CoachRequest peticion,
                            @RequestPart(name = "adjuntos", required = false) List<MultipartFile> adjuntos) {
        List<ModeloIa.Turno> conversacion = peticion.mensajes().stream()
                .map(mensaje -> new ModeloIa.Turno("socio".equals(mensaje.rol()), mensaje.texto().strip()))
                .toList();
        List<CoachService.Archivo> archivos = adjuntos == null ? List.of()
                : adjuntos.stream().filter(adjunto -> !adjunto.isEmpty()).map(CoachController::archivo).toList();
        return new CoachResponse(coach.responder(socio.socioId(), conversacion, archivos, peticion.modelo()));
    }

    @Operation(summary = "Pasar a texto lo que dicta el socio", description = "multipart/form-data: \"audio\" (WAV de "
            + "hasta un minuto). Devuelve el texto para que el socio lo revise antes de enviarlo.")
    @PostMapping(path = "/transcripcion", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    TranscripcionResponse transcribir(@RequestPart("audio") MultipartFile audio) {
        return new TranscripcionResponse(coach.transcribir(archivo(audio)));
    }

    private static CoachService.Archivo archivo(MultipartFile archivo) {
        try {
            return new CoachService.Archivo(archivo.getOriginalFilename(), archivo.getBytes());
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }
}
