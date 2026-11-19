package com.pikafit.usuario.comunicado.infrastructure.persistence.document;

import java.time.Instant;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * Cómo está guardado en la colección "comunicados". Lo escribe el panel: aquí solo se lee.
 * Si el panel cambia el nombre o el tipo de un campo, solo cambia esta clase y su mapper.
 */
@Document("comunicados")
public class ComunicadoDocument {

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

    public ObjectId getId() {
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
        return tipo;
    }

    public String getFoto() {
        return foto;
    }

    public ObjectId getSedeId() {
        return sedeId;
    }

    public Instant getFechaPublicacion() {
        return fechaPublicacion;
    }
}
