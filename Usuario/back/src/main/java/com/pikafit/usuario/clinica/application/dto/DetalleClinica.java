package com.pikafit.usuario.clinica.application.dto;

import com.pikafit.usuario.clinica.domain.model.Clinica;
import java.util.List;

/** Todo lo que el socio ve de una clínica antes de ir: datos, horario, guía y cómo llegar. */
public record DetalleClinica(Clinica clinica, String horarioResumen, boolean abiertaAhora, List<String> guia,
                             String mapaUrl, Double distanciaKm) {
}
