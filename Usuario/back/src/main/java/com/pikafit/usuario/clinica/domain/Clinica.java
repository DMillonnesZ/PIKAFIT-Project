package com.pikafit.usuario.clinica.domain;

import java.util.List;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** Documento de "clinicas" (solo los campos que usa la app). Lo escribe únicamente el panel. */
@Document("clinicas")
public class Clinica {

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
    private List<DiaHorario> horario;
    private List<String> requisitos;
    private String foto;
    private boolean activa;
    private boolean eliminada;

    /** Punto en el mapa; vacío si el panel aún no lo marcó. */
    public Optional<Coordenadas> coordenadas() {
        return latitud == null || longitud == null ? Optional.empty()
                : Optional.of(new Coordenadas(latitud, longitud));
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
        return descripcion == null ? "" : descripcion;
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
        return correo == null ? "" : correo;
    }

    public List<DiaHorario> getHorario() {
        return horario == null ? List.of() : horario;
    }

    public List<String> getRequisitos() {
        return requisitos == null ? List.of() : requisitos;
    }

    public String getFoto() {
        return foto == null ? "" : foto;
    }

    public boolean isActiva() {
        return activa;
    }

    public boolean isEliminada() {
        return eliminada;
    }
}
