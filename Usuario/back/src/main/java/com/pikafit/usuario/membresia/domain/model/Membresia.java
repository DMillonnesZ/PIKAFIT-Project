package com.pikafit.usuario.membresia.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Un plan vendido al socio (alta o renovación), con la copia del nombre, duración y precio de ese momento.
 * Modelo del dominio: no sabe cómo ni dónde se guarda.
 */
public class Membresia {

    private final String id;
    private final String socioId;
    private final String planNombre;
    private final int duracion;
    private final String unidadDuracion;
    private final BigDecimal precio;
    private final LocalDate fechaInicio;
    private final LocalDate fechaFin;
    private final String tipo;

    public Membresia(String id, String socioId, String planNombre, int duracion, String unidadDuracion, BigDecimal precio, LocalDate fechaInicio, LocalDate fechaFin, String tipo) {
        this.id = id;
        this.socioId = socioId;
        this.planNombre = planNombre;
        this.duracion = duracion;
        this.unidadDuracion = unidadDuracion;
        this.precio = precio;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        this.tipo = tipo;
    }

    /** "Alta" o "Renovación", como en el panel. */
    public String tipoTexto() {
        return "renovacion".equals(tipo) ? "Renovación" : "Alta";
    }

    public String getId() {
        return id;
    }

    public String getSocioId() {
        return socioId;
    }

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

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public LocalDate getFechaFin() {
        return fechaFin;
    }

    public String getTipo() {
        return tipo;
    }
}
