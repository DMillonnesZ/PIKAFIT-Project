package com.pikafit.usuario.comunicado.domain;

import java.time.Instant;
import java.util.Map;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/** Documento de "comunicados" (solo los campos que usa la app). Lo escribe el panel. */
@Document("comunicados")
public class Comunicado {

    private static final Map<String, String> TIPOS = Map.of(
            "aviso", "Aviso", "promocion", "Promoción", "evento", "Evento", "mantenimiento", "Mantenimiento");

    @Id
    private ObjectId id;
    private String codigo;
    private String titulo;
    private String mensaje;
    private String tipo;
    private String foto;
    @Field("sede_id")
    private ObjectId sedeId;
    @Field("fecha_publicacion")
    private Instant fechaPublicacion;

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

    public String tipoTexto() {
        return TIPOS.get(getTipo());
    }

    public String getFoto() {
        return foto;
    }

    /** null: para todas las sedes. */
    public ObjectId getSedeId() {
        return sedeId;
    }

    public Instant getFechaPublicacion() {
        return fechaPublicacion;
    }
}
