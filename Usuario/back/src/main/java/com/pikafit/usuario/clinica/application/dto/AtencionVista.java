package com.pikafit.usuario.clinica.application.dto;

import java.time.Instant;

/**
 * La solicitud de atención con lo que muestra la app: la clínica, el estado ("pendiente" o "atendida"), hasta
 * cuándo vale y el texto que le indica qué hacer.
 *
 * @param enLaClinica true si la ubicación del socio está en la clínica (a pocos metros); null si no la envió
 */
public record AtencionVista(String codigo, String clinicaIdentificador, String clinicaNombre, String estado,
                            Instant creadaEn, Instant venceEn, Instant atendidaEn, String mensaje,
                            Boolean enLaClinica) {
}
