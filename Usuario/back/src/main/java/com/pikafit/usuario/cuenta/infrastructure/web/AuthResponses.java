package com.pikafit.usuario.cuenta.infrastructure.web;

import com.pikafit.usuario.cuenta.application.SesionEmitida;
import java.time.Instant;
import java.util.List;

/** Respuestas de la cuenta. */
final class AuthResponses {

    private AuthResponses() {
    }

    /** Permiso de un solo paso (crear o cambiar la contraseña) después de verificar el código. */
    record Autorizacion(String autorizacion) {
    }

    record Mensaje(String mensaje) {
    }

    record Sesion(
            String tokenAcceso,
            Instant accesoExpiraEn,
            String tokenRenovacion,
            Instant renovacionExpiraEn,
            EstadoSesion socio) {

        static Sesion de(SesionEmitida sesion) {
            return new Sesion(sesion.tokenAcceso(), sesion.accesoExpiraEn(), sesion.tokenRenovacion(),
                    sesion.renovacionExpiraEn(), EstadoSesion.de(sesion.estado()));
        }
    }

    /** Quién es y qué le falta hacer: la app muestra la pantalla del primer pendiente antes del inicio. */
    record EstadoSesion(String identificador, String nombres, String apellidos, String correo,
                        List<String> pendientes) {

        static EstadoSesion de(SesionEmitida.EstadoSesion estado) {
            return new EstadoSesion(estado.identificador(), estado.nombres(), estado.apellidos(), estado.correo(),
                    estado.pendientes());
        }
    }
}
