package com.pikafit.usuario.shared.util;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Enlaces de Google Maps que abren la ruta en Android (app de Maps) y en la web. */
public final class MapasGoogle {

    private MapasGoogle() {
    }

    /** Ruta hasta el punto marcado; sin punto, busca la dirección. */
    public static String ruta(Double latitud, Double longitud, String... direccion) {
        if (latitud != null && longitud != null) {
            return "https://www.google.com/maps/dir/?api=1&destination=" + latitud + "," + longitud;
        }
        String consulta = Stream.of(direccion).filter(parte -> parte != null && !parte.isBlank())
                .collect(Collectors.joining(", "));
        return "https://www.google.com/maps/search/?api=1&query=" + URLEncoder.encode(consulta, StandardCharsets.UTF_8);
    }

    /**
     * Ruta desde un punto hasta otro con el modo de viaje ya elegido.
     *
     * @param modo "driving", "transit" o "walking"
     */
    public static String ruta(double desdeLatitud, double desdeLongitud, double hastaLatitud, double hastaLongitud,
                              String modo) {
        return "https://www.google.com/maps/dir/?api=1&origin=" + desdeLatitud + "," + desdeLongitud
                + "&destination=" + hastaLatitud + "," + hastaLongitud + "&travelmode=" + modo;
    }
}
