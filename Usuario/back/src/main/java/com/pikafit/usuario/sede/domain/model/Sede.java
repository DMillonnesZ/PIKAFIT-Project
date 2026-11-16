package com.pikafit.usuario.sede.domain.model;

import com.pikafit.usuario.shared.util.FechasPanel;
import java.time.LocalTime;

/**
 * Una sede del gimnasio (local). Modelo del dominio: no sabe cómo ni dónde se guarda.
 */
public class Sede {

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
    private final String telefonoSecundario;
    private final String correo;
    private final LocalTime horaApertura;
    private final LocalTime horaCierre;
    private final String foto;
    private final boolean activa;
    private final boolean eliminada;
    private final boolean principal;

    public Sede(String id, String codigo, String nombre, String descripcion, String direccion, String departamento, String provincia, String distrito, Double latitud, Double longitud, String telefono, String telefonoSecundario, String correo, LocalTime horaApertura, LocalTime horaCierre, String foto, boolean activa, boolean eliminada, boolean principal) {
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
        this.telefonoSecundario = telefonoSecundario;
        this.correo = correo;
        this.horaApertura = horaApertura;
        this.horaCierre = horaCierre;
        this.foto = foto;
        this.activa = activa;
        this.eliminada = eliminada;
        this.principal = principal;
    }

    /** "06:00 – 22:00". */
    public String horarioTexto() {
        return horaApertura == null || horaCierre == null ? "Sin horario"
                : FechasPanel.texto(horaApertura) + " – " + FechasPanel.texto(horaCierre);
    }

    /** Si atiende a esa hora (de Lima). Un cierre antes de la apertura es un horario que cruza la medianoche. */
    public boolean abiertaA(LocalTime hora) {
        if (!activa || horaApertura == null || horaCierre == null || horaApertura.equals(horaCierre)) {
            return false;
        }
        if (horaApertura.isBefore(horaCierre)) {
            return !hora.isBefore(horaApertura) && hora.isBefore(horaCierre);
        }
        return !hora.isBefore(horaApertura) || hora.isBefore(horaCierre);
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

    public String getTelefonoSecundario() {
        return telefonoSecundario == null ? "" : telefonoSecundario;
    }

    public String getCorreo() {
        return correo == null ? "" : correo;
    }

    public LocalTime getHoraApertura() {
        return horaApertura;
    }

    public LocalTime getHoraCierre() {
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
