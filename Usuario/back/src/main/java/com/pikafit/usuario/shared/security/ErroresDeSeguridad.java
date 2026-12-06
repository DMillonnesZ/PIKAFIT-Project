package com.pikafit.usuario.shared.security;

import com.pikafit.usuario.shared.exception.ChequeoPendienteException;
import com.pikafit.usuario.shared.exception.CuentaInactivaException;
import com.pikafit.usuario.shared.exception.NegocioException;
import com.pikafit.usuario.shared.exception.NoAutenticadoException;
import com.pikafit.usuario.shared.exception.SesionInvalidaException;
import com.pikafit.usuario.shared.exception.SinPermisoException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Los rechazos de la cadena de seguridad (sin sesión o sin permiso) pasan por el mismo manejador de errores que
 * el resto de la API, así responden con el formato único y no con la página por defecto de Spring.
 */
@Component
public class ErroresDeSeguridad implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final HandlerExceptionResolver resolutor;

    public ErroresDeSeguridad(@Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolutor) {
        this.resolutor = resolutor;
    }

    @Override
    public void commence(HttpServletRequest peticion, HttpServletResponse respuesta, AuthenticationException error) {
        // Sin token: "inicia sesión"; con token que no sirve: "tu sesión venció"; socio desactivado: aviso propio
        NegocioException traducido = switch (error) {
            case CuentaDesactivadaException desactivada -> new CuentaInactivaException();
            case InsufficientAuthenticationException sinToken -> new NoAutenticadoException();
            default -> new SesionInvalidaException();
        };
        resolutor.resolveException(peticion, respuesta, null, traducido);
    }

    @Override
    public void handle(HttpServletRequest peticion, HttpServletResponse respuesta, AccessDeniedException error) {
        // Chequeo general pendiente: aviso propio para que la app lo lleve de vuelta a las clínicas
        NegocioException traducido = error instanceof ChequeoPendienteDenegado ? new ChequeoPendienteException()
                : new SinPermisoException();
        resolutor.resolveException(peticion, respuesta, null, traducido);
    }
}
