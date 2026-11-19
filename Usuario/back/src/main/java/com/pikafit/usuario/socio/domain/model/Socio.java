package com.pikafit.usuario.socio.domain.model;

import java.time.LocalDate;

/**
 * El socio del gimnasio tal como lo registra el panel. Modelo del dominio: no sabe cómo ni dónde se guarda.
 */
public class Socio {

    private final String id;
    private final String codigo;
    private final String nombres;
    private final String apellidos;
    private final String dni;
    private final String correo;
    private final String telefono;
    private final boolean activo;
    private final String sedeId;
    private final String planId;
    private final String planNombre;
    private final LocalDate fechaInicio;
    private final LocalDate fechaFin;

    public Socio(String id, String codigo, String nombres, String apellidos, String dni, String correo, String telefono, boolean activo, String sedeId, String planId, String planNombre, LocalDate fechaInicio, LocalDate fechaFin) {
        this.id = id;
        this.codigo = codigo;
        this.nombres = nombres;
        this.apellidos = apellidos;
        this.dni = dni;
        this.correo = correo;
        this.telefono = telefono;
        this.activo = activo;
        this.sedeId = sedeId;
        this.planId = planId;
        this.planNombre = planNombre;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
    }

    public String getId() {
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

    public String getSedeId() {
        return sedeId;
    }

    public String getPlanId() {
        return planId;
    }

    public String getPlanNombre() {
        return planNombre;
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public LocalDate getFechaFin() {
        return fechaFin;
    }
}
