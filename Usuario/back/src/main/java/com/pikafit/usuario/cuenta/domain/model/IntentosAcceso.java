package com.pikafit.usuario.cuenta.domain.model;

import java.time.Duration;
import java.time.Instant;

/**
 * Fallos de inicio de sesión de un correo desde una IP, o en todas las IP (ip vacía). Lleva la regla del bloqueo
 * temporal: tras "máximo" fallos dentro de la ventana, ese correo no entra desde esa IP (o desde ninguna) hasta que
 * pase la ventana. Existe también para correos sin cuenta, así el bloqueo no revela qué correos están registrados.
 */
public class IntentosAcceso {

    /** IP de los registros que suman los fallos del correo desde cualquier IP. */
    public static final String TODAS_LAS_IP = "";

    private final String correo;
    private final String ip;
    private int fallidos;
    private Instant ultimoFallo;
    private Instant bloqueadoHasta;
    // Desde aquí el registro ya no cuenta para nada: Mongo lo borra solo (índice TTL)
    private Instant expira;

    private IntentosAcceso(String correo, String ip) {
        this.correo = correo;
        this.ip = ip;
    }

    public static IntentosAcceso nuevo(String correo, String ip) {
        return new IntentosAcceso(correo, ip);
    }

    public static IntentosAcceso restaurar(String correo, String ip, int fallidos, Instant ultimoFallo,
                                           Instant bloqueadoHasta, Instant expira) {
        IntentosAcceso intentos = new IntentosAcceso(correo, ip);
        intentos.fallidos = fallidos;
        intentos.ultimoFallo = ultimoFallo;
        intentos.bloqueadoHasta = bloqueadoHasta;
        intentos.expira = expira;
        return intentos;
    }

    public boolean bloqueado(Instant ahora) {
        return bloqueadoHasta != null && bloqueadoHasta.isAfter(ahora);
    }

    /** Suma un fallo (los de fuera de la ventana ya no cuentan); devuelve true si con este queda bloqueado. */
    public boolean fallo(int maximo, Duration ventana, Instant ahora) {
        if (ultimoFallo == null || ultimoFallo.plus(ventana).isBefore(ahora)) {
            fallidos = 0;
        }
        fallidos++;
        ultimoFallo = ahora;
        expira = ahora.plus(ventana);
        if (fallidos < maximo) {
            return false;
        }
        bloqueadoHasta = ahora.plus(ventana);
        fallidos = 0;
        return true;
    }

    public String getCorreo() {
        return correo;
    }

    public String getIp() {
        return ip;
    }

    public int getFallidos() {
        return fallidos;
    }

    public Instant getUltimoFallo() {
        return ultimoFallo;
    }

    public Instant getBloqueadoHasta() {
        return bloqueadoHasta;
    }

    public Instant getExpira() {
        return expira;
    }
}
