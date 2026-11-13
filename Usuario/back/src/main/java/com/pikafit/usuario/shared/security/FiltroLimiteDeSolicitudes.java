package com.pikafit.usuario.shared.security;

import com.pikafit.usuario.shared.exception.DemasiadasSolicitudesException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Rate limiting por IP en las rutas públicas de la cuenta (entrar, verificar códigos, pedir recuperación, renovar):
 * frena la fuerza bruta antes de llegar a la base. Se combina con el bloqueo temporal por cuenta del servicio.
 * Al pasarse responde 429 DEMASIADAS_SOLICITUDES con la cabecera Retry-After.
 */
class FiltroLimiteDeSolicitudes extends OncePerRequestFilter {

    private static final Logger SEGURIDAD = LoggerFactory.getLogger("seguridad");

    private final LimitadorDeSolicitudes limitador;
    private final HandlerExceptionResolver resolutor;
    private final Map<String, LimitadorDeSolicitudes.Limite> limitesPorRuta;

    FiltroLimiteDeSolicitudes(LimitadorDeSolicitudes limitador, HandlerExceptionResolver resolutor,
                              PropiedadesLimites propiedades) {
        this.limitador = limitador;
        this.resolutor = resolutor;
        LimitadorDeSolicitudes.Limite inicio = LimitadorDeSolicitudes.Limite.de(propiedades.inicioSesion());
        LimitadorDeSolicitudes.Limite verificacion = LimitadorDeSolicitudes.Limite.de(propiedades.verificacion());
        this.limitesPorRuta = Map.of(
                "/api/v1/auth/sesion", inicio,
                "/api/v1/auth/sesion/google", inicio,
                "/api/v1/auth/activacion/verificacion", verificacion,
                "/api/v1/auth/activacion", verificacion,
                "/api/v1/auth/recuperacion/verificacion", verificacion,
                "/api/v1/auth/recuperacion/contrasena", verificacion,
                "/api/v1/auth/recuperacion", LimitadorDeSolicitudes.Limite.de(propiedades.recuperacion()),
                "/api/v1/auth/sesion/renovacion", LimitadorDeSolicitudes.Limite.de(propiedades.renovacion()));
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest peticion) {
        return !"POST".equals(peticion.getMethod()) || !limitesPorRuta.containsKey(peticion.getRequestURI());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest peticion, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        String ruta = peticion.getRequestURI();
        String ip = peticion.getRemoteAddr();
        Duration espera = limitador.consumir(ruta + "|" + ip, limitesPorRuta.get(ruta));
        if (espera.isZero()) {
            cadena.doFilter(peticion, respuesta);
            return;
        }
        SEGURIDAD.warn("Demasiadas solicitudes a {} desde {}: se rechaza por {} s", ruta, ip, espera.toSeconds() + 1);
        respuesta.setHeader("Retry-After", String.valueOf(espera.toSeconds() + 1));
        resolutor.resolveException(peticion, respuesta, null, new DemasiadasSolicitudesException());
    }
}
