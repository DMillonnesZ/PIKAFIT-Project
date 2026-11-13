package com.pikafit.usuario.maquina.domain;

import java.util.List;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/** Documento de "maquinas" (solo los campos que usa la app). Lo escribe únicamente el panel. */
@Document("maquinas")
public class Maquina {

    /** El socio y las rutinas solo usan máquinas en este estado. */
    public static final String OPERATIVA = "operativa";

    @Id
    private ObjectId id;
    private String codigo;
    private String nombre;
    private String marca;
    @Field("categoria_id")
    private ObjectId categoriaId;
    @Field("grupos_ids")
    private List<ObjectId> gruposIds;
    private String impacto;
    @Field("sede_id")
    private ObjectId sedeId;
    private String estado;
    private String foto;
    @Field("qr_token")
    private String qrToken;
    private boolean eliminada;

    public boolean operativa() {
        return OPERATIVA.equals(estado) && !eliminada;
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

    public String getMarca() {
        return marca == null ? "" : marca;
    }

    public ObjectId getCategoriaId() {
        return categoriaId;
    }

    public List<ObjectId> getGruposIds() {
        return gruposIds == null ? List.of() : gruposIds;
    }

    public String getImpacto() {
        return impacto == null ? "bajo" : impacto;
    }

    public ObjectId getSedeId() {
        return sedeId;
    }

    public String getEstado() {
        return estado;
    }

    public String getFoto() {
        return foto;
    }

    public boolean isEliminada() {
        return eliminada;
    }
}
