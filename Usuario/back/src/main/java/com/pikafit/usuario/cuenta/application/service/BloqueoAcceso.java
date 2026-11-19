package com.pikafit.usuario.cuenta.application.service;

import com.pikafit.usuario.cuenta.application.config.PropiedadesCuenta;
import com.pikafit.usuario.cuenta.application.exception.ErroresCuenta;
import com.pikafit.usuario.cuenta.domain.model.IntentosAcceso;
import com.pikafit.usuario.cuenta.domain.repository.IntentosAccesoRepository;
import com.pikafit.usuario.shared.security.EventosSeguridad;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Bloqueo temporal del inicio de sesión, igual que en el panel:
 * - intentos-acceso fallos seguidos con el mismo correo desde una IP: ese correo no entra desde esa IP durante
 *   "bloqueo". Quien prueba contraseñas desde su conexión no deja afuera al dueño de la cuenta.
 * - intentos-acceso-cuenta fallos con el mismo correo sumando todas las IP: no entra desde ninguna (frena a quien
 *   cambia de IP). Restablecer la contraseña con el código levanta los dos.
 * Cuenta también los correos sin cuenta o sin activar, para que la respuesta no revele cuáles existen.
 */
@Component
class BloqueoAcceso {

    private static final Logger SEGURIDAD = LoggerFactory.getLogger("seguridad");

    private final IntentosAccesoRepository intentos;
    private final EventosSeguridad eventos;
    private final PropiedadesCuenta propiedades;

    BloqueoAcceso(IntentosAccesoRepository intentos, EventosSeguridad eventos, PropiedadesCuenta propiedades) {
        this.intentos = intentos;
        this.eventos = eventos;
        this.propiedades = propiedades;
    }

    /** Fallos del correo desde la IP y en todas las IP; rechaza si alguno está bloqueado. */
    Registros comprobar(String correo, String ip, Instant ahora) {
        Registros registros = new Registros(
                intentos.buscar(correo, ip).orElseGet(() -> IntentosAcceso.nuevo(correo, ip)),
                intentos.buscar(correo, IntentosAcceso.TODAS_LAS_IP)
                        .orElseGet(() -> IntentosAcceso.nuevo(correo, IntentosAcceso.TODAS_LAS_IP)));
        if (registros.todos().stream().anyMatch(registro -> registro.bloqueado(ahora))) {
            SEGURIDAD.warn("Inicio de sesión rechazado: correo bloqueado temporalmente ({}, IP {})",
                    EventosSeguridad.enmascarar(correo), ip);
            throw bloqueado();
        }
        return registros;
    }

    /** Suma el fallo; si con este queda bloqueado (desde la IP o en todas), lo registra y lo rechaza. */
    ErroresCuenta.CredencialesInvalidas fallo(Registros registros, Instant ahora) {
        IntentosAcceso desdeIp = registros.desdeIp();
        String oculto = EventosSeguridad.enmascarar(desdeIp.getCorreo());
        boolean bloqueadoIp = desdeIp.fallo(propiedades.intentosAcceso(), propiedades.bloqueo(), ahora);
        boolean bloqueadoCuenta = registros.enTodas()
                .fallo(propiedades.intentosAccesoCuenta(), propiedades.bloqueo(), ahora);
        registros.todos().forEach(intentos::guardar);
        if (bloqueadoIp) {
            SEGURIDAD.warn("Correo bloqueado {} minutos desde la IP {} por {} intentos fallidos seguidos ({})",
                    propiedades.bloqueo().toMinutes(), desdeIp.getIp(), propiedades.intentosAcceso(), oculto);
            eventos.bloqueo(EventosSeguridad.Tipo.BLOQUEO_CORREO_IP, desdeIp.getIp(), desdeIp.getCorreo());
        }
        if (bloqueadoCuenta) {
            SEGURIDAD.warn("Correo bloqueado {} minutos en todas las IP por {} intentos fallidos ({})",
                    propiedades.bloqueo().toMinutes(), propiedades.intentosAccesoCuenta(), oculto);
            eventos.bloqueo(EventosSeguridad.Tipo.BLOQUEO_CORREO, desdeIp.getIp(), desdeIp.getCorreo());
        }
        if (bloqueadoIp || bloqueadoCuenta) {
            throw bloqueado();
        }
        return new ErroresCuenta.CredencialesInvalidas();
    }

    /** Inicio correcto o contraseña nueva: los fallos y bloqueos del correo ya no cuentan. */
    void levantar(String correo) {
        intentos.borrarDelCorreo(correo);
    }

    private static ErroresCuenta.IntentosAgotados bloqueado() {
        // Mismo mensaje para los dos bloqueos y exista o no la cuenta
        return new ErroresCuenta.IntentosAgotados(
                "Por seguridad bloqueamos el acceso unos minutos. Espera e inténtalo de nuevo, o restablece tu "
                + "contraseña.");
    }

    record Registros(IntentosAcceso desdeIp, IntentosAcceso enTodas) {
        List<IntentosAcceso> todos() {
            return List.of(desdeIp, enTodas);
        }

        boolean hayFallos() {
            return desdeIp.getUltimoFallo() != null || enTodas.getUltimoFallo() != null;
        }
    }
}
