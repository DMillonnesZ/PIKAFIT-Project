package com.pikafit.usuario.plan.infrastructure.persistence.document;

import java.math.BigDecimal;
import java.util.List;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * Cómo está guardado en la colección "planes". Lo escribe el panel: aquí solo se lee.
 * Si el panel cambia el nombre o el tipo de un campo, solo cambia esta clase y su mapper.
 */
@Document("planes")
public class PlanDocument {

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
    private String icono;
    private String tema;
    private String insignia;
    private String nota;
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
        return descripcion;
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

    public List<String> getBeneficios() {
        return beneficios;
    }

    public String getFoto() {
        return foto;
    }

    public String getIcono() {
        return icono;
    }

    public String getTema() {
        return tema;
    }

    public String getInsignia() {
        return insignia;
    }

    public String getNota() {
        return nota;
    }

    public boolean isActivo() {
        return activo;
    }

    public boolean isEliminado() {
        return eliminado;
    }
}
