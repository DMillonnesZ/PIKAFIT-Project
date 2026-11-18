package com.pikafit.usuario.clinica.infrastructure.web.dto.response;

import com.pikafit.usuario.clinica.application.dto.AtencionVista;
import java.time.Instant;

/** La solicitud de atención: estado "pendiente" o "atendida" y el mensaje listo para mostrar. */
public record AtencionResponse(String codigo, ClinicaAtencion clinica, String estado, Instant creadaEn,
                               Instant venceEn, Instant atendidaEn, String mensaje) {

    public record ClinicaAtencion(String identificador, String nombre) {
    }

    public static AtencionResponse de(AtencionVista vista) {
        return new AtencionResponse(vista.codigo(),
                new ClinicaAtencion(vista.clinicaIdentificador(), vista.clinicaNombre()), vista.estado(),
                vista.creadaEn(), vista.venceEn(), vista.atendidaEn(), vista.mensaje());
    }
}
