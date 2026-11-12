package com.pikafit.usuario.resultado.api;

import java.time.LocalDate;

/**
 * Si el socio tiene resultados vigentes. vigenteHasta es null si nunca subió ninguno. mensaje es el texto listo
 * para mostrar en la app.
 */
public record EstadoResultados(Situacion situacion, LocalDate vigenteHasta, String mensaje) {

    public enum Situacion {
        /** Nunca subió resultados. */
        PENDIENTE,
        /** Sus últimos resultados siguen vigentes. */
        VIGENTE,
        /** Sus últimos resultados vencieron: debe subir unos nuevos. */
        VENCIDO
    }

    public boolean vigente() {
        return situacion == Situacion.VIGENTE;
    }
}
