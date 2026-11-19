package com.pikafit.usuario.sede.infrastructure.persistence.document;

import java.time.Instant;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * Cómo está guardado en la colección "sedes". Lo escribe el panel: aquí solo se lee.
 * Si el panel cambia el nombre o el tipo de un campo, solo cambia esta clase y su mapper.
 */
@Document("sedes")
public class SedeDocument {

    @Id
    private ObjectId id;
    private String codigo;
    private String nombre;
    private String descripcion;
    private String direccion;
    private String departamento;
    private String provincia;
    private String distrito;
    private Double latitud;
    private Double longitud;
    private String telefono;
    @Field("telefono_secundario")
    private String telefonoSecundario;
    private String correo;
    @Field("hora_apertura")
    private Instant horaApertura;
    @Field("hora_cierre")
    private Instant horaCierre;
    private String foto;
    private boolean activa;
    private boolean eliminada;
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

    public String getDescripcion() {
        return descripcion;
    }

    public String getDireccion() {
        return direccion;
    }

    public String getDepartamento() {
        return departamento;
    }

    public String getProvincia() {
        return provincia;
    }

    public String getDistrito() {
        return distrito;
    }

    public Double getLatitud() {
        return latitud;
    }

    public Double getLongitud() {
        return longitud;
    }

    public String getTelefono() {
        return telefono;
    }

    public String getTelefonoSecundario() {
        return telefonoSecundario;
    }

    public String getCorreo() {
        return correo;
    }

    public Instant getHoraApertura() {
        return horaApertura;
    }

    public Instant getHoraCierre() {
        return horaCierre;
    }

    public String getFoto() {
        return foto;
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
