package com.pikafit.usuario.shared.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Cuenta solicitudes por clave (alcance + IP) en ventanas fijas de tiempo. Vive en memoria: alcanza para una
 * instancia; si un día se levantan varias detrás de un balanceador, se cambia por Redis sin tocar el filtro.
 */
@Component
public class LimitadorDeSolicitudes {

    private final Map<String, Ventana> ventanas = new ConcurrentHashMap<>();
    private final Clock reloj;

    public LimitadorDeSolicitudes(Clock reloj) {
        this.reloj = reloj;
    }

    /** Suma una solicitud; si pasa el límite devuelve cuánto falta para que se libere, si no, Duration.ZERO. */
    public Duration consumir(String clave, Limite limite) {
        Instant ahora = Instant.now(reloj);
        Ventana ventana = ventanas.compute(clave, (llave, actual) ->
                actual == null || !actual.vigente(ahora) ? new Ventana(ahora.plus(limite.periodo()), 1)
                        : new Ventana(actual.fin(), actual.cantidad() + 1));
        return ventana.cantidad() > limite.cantidad() ? Duration.between(ahora, ventana.fin()) : Duration.ZERO;
    }

    /** true solo la primera vez que se pide para esa clave mientras dura el periodo (avisar sin repetir). */
    public boolean primeraVez(String clave, Duration periodo) {
        return consumir(clave, new Limite(1, periodo)).isZero();
    }

    /** Limpia las ventanas que ya vencieron para que la memoria no crezca. */
    @Scheduled(fixedDelay = 600_000)
    void limpiar() {
        Instant ahora = Instant.now(reloj);
        ventanas.values().removeIf(ventana -> !ventana.vigente(ahora));
    }

    private record Ventana(Instant fin, int cantidad) {
        boolean vigente(Instant ahora) {
            return fin.isAfter(ahora);
        }
    }

    /** "10/min" → 10 solicitudes por minuto. */
    public record Limite(int cantidad, Duration periodo) {

        public static Limite de(String texto) {
            String[] partes = texto.strip().toLowerCase(Locale.ROOT).split("/");
            if (partes.length != 2) {
                throw new IllegalArgumentException("Límite inválido (usa cantidad/periodo, por ejemplo 10/min): " + texto);
            }
            Duration periodo = switch (partes[1]) {
                case "sec", "s", "second" -> Duration.ofSeconds(1);
                case "min", "m", "minute" -> Duration.ofMinutes(1);
                case "hour", "h" -> Duration.ofHours(1);
                case "day", "d" -> Duration.ofDays(1);
                default -> throw new IllegalArgumentException("Periodo inválido en el límite: " + texto);
            };
            return new Limite(Integer.parseInt(partes[0]), periodo);
        }
    }
}
