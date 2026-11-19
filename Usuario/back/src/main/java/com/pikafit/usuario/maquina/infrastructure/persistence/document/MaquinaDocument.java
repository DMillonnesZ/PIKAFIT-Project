package com.pikafit.usuario.maquina.infrastructure.persistence.document;

import java.util.List;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * Cómo está guardado en la colección "maquinas". Lo escribe el panel: aquí solo se lee.
 * Si el panel cambia el nombre o el tipo de un campo, solo cambia esta clase y su mapper.
 */
@Document("maquinas")
public class MaquinaDocument {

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
        return marca;
    }

    public ObjectId getCategoriaId() {
        return categoriaId;
    }

    public List<ObjectId> getGruposIds() {
        return gruposIds;
    }

    public String getImpacto() {
        return impacto;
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

    public String getQrToken() {
        return qrToken;
    }

    public boolean isEliminada() {
        return eliminada;
    }
}
