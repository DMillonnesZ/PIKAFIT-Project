package com.pikafit.usuario.plan.domain.model;

import java.math.BigDecimal;
import java.util.List;

/**
 * Un plan de membresía que ofrece el gimnasio. Modelo del dominio: no sabe cómo ni dónde se guarda.
 * La "foto" es la imagen de fondo de la tarjeta; el resto de la tarjeta va en {@link Tarjeta}.
 */
public class Plan {

    /** Tema de color (claro, azul, oscuro, verde, morado o naranja), icono, insignia ("Más popular") y nota al pie. */
    public record Tarjeta(String tema, String icono, String insignia, String nota) {

        public static final Tarjeta VACIA = new Tarjeta("claro", "", "", "");

        public Tarjeta {
            tema = tema == null || tema.isBlank() ? "claro" : tema;
            icono = icono == null ? "" : icono;
            insignia = insignia == null ? "" : insignia;
            nota = nota == null ? "" : nota;
        }
    }

    private final String id;
    private final String codigo;
    private final String nombre;
    private final String descripcion;
    private final int duracion;
    private final String unidadDuracion;
    private final BigDecimal precio;
    private final List<String> beneficios;
    private final String foto;
    private final Tarjeta tarjeta;
    private final boolean activo;
    private final boolean eliminado;

    public Plan(String id, String codigo, String nombre, String descripcion, int duracion, String unidadDuracion, BigDecimal precio, List<String> beneficios, String foto, Tarjeta tarjeta, boolean activo, boolean eliminado) {
        this.id = id;
        this.codigo = codigo;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.duracion = duracion;
        this.unidadDuracion = unidadDuracion;
        this.precio = precio;
        this.beneficios = beneficios;
        this.foto = foto;
        this.tarjeta = tarjeta == null ? Tarjeta.VACIA : tarjeta;
        this.activo = activo;
        this.eliminado = eliminado;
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

    public int getDuracion() {
        return duracion;
    }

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

    /** Cómo se dibuja la tarjeta del plan en la app (la arma el panel). */
    public Tarjeta getTarjeta() {
        return tarjeta;
    }

    public boolean isActivo() {
        return activo;
    }

    public boolean isEliminado() {
        return eliminado;
    }
}
