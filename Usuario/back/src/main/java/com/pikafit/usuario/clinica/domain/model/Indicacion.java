package com.pikafit.usuario.clinica.domain.model;

/**
 * Una indicación lista para mostrar: "Gira a la derecha en Avenida José Pardo", "650 m".
 *
 * @param icono "salida", "recto", "derecha", "izquierda", "vuelta", "ovalo" o "llegada"
 * @param distanciaTexto lo que se recorre después de la indicación (null en la llegada)
 */
public record Indicacion(String texto, String distanciaTexto, String icono) {
}
