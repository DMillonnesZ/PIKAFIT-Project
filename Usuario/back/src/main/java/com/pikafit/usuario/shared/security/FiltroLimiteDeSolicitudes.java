package com.pikafit.usuario.shared.security;

import com.pikafit.usuario.shared.exception.DemasiadasSolicitudesException;
import com.pikafit.usuario.shared.web.RutasApi;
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
 * frena la fuerza bruta antes de llegar a la base. Se combina con el bloqueo temporal por correo del servicio.
 * Al pasarse responde 429 DEMASIADAS_SOLICITUDES con la cabecera Retry-After y deja un evento en eventos_seguridad
 * la primera vez en cada ventana (no uno por petición rechazada).
 */
class FiltroLimiteDeSolicitudes extends OncePerRequestFilter {

    private static final Logger SEGURIDAD = LoggerFactory.getLogger("seguridad");

    private final LimitadorDeSolicitudes limitador;
    private final HandlerExceptionResolver resolutor;
    private final EventosSeguridad eventos;
    private final Map<String, Zona> zonasPorRuta;

    /** Zona con su límite: el mismo nombre que usa el panel en eventos_seguridad. */
    private record Zona(String nombre, LimitadorDeSolicitudes.Limite limite) {
    }

    FiltroLimiteDeSolicitudes(LimitadorDeSolicitudes limitador, HandlerExceptionResolver resolutor,
                              PropiedadesLimites propiedades, EventosSeguridad eventos) {
        this.limitador = limitador;
        this.resolutor = resolutor;
        this.eventos = eventos;
        Zona inicio = new Zona("inicio_sesion", LimitadorDeSolicitudes.Limite.de(propiedades.inicioSesion()));
        Zona verificacion = new Zona("verificacion", LimitadorDeSolicitudes.Limite.de(propiedades.verificacion()));
        this.zonasPorRuta = Map.of(
                RutasApi.AUTH_SESION, inicio,
                RutasApi.AUTH_SESION_GOOGLE, inicio,
                RutasApi.AUTH_ACTIVACION_VERIFICACION, verificacion,
                RutasApi.AUTH_ACTIVACION, verificacion,
                RutasApi.AUTH_RECUPERACION_VERIFICACION, verificacion,
                RutasApi.AUTH_RECUPERACION_CONTRASENA, verificacion,
                RutasApi.AUTH_RECUPERACION,
                new Zona("recuperacion", LimitadorDeSolicitudes.Limite.de(propiedades.recuperacion())),
                RutasApi.AUTH_RENOVACION,
                new Zona("renovacion", LimitadorDeSolicitudes.Limite.de(propiedades.renovacion())));
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest peticion) {
        return !"POST".equals(peticion.getMethod()) || !zonasPorRuta.containsKey(peticion.getRequestURI());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest peticion, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        String ruta = peticion.getRequestURI();
        String ip = peticion.getRemoteAddr();
        Zona zona = zonasPorRuta.get(ruta);
        Duration espera = limitador.consumir(ruta + "|" + ip, zona.limite());
        if (espera.isZero()) {
            cadena.doFilter(peticion, respuesta);
            return;
        }
        SEGURIDAD.warn("Demasiadas solicitudes a {} desde {}: se rechaza por {} s", ruta, ip, espera.toSeconds() + 1);
        if (limitador.primeraVez("evento|" + ruta + "|" + ip, espera)) {
            eventos.limite(ip, zona.nombre());
        }
        respuesta.setHeader("Retry-After", String.valueOf(espera.toSeconds() + 1));
        resolutor.resolveException(peticion, respuesta, null, new DemasiadasSolicitudesException());
    }
}
