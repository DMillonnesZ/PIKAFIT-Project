package com.pikafit.usuario.sede.domain;

import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/** Documento de "sedes" (solo los campos que usa la app). Lo escribe únicamente el panel. */
@Document("sedes")
public class Sede {

    @Id
    private ObjectId id;
    private String codigo;
    private String nombre;
    private Double latitud;
    private Double longitud;
    private boolean activa;
    private boolean eliminada;
    @Field("principal")
    private boolean principal;

    public ObjectId getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public Double getLatitud() {
        return latitud;
    }

    public Double getLongitud() {
        return longitud;
    }

    public boolean isActiva() {
        return activa;
    }

    public boolean isEliminada() {
        return eliminada;
    }

    public boolean isPrincipal() {
        return principal;
    }
}
