package com.pikafit.usuario.clinica.domain.model;

import java.util.Locale;

/** Un punto en el mapa (grados decimales, como los guarda el panel y los da el GPS del celular). */
public record Coordenadas(double latitud, double longitud) {

    private static final double RADIO_TIERRA_KM = 6371.0088;

    /** Distancia en línea recta (fórmula de haversine). Para unos kilómetros en la ciudad basta y sobra. */
    public double distanciaKm(Coordenadas otra) {
        double lat1 = Math.toRadians(latitud);
        double lat2 = Math.toRadians(otra.latitud);
        double dLat = lat2 - lat1;
        double dLon = Math.toRadians(otra.longitud - longitud);
        double a = Math.pow(Math.sin(dLat / 2), 2) + Math.cos(lat1) * Math.cos(lat2) * Math.pow(Math.sin(dLon / 2), 2);
        return 2 * RADIO_TIERRA_KM * Math.asin(Math.min(1, Math.sqrt(a)));
    }

    /** Lo que ve el socio: "850 m" o "2.3 km". */
    public static String texto(double km) {
        if (km < 1) {
            return Math.max(10, Math.round(km * 100) * 10) + " m";
        }
        return String.format(Locale.ROOT, "%.1f km", km);
    }
}
