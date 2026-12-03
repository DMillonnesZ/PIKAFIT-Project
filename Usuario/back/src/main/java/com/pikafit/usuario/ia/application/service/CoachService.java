package com.pikafit.usuario.ia.application.service;

import com.pikafit.usuario.ia.application.port.ModeloIa;
import com.pikafit.usuario.ia.domain.service.ModelosCoach;
import com.pikafit.usuario.ia.domain.service.PromptCoach;
import com.pikafit.usuario.ia.domain.service.ReglasAdjuntos;
import com.pikafit.usuario.shared.exception.DatosInvalidosException;
import com.pikafit.usuario.shared.exception.ServicioNoDisponibleException;
import com.pikafit.usuario.ia.domain.service.DatosDelSocio;
import com.pikafit.usuario.socio.api.SocioConsulta;
import com.pikafit.usuario.socio.api.SocioResumen;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Coach IA de nutrición: responde a lo que el socio escribe (o dicta por voz), mirando las fotos o PDF que adjunte, y
 * con sus cuidados de salud (el último análisis de sus resultados). La conversación la guarda la app; aquí no se guarda
 * nada.
 */
@Service
public class CoachService {

    static final String NO_DISPONIBLE = "El Coach IA no está disponible por ahora.";
    /** Lo más largo que se muestra de una respuesta. */
    static final int LARGO_RESPUESTA = 4000;
    /** Lo más largo que puede escribir el socio en un mensaje. */
    static final int LARGO_PREGUNTA = 1000;
    static final String CAMPO_MENSAJES = "mensajes";
    static final String CAMPO_ADJUNTOS = "adjuntos";
    static final String CAMPO_AUDIO = "audio";

    private final ModeloIa modelo;
    private final RecomendacionService recomendaciones;
    private final SocioConsulta socios;
    private final Clock reloj;

    CoachService(ModeloIa modelo, RecomendacionService recomendaciones, SocioConsulta socios, Clock reloj) {
        this.modelo = modelo;
        this.recomendaciones = recomendaciones;
        this.socios = socios;
        this.reloj = reloj;
    }

    /** Un archivo que envía el socio (foto, PDF o audio) tal como llegó. */
    public record Archivo(String nombre, byte[] contenido) {
    }

    /**
     * conversacion: del más antiguo al más reciente; el último mensaje es del socio y puede ir vacío si solo envía
     * archivos. opcion: rapido, equilibrado o profundo (ModelosCoach); null es rapido.
     */
    public String responder(String socioId, List<ModeloIa.Turno> conversacion, List<Archivo> adjuntos,
                            String opcion) {
        disponible();
        List<ModeloIa.Documento> archivos = validarAdjuntos(adjuntos);
        List<ModeloIa.Turno> turnos = validarConversacion(conversacion, !archivos.isEmpty());
        String nombre = socios.porId(socioId).map(SocioResumen::nombres).orElse("socio");
        String datos = DatosDelSocio.texto(socios.ficha(socioId).orElse(null), LocalDate.now(reloj));
        String instrucciones = PromptCoach.instrucciones(nombre, recomendaciones.ultima(socioId), datos);
        return cortar(modelo.generar(ModelosCoach.gemini(opcion), instrucciones, turnos, archivos, 0.7).strip());
    }

    /** Lo que el socio dictó por voz, en texto, para que lo revise antes de enviarlo. */
    public String transcribir(Archivo audio) {
        disponible();
        ModeloIa.Documento grabacion = validarAudio(audio);
        String texto = modelo.generar(PromptCoach.TRANSCRIBIR,
                List.of(new ModeloIa.Turno(true, "Transcribe este audio.")), List.of(grabacion), 0).strip();
        if (texto.isEmpty() || texto.contains(PromptCoach.SIN_VOZ)) {
            throw new DatosInvalidosException(CAMPO_AUDIO, "No se entendió el audio. Vuelve a grabarlo.");
        }
        return texto.length() <= LARGO_PREGUNTA ? texto : texto.substring(0, LARGO_PREGUNTA);
    }

    private void disponible() {
        if (!modelo.habilitado()) {
            throw new ServicioNoDisponibleException(NO_DISPONIBLE);
        }
    }

    /**
     * La conversación que recibe el modelo empieza con un mensaje del socio (sin el saludo del coach) y sin mensajes
     * vacíos (los anteriores vacíos se omiten): si el último solo trae archivos, se dice así.
     */
    private static List<ModeloIa.Turno> validarConversacion(List<ModeloIa.Turno> conversacion, boolean conArchivos) {
        if (conversacion.isEmpty() || !conversacion.getLast().delSocio()) {
            throw new DatosInvalidosException(CAMPO_MENSAJES, "El último mensaje debe ser tuyo.");
        }
        ModeloIa.Turno ultimo = conversacion.getLast();
        List<ModeloIa.Turno> turnos = new ArrayList<>(conversacion.subList(0, conversacion.size() - 1).stream()
                .filter(turno -> !turno.texto().isBlank())
                .dropWhile(turno -> !turno.delSocio())
                .toList());
        turnos.add(ultimo);
        for (ModeloIa.Turno turno : turnos) {
            if (turno.delSocio() && turno.texto().length() > LARGO_PREGUNTA) {
                throw new DatosInvalidosException(CAMPO_MENSAJES,
                        "Escribe como máximo " + LARGO_PREGUNTA + " caracteres por mensaje.");
            }
        }
        if (ultimo.texto().isBlank()) {
            if (!conArchivos) {
                throw new DatosInvalidosException(CAMPO_MENSAJES, "Escribe tu pregunta.");
            }
            turnos.set(turnos.size() - 1, new ModeloIa.Turno(true, "(Te envío estos archivos.)"));
        }
        return turnos;
    }

    private static List<ModeloIa.Documento> validarAdjuntos(List<Archivo> adjuntos) {
        List<ModeloIa.Documento> documentos = new ArrayList<>();
        if (adjuntos.size() > ReglasAdjuntos.MAXIMO_ADJUNTOS) {
            throw new DatosInvalidosException(CAMPO_ADJUNTOS,
                    "Adjunta como máximo " + ReglasAdjuntos.MAXIMO_ADJUNTOS + " archivos por mensaje.");
        }
        for (Archivo adjunto : adjuntos) {
            String nombre = ReglasAdjuntos.nombreLimpio(adjunto.nombre());
            String tipo = ReglasAdjuntos.tipo(adjunto.contenido());
            if (tipo == null) {
                throw new DatosInvalidosException(CAMPO_ADJUNTOS, "«" + nombre + "» no es una foto (JPG, PNG o WebP) "
                        + "ni un PDF.");
            }
            if (adjunto.contenido().length > ReglasAdjuntos.MAXIMO_BYTES_ADJUNTO) {
                throw new DatosInvalidosException(CAMPO_ADJUNTOS, "«" + nombre + "» pesa más de "
                        + ReglasAdjuntos.MAXIMO_BYTES_ADJUNTO / (1024 * 1024) + " MB.");
            }
            documentos.add(new ModeloIa.Documento(nombre, tipo, adjunto.contenido()));
        }
        return documentos;
    }

    private static ModeloIa.Documento validarAudio(Archivo audio) {
        if (!ReglasAdjuntos.esWav(audio.contenido())) {
            throw new DatosInvalidosException(CAMPO_AUDIO, "El audio no se pudo leer. Grábalo de nuevo.");
        }
        if (audio.contenido().length > ReglasAdjuntos.MAXIMO_BYTES_AUDIO) {
            throw new DatosInvalidosException(CAMPO_AUDIO, "El audio dura más de un minuto.");
        }
        return new ModeloIa.Documento("audio.wav", ReglasAdjuntos.AUDIO, audio.contenido());
    }

    private static String cortar(String respuesta) {
        return respuesta.length() <= LARGO_RESPUESTA ? respuesta
                : respuesta.substring(0, LARGO_RESPUESTA - 1).strip() + "…";
    }
}
