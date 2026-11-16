package com.pikafit.usuario.clinica.domain.model;

import java.util.List;
import java.util.Optional;

/**
 * Una clínica afiliada donde el socio hace su chequeo general. Modelo del dominio: no sabe cómo ni dónde se guarda.
 */
public class Clinica {

    private final String id;
    private final String codigo;
    private final String nombre;
    private final String descripcion;
    private final String direccion;
    private final String departamento;
    private final String provincia;
    private final String distrito;
    private final Double latitud;
    private final Double longitud;
    private final String telefono;
    private final String correo;
    private final List<DiaHorario> horario;
    private final List<String> requisitos;
    private final String foto;
    private final boolean activa;
    private final boolean eliminada;

    public Clinica(String id, String codigo, String nombre, String descripcion, String direccion, String departamento, String provincia, String distrito, Double latitud, Double longitud, String telefono, String correo, List<DiaHorario> horario, List<String> requisitos, String foto, boolean activa, boolean eliminada) {
        this.id = id;
        this.codigo = codigo;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.direccion = direccion;
        this.departamento = departamento;
        this.provincia = provincia;
        this.distrito = distrito;
        this.latitud = latitud;
        this.longitud = longitud;
        this.telefono = telefono;
        this.correo = correo;
        this.horario = horario;
        this.requisitos = requisitos;
        this.foto = foto;
        this.activa = activa;
        this.eliminada = eliminada;
    }

    /** Punto en el mapa; vacío si el panel aún no lo marcó. */
    public Optional<Coordenadas> coordenadas() {
        return latitud == null || longitud == null ? Optional.empty() : Optional.of(new Coordenadas(latitud, longitud));
    }

    public String getId() {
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
