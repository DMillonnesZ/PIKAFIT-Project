package com.pikafit.usuario.maquina.domain;

import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** Categoría o grupo muscular del catálogo que mantiene el panel (colección "opciones_maquina"). */
@Document("opciones_maquina")
public class OpcionMaquina {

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
