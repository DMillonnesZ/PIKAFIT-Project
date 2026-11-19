package com.pikafit.usuario.clinica.application.dto;

/** Desde dónde se midieron las distancias de las clínicas cercanas. */
public enum OrigenBusqueda {
    /** El GPS del celular del socio. */
    UBICACION,
    /** La sede del socio (no compartió su ubicación). */
    SEDE,
    /** Ni ubicación ni sede con punto en el mapa: se listan las clínicas sin distancia. */
    SIN_UBICACION
}
