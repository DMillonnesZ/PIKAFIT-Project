package com.pikafit.usuario.clinica.application.dto;

import com.pikafit.usuario.clinica.domain.model.Clinica;
import com.pikafit.usuario.clinica.domain.model.Coordenadas;
import com.pikafit.usuario.clinica.domain.model.Indicacion;
import com.pikafit.usuario.clinica.domain.model.ModoViaje;
import java.util.List;

/**
 * Cómo llegar a una clínica desde la ubicación del socio (o desde su sede): una opción por modo de viaje.
 *
 * @param origenNombre "Tu ubicación" o el nombre de la sede
 * @param mensaje      texto para mostrar debajo del título
 */
public record ComoLlegar(Clinica clinica, OrigenBusqueda origen, String origenNombre, Coordenadas desde,
                         Coordenadas hasta, String mensaje, List<Opcion> opciones) {

    /**
     * Una forma de llegar. Si no está disponible (sin ruta calculada), solo trae el enlace a Google Maps y el
     * mensaje que lo explica.
     */
    public record Opcion(ModoViaje modo, boolean disponible, Double distanciaMetros, Double duracionSegundos,
                         List<Coordenadas> trazo, List<Indicacion> indicaciones, String mapaUrl, String mensaje) {
    }
}
