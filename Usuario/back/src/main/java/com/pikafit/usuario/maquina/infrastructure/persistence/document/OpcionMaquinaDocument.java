package com.pikafit.usuario.maquina.infrastructure.persistence.document;

import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Cómo está guardado en la colección "opciones_maquina". Lo escribe el panel: aquí solo se lee.
 * Si el panel cambia el nombre o el tipo de un campo, solo cambia esta clase y su mapper.
 */
@Document("opciones_maquina")
public class OpcionMaquinaDocument {

    @Id
    private ObjectId id;
    private String codigo;
    private String tipo;
    private String nombre;
    private int orden;

    public ObjectId getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getTipo() {
        return tipo;
    }

    public String getNombre() {
        return nombre;
    }

    public int getOrden() {
        return orden;
    }
}
