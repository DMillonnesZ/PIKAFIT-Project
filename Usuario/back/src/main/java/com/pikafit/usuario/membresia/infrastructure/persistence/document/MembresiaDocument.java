package com.pikafit.usuario.membresia.infrastructure.persistence.document;

import java.math.BigDecimal;
import java.time.Instant;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * Cómo está guardado en la colección "membresias". Lo escribe el panel: aquí solo se lee.
 * Si el panel cambia el nombre o el tipo de un campo, solo cambia esta clase y su mapper.
 */
@Document("membresias")
public class MembresiaDocument {

    @Id
    private ObjectId id;
    @Field("socio_id")
    private ObjectId socioId;
    @Field("plan_nombre")
    private String planNombre;
    private int duracion;
    @Field("unidad_duracion")
    private String unidadDuracion;
    private BigDecimal precio;
    @Field("fecha_inicio")
    private Instant fechaInicio;
    @Field("fecha_fin")
    private Instant fechaFin;
    private String tipo;

    public ObjectId getId() {
        return id;
    }

    public ObjectId getSocioId() {
        return socioId;
    }

    public String getPlanNombre() {
        return planNombre;
    }

    public int getDuracion() {
        return duracion;
    }

    public String getUnidadDuracion() {
        return unidadDuracion;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public Instant getFechaInicio() {
        return fechaInicio;
    }

    public Instant getFechaFin() {
        return fechaFin;
    }

    public String getTipo() {
        return tipo;
    }
}
