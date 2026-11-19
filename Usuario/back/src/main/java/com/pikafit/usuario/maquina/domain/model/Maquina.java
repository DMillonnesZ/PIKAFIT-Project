package com.pikafit.usuario.maquina.domain.model;

import java.util.List;

/**
 * Una máquina del gimnasio en una sede. Modelo del dominio: no sabe cómo ni dónde se guarda.
 */
public class Maquina {

    private final String id;
    private final String codigo;
    private final String nombre;
    private final String marca;
    private final String categoriaId;
    private final List<String> gruposIds;
    private final String impacto;
    private final String sedeId;
    private final String estado;
    private final String foto;
    private final String qrToken;
    private final boolean eliminada;

    public Maquina(String id, String codigo, String nombre, String marca, String categoriaId, List<String> gruposIds, String impacto, String sedeId, String estado, String foto, String qrToken, boolean eliminada) {
        this.id = id;
        this.codigo = codigo;
        this.nombre = nombre;
        this.marca = marca;
        this.categoriaId = categoriaId;
        this.gruposIds = gruposIds;
        this.impacto = impacto;
        this.sedeId = sedeId;
        this.estado = estado;
        this.foto = foto;
        this.qrToken = qrToken;
        this.eliminada = eliminada;
    }

    /** El socio y las rutinas solo usan máquinas en este estado. */
    public static final String OPERATIVA = "operativa";

    public boolean operativa() {
        return OPERATIVA.equals(estado) && !eliminada;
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

    public String getMarca() {
        return marca == null ? "" : marca;
    }

    public String getCategoriaId() {
        return categoriaId;
    }

    public List<String> getGruposIds() {
        return gruposIds == null ? List.of() : gruposIds;
    }

    public String getImpacto() {
        return impacto == null ? "bajo" : impacto;
    }

    public String getSedeId() {
        return sedeId;
    }

    public String getEstado() {
        return estado;
    }

    public String getFoto() {
        return foto;
    }

    public String getQrToken() {
        return qrToken;
    }

    public boolean isEliminada() {
        return eliminada;
    }
}
