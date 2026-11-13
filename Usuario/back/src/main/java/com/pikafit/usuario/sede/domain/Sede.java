package com.pikafit.usuario.sede.domain;

import com.pikafit.usuario.shared.util.FechasPanel;
import java.time.Instant;
import java.time.LocalTime;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/** Documento de "sedes" (solo los campos que usa la app). Lo escribe únicamente el panel. */
@Document("sedes")
public class Sede {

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

    /** "06:00 – 22:00". */
    public String horarioTexto() {
        LocalTime apertura = FechasPanel.hora(horaApertura);
        LocalTime cierre = FechasPanel.hora(horaCierre);
        return apertura == null || cierre == null ? "Sin horario"
                : FechasPanel.texto(apertura) + " – " + FechasPanel.texto(cierre);
    }

    /** Si atiende a esa hora (de Lima). Un cierre antes de la apertura es un horario que cruza la medianoche. */
    public boolean abiertaA(LocalTime hora) {
        LocalTime apertura = FechasPanel.hora(horaApertura);
        LocalTime cierre = FechasPanel.hora(horaCierre);
        if (!activa || apertura == null || cierre == null || apertura.equals(cierre)) {
            return false;
        }
        if (apertura.isBefore(cierre)) {
            return !hora.isBefore(apertura) && hora.isBefore(cierre);
        }
        return !hora.isBefore(apertura) || hora.isBefore(cierre);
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

    public String getTelefonoSecundario() {
        return telefonoSecundario == null ? "" : telefonoSecundario;
    }

    public String getCorreo() {
        return correo == null ? "" : correo;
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
