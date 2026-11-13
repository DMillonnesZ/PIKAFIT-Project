package com.pikafit.usuario.parametro.api;

/**
 * Parámetros del panel que usa la app. La clave y el valor por defecto son los mismos de parametros/catalogo.py
 * del panel: si allí cambia un valor por defecto, se cambia también aquí.
 */
public enum Parametro {

    /** Días antes del vencimiento en que la membresía pasa a "por vencer". */
    DIAS_AVISO_VENCIMIENTO("dias_aviso_vencimiento_membresia", 7),
    /** Distancia máxima desde el socio para mostrarle clínicas cercanas. */
    CLINICAS_RADIO_KM("clinicas_radio_busqueda_km", 10),
    /** Cantidad máxima de clínicas en la lista de cercanas. */
    CLINICAS_MAXIMO("clinicas_maximo_resultados", 5),
    /** Tamaño máximo de cada archivo que se sube (MB). */
    ARCHIVO_TAMANO_MAXIMO_MB("archivo_tamano_maximo_mb", 10),
    /** Días que los resultados médicos del socio se consideran vigentes. */
    RESULTADOS_VIGENCIA_DIAS("resultados_medicos_vigencia_dias", 90);

    private final String clave;
    private final int porDefecto;

    Parametro(String clave, int porDefecto) {
        this.clave = clave;
        this.porDefecto = porDefecto;
    }

    public String clave() {
        return clave;
    }

    public int porDefecto() {
        return porDefecto;
    }
}
