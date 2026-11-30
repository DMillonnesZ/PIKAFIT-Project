package com.pikafit.usuario.clinica.domain.service;

import com.pikafit.usuario.clinica.domain.model.Coordenadas;
import com.pikafit.usuario.clinica.domain.model.Indicacion;
import com.pikafit.usuario.clinica.domain.model.Maniobra;
import com.pikafit.usuario.clinica.domain.model.ModoViaje;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Convierte las maniobras de una ruta en indicaciones en español, como las de un GPS:
 * "Desde tu ubicación, toma Avenida Arequipa en dirección sur", "Gira a la derecha en Avenida José Pardo",
 * "En el óvalo, toma la segunda salida", "Llegas a Clínica Miraflores, a tu izquierda".
 * Si el servicio ya trae la indicación redactada (Google), se usa tal cual y aquí solo se elige su icono.
 */
public final class Indicaciones {

    private static final String[] RUMBOS = {"norte", "noreste", "este", "sureste", "sur", "suroeste", "oeste",
        "noroeste"};
    private static final String[] ORDINALES = {"primera", "segunda", "tercera", "cuarta", "quinta", "sexta",
        "séptima", "octava"};
    private static final Map<String, String> GIROS = Map.of(
            "right", "gira a la derecha",
            "left", "gira a la izquierda",
            "slight right", "gira ligeramente a la derecha",
            "slight left", "gira ligeramente a la izquierda",
            "sharp right", "gira bruscamente a la derecha",
            "sharp left", "gira bruscamente a la izquierda",
            "straight", "sigue recto",
            "uturn", "da la vuelta en U");
    private static final Map<String, String> LADOS = Map.of(
            "right", "a la derecha", "slight right", "a la derecha", "sharp right", "a la derecha",
            "left", "a la izquierda", "slight left", "a la izquierda", "sharp left", "a la izquierda");

    private Indicaciones() {
    }

    /**
     * @param desde   "Desde tu ubicación" o "Desde tu sede"
     * @param destino nombre de la clínica, para la llegada
     */
    public static List<Indicacion> de(List<Maniobra> maniobras, ModoViaje modo, String desde, String destino) {
        List<Indicacion> indicaciones = new ArrayList<>();
        String viaAnterior = null;
        double acumulado = 0;  // tramos que solo siguen por la misma vía: se suman a la indicación anterior
        for (Maniobra maniobra : maniobras) {
            String via = limpiar(maniobra.via());
            if (!indicaciones.isEmpty() && maniobra.instruccion() == null
                    && siguePorLaMismaVia(maniobra, via, viaAnterior)) {
                acumulado += maniobra.distanciaMetros();
                indicaciones.set(indicaciones.size() - 1, conDistancia(indicaciones.getLast(), acumulado));
                continue;
            }
            Indicacion indicacion = indicacion(maniobra, via, modo, desde, destino);
            acumulado = maniobra.distanciaMetros();
            indicaciones.add(conDistancia(indicacion, "arrive".equals(maniobra.tipo()) ? 0 : acumulado));
            viaAnterior = via;
        }
        return List.copyOf(indicaciones);
    }

    /** "8 min", "1 h", "1 h 25 min". Siempre redondea hacia arriba: mejor llegar antes que tarde. */
    public static String duracionTexto(double segundos) {
        long minutos = Math.max(1, (long) Math.ceil(segundos / 60));
        if (minutos < 60) {
            return minutos + " min";
        }
        long horas = minutos / 60;
        long resto = minutos % 60;
        return resto == 0 ? horas + " h" : horas + " h " + resto + " min";
    }

    /** "850 m", "2.4 km". */
    public static String distanciaTexto(double metros) {
        return Coordenadas.texto(metros / 1000);
    }

    private static boolean siguePorLaMismaVia(Maniobra maniobra, String via, String viaAnterior) {
        boolean recto = maniobra.modificador() == null || "straight".equals(maniobra.modificador());
        boolean soloSigue = "new name".equals(maniobra.tipo()) || "continue".equals(maniobra.tipo())
                || "notification".equals(maniobra.tipo()) || "use lane".equals(maniobra.tipo());
        return soloSigue && recto && (via == null || via.equals(viaAnterior));
    }

    private static Indicacion indicacion(Maniobra maniobra, String via, ModoViaje modo, String desde,
                                         String destino) {
        String tipo = maniobra.tipo() == null ? "" : maniobra.tipo();
        String modificador = maniobra.modificador();
        if (maniobra.instruccion() != null && !"arrive".equals(tipo)) {
            return new Indicacion(maniobra.instruccion(), null, iconoRedactada(tipo, modificador));
        }
        return switch (tipo) {
            case "depart" -> new Indicacion(salida(via, modo, desde, maniobra.rumbo()), null, "salida");
            case "arrive" -> new Indicacion(llegada(destino, modificador), null, "llegada");
            case "roundabout", "rotary" -> new Indicacion(
                    "En el óvalo, toma la " + ordinal(maniobra.salida()) + " salida" + hacia(via), null, "ovalo");
            case "exit roundabout", "exit rotary" -> new Indicacion("Sal del óvalo" + por(via), null, "ovalo");
            case "roundabout turn" -> new Indicacion(
                    "En el óvalo, " + giro(modificador) + en(via), null, icono(modificador));
            case "end of road" -> new Indicacion(
                    "Al final de la vía, " + giro(modificador) + en(via), null, icono(modificador));
            case "fork" -> new Indicacion(
                    "En la bifurcación, mantente " + lado(modificador) + por(via), null, icono(modificador));
            case "merge" -> new Indicacion("Incorpórate" + (via == null ? "" : " a " + via), null,
                    icono(modificador));
            case "on ramp" -> new Indicacion("Toma el acceso" + (via == null ? "" : " a " + via), null,
                    icono(modificador));
            case "off ramp" -> new Indicacion("Toma la salida" + hacia(via), null, icono(modificador));
            case "turn" -> new Indicacion(mayuscula(giro(modificador)) + en(via), null, icono(modificador));
            default -> continuar(via, modificador);
        };
    }

    private static Indicacion continuar(String via, String modificador) {
        if ("uturn".equals(modificador)) {
            return new Indicacion("Da la vuelta en U" + por(via), null, "vuelta");
        }
        if (modificador == null || "straight".equals(modificador)) {
            return new Indicacion(via == null ? "Sigue recto" : "Continúa por " + via, null, "recto");
        }
        return new Indicacion("Continúa " + lado(modificador) + por(via), null, icono(modificador));
    }

    private static String salida(String via, ModoViaje modo, String desde, Integer rumbo) {
        String direccion = rumbo == null ? "" : " en dirección " + rumbo(rumbo);
        if (modo == ModoViaje.PIE) {
            return desde + ", camina" + por(via) + direccion + ".";
        }
        return desde + (via == null ? ", avanza" : ", toma " + via) + direccion + ".";
    }

    private static String llegada(String destino, String modificador) {
        String lugar = "Llegas a " + destino;
        if (modificador == null) {
            return lugar + ".";
        }
        return switch (modificador) {
            case "right", "slight right", "sharp right" -> lugar + ", a tu derecha.";
            case "left", "slight left", "sharp left" -> lugar + ", a tu izquierda.";
            case "straight" -> lugar + ", al frente.";
            default -> lugar + ".";
        };
    }

    private static String giro(String modificador) {
        return modificador == null ? "continúa" : GIROS.getOrDefault(modificador, "continúa");
    }

    private static String lado(String modificador) {
        return modificador == null ? "recto" : LADOS.getOrDefault(modificador, "recto");
    }

    /** Icono de una indicación que ya viene redactada: la redacción es del servicio, el icono es de la app. */
    private static String iconoRedactada(String tipo, String modificador) {
        return switch (tipo) {
            case "depart" -> "salida";
            case "roundabout", "rotary" -> "ovalo";
            case "transit" -> "bus";
            case "walk" -> "caminar";
            default -> "uturn".equals(modificador) ? "vuelta" : icono(modificador);
        };
    }

    private static String icono(String modificador) {
        if (modificador == null) {
            return "recto";
        }
        if (modificador.endsWith("right")) {
            return "derecha";
        }
        if (modificador.endsWith("left")) {
            return "izquierda";
        }
        return "uturn".equals(modificador) ? "vuelta" : "recto";
    }

    static String rumbo(int grados) {
        int sector = (int) Math.round(Math.floorMod(grados, 360) / 45.0) % 8;
        return RUMBOS[sector];
    }

    private static String ordinal(Integer salida) {
        if (salida == null || salida < 1) {
            return "siguiente";
        }
        return salida <= ORDINALES.length ? ORDINALES[salida - 1] : salida + ".ª";
    }

    private static String en(String via) {
        return via == null ? "" : " en " + via;
    }

    private static String por(String via) {
        return via == null ? "" : " por " + via;
    }

    private static String hacia(String via) {
        return via == null ? "" : " hacia " + via;
    }

    private static String mayuscula(String texto) {
        return Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
    }

    private static String limpiar(String via) {
        return via == null || via.isBlank() ? null : via.strip();
    }

    /** Cada indicación es una oración: termina en punto. */
    private static Indicacion conDistancia(Indicacion indicacion, double metros) {
        String texto = indicacion.texto().endsWith(".") ? indicacion.texto() : indicacion.texto() + ".";
        return new Indicacion(texto, metros >= 1 ? distanciaTexto(metros) : null, indicacion.icono());
    }
}
