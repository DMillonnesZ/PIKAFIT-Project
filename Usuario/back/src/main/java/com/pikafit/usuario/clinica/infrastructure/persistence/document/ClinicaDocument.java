package com.pikafit.usuario.clinica.infrastructure.persistence.document;

import java.util.List;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Cómo está guardado en la colección "clinicas". Lo escribe el panel: aquí solo se lee.
 * Si el panel cambia el nombre o el tipo de un campo, solo cambia esta clase y su mapper.
 */
@Document("clinicas")
public class ClinicaDocument {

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
    private String correo;
    private List<ClinicaDocument.DiaDocument> horario;
    private List<String> requisitos;
    private String foto;
    private boolean activa;
    private boolean eliminada;

    /** Un día del horario: {"dia": "lunes", "abierto": true, "apertura": "08:00", "cierre": "18:00"}. */
    public record DiaDocument(String dia, boolean abierto, String apertura, String cierre) {
    }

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

    public String getCorreo() {
        return correo;
    }

    public List<ClinicaDocument.DiaDocument> getHorario() {
        return horario;
    }

    public List<String> getRequisitos() {
        return requisitos;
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
}
