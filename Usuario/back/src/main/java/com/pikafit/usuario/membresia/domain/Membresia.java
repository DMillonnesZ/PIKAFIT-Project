package com.pikafit.usuario.membresia.domain;

import java.math.BigDecimal;
import java.time.Instant;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/** Documento de "membresias": cada plan vendido al socio, con la copia del nombre, duración y precio del momento. */
@Document("membresias")
public class Membresia {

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

    public String getPlanNombre() {
        return planNombre;
    }

    public int getDuracion() {
        return duracion;
    }

    public String getUnidadDuracion() {
        return unidadDuracion == null ? "meses" : unidadDuracion;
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

    /** "Alta" o "Renovación", como en el panel. */
    public String tipoTexto() {
        return "renovacion".equals(tipo) ? "Renovación" : "Alta";
    }
}
