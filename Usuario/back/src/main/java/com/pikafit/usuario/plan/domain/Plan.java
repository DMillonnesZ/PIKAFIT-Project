package com.pikafit.usuario.plan.domain;

import java.math.BigDecimal;
import java.util.List;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/** Documento de "planes" (solo los campos que usa la app). Lo escribe únicamente el panel. */
@Document("planes")
public class Plan {

    @Id
    private ObjectId id;
    private String codigo;
    private String nombre;
    private String descripcion;
    private int duracion;
    @Field("unidad_duracion")
    private String unidadDuracion;
    private BigDecimal precio;
    private List<String> beneficios;
    private String foto;
    private boolean activo;
    private boolean eliminado;

    public ObjectId getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public String getDescripcion() {
        return descripcion == null ? "" : descripcion;
    }

    public int getDuracion() {
        return duracion;
    }

    /** "meses" si el plan es anterior a la duración en días. */
    public String getUnidadDuracion() {
        return unidadDuracion == null ? "meses" : unidadDuracion;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public List<String> getBeneficios() {
        return beneficios == null ? List.of() : beneficios;
    }

    public String getFoto() {
        return foto;
    }

    public boolean isActivo() {
        return activo;
    }

    public boolean isEliminado() {
        return eliminado;
    }
}
