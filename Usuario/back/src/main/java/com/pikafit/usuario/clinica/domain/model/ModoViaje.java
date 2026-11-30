package com.pikafit.usuario.clinica.domain.model;

/** Cómo llega el socio a la clínica. La clave es la que viaja en el JSON ("auto", "transporte", "pie"). */
public enum ModoViaje {
    AUTO("auto", "En auto"),
    TRANSPORTE("transporte", "Transporte público"),
    PIE("pie", "A pie");

    private final String clave;
    private final String nombre;

    ModoViaje(String clave, String nombre) {
        this.clave = clave;
        this.nombre = nombre;
    }

    public String clave() {
        return clave;
    }

    public String nombre() {
        return nombre;
    }
}
