package com.pikafit.usuario.maquina.domain.model;

import com.pikafit.usuario.shared.util.Identificadores;


/**
 * Categoría o grupo muscular del catálogo de máquinas. Modelo del dominio: no sabe cómo ni dónde se guarda.
 */
public class OpcionMaquina {

    private final String id;
    private final String codigo;
    private final String tipo;
    private final String nombre;
    private final int orden;

    public OpcionMaquina(String id, String codigo, String tipo, String nombre, int orden) {
        this.id = id;
        this.codigo = codigo;
        this.tipo = tipo;
        this.nombre = nombre;
        this.orden = orden;
    }

    /** Identificador público: "cardio-7k2m9x4p3q8r1t5" (se usa para filtrar). */
    public String identificador() {
        return Identificadores.armar(codigo, nombre);
    }

    public String getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getTipo() {
        return tipo;
    }

    public String getNombre() {
        return nombre;
    }

    public int getOrden() {
        return orden;
    }
}
