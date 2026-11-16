package com.pikafit.usuario.socio.infrastructure.persistence.document;

import java.time.Instant;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * Cómo está guardado en la colección "socios". Lo escribe el panel; la app solo actualiza nombres, apellidos y teléfono.
 * Si el panel cambia el nombre o el tipo de un campo, solo cambia esta clase y su mapper.
 */
@Document("socios")
public class SocioDocument {

    @Id
    private ObjectId id;
    private String codigo;
    private String nombres;
    private String apellidos;
    private String dni;
    private String correo;
    private String telefono;
    private boolean activo;
    @Field("sede_id")
    private ObjectId sedeId;
    @Field("plan_id")
    private ObjectId planId;
    @Field("plan_nombre")
    private String planNombre;
    @Field("fecha_inicio")
    private Instant fechaInicio;
    @Field("fecha_fin")
    private Instant fechaFin;

    public ObjectId getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombres() {
        return nombres;
    }

    public String getApellidos() {
        return apellidos;
    }

    public String getDni() {
        return dni;
    }

    public String getCorreo() {
        return correo;
    }

    public String getTelefono() {
        return telefono;
    }

    public boolean isActivo() {
        return activo;
    }

    public ObjectId getSedeId() {
        return sedeId;
    }

    public ObjectId getPlanId() {
        return planId;
    }

    public String getPlanNombre() {
        return planNombre;
    }

    public Instant getFechaInicio() {
        return fechaInicio;
    }

    public Instant getFechaFin() {
        return fechaFin;
    }
}
