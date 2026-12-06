package com.pikafit.usuario.comunicado.domain.model;

import com.pikafit.usuario.shared.util.Identificadores;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * Un comunicado del gimnasio para los socios. Modelo del dominio: no sabe cómo ni dónde se guarda.
 */
public class Comunicado {

    private final String id;
    private final String codigo;
    private final String titulo;
    private final String mensaje;
    private final String tipo;
    private final String foto;
    private final String sedeId;
    private final Instant fechaPublicacion;

    public Comunicado(String id, String codigo, String titulo, String mensaje, String tipo, String foto, String sedeId, Instant fechaPublicacion) {
        this.id = id;
        this.codigo = codigo;
        this.titulo = titulo;
        this.mensaje = mensaje;
        this.tipo = tipo;
        this.foto = foto;
        this.sedeId = sedeId;
        this.fechaPublicacion = fechaPublicacion;
    }

    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Map<String, String> TIPOS = Map.of(
            "aviso", "Aviso", "promocion", "Promoción", "evento", "Evento", "mantenimiento", "Mantenimiento");

    public String tipoTexto() {
        return TIPOS.get(getTipo());
    }

    /** Identificador público: "feriado-largo-7k2m9x4p3q8r1t5". */
    public String identificador() {
        return Identificadores.armar(codigo, titulo);
    }

    /** "25/11/2026", con la fecha del lugar indicado (Lima). */
    public String fechaTexto(ZoneId zona) {
        return fechaPublicacion == null ? "" : DIA.format(LocalDate.ofInstant(fechaPublicacion, zona));
    }

    /** Sin sede: es para todas las sedes. */
    public boolean paraTodasLasSedes() {
        return sedeId == null;
    }

    public String getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getMensaje() {
        return mensaje;
    }

    public String getTipo() {
        return TIPOS.containsKey(tipo) ? tipo : "aviso";
    }

    public String getFoto() {
        return foto;
    }

    public String getSedeId() {
        return sedeId;
    }

    public Instant getFechaPublicacion() {
        return fechaPublicacion;
    }
}
