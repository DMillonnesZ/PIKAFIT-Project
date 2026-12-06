package com.pikafit.usuario.cuenta.application.exception;

import com.pikafit.usuario.shared.exception.NegocioException;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;

/** Errores propios de la cuenta. Mismos códigos que el panel donde aplica (CREDENCIALES_INVALIDAS, …). */
public final class ErroresCuenta {

    private ErroresCuenta() {
    }

    /** Genérico: no revela si falló el correo o la contraseña. */
    public static class CredencialesInvalidas extends NegocioException {
        public CredencialesInvalidas() {
            super(HttpStatus.UNAUTHORIZED, "CREDENCIALES_INVALIDAS", "El correo o la contraseña son incorrectos.");
        }
    }

    public static class CuentaNoActivada extends NegocioException {
        public CuentaNoActivada() {
            super(HttpStatus.CONFLICT, "CUENTA_NO_ACTIVADA", "Tu cuenta aún no está activada. Elige \"Activar "
                    + "cuenta\" e ingresa el código que te enviamos por correo.");
        }
    }

    public static class NoRegistrado extends NegocioException {
        public NoRegistrado() {
            super(HttpStatus.NOT_FOUND, "NO_REGISTRADO",
                    "Tu correo no está registrado en PikaFit. Acércate a tu sede para inscribirte.");
        }
    }

    /** Código equivocado o inexistente: no dice si el correo existe. */
    public static class CodigoInvalido extends NegocioException {
        public CodigoInvalido(String mensaje) {
            super(HttpStatus.BAD_REQUEST, "CODIGO_INVALIDO_O_VENCIDO",
                    "El código no es válido o ya venció. Revisa tu correo.", Map.of("codigo", List.of(mensaje)));
        }
    }

    /** El código era el correcto pero venció (solo se dice si quien pregunta tiene el código). */
    public static class CodigoVencido extends NegocioException {
        public CodigoVencido(String mensaje) {
            super(HttpStatus.CONFLICT, "CODIGO_VENCIDO", mensaje);
        }
    }

    public static class IntentosAgotados extends NegocioException {
        public IntentosAgotados(String mensaje) {
            super(HttpStatus.TOO_MANY_REQUESTS, "INTENTOS_AGOTADOS", mensaje);
        }
    }

    public static class GoogleInvalido extends NegocioException {
        public GoogleInvalido() {
            super(HttpStatus.UNAUTHORIZED, "GOOGLE_INVALIDO",
                    "No pudimos verificar tu cuenta de Google. Inténtalo de nuevo.");
        }
    }
}
