package com.pikafit.usuario.socio.api;

import java.time.LocalDate;

/** La membresía actual del socio, tal como la deja el panel al darlo de alta o renovarlo. */
public record PlanDelSocio(String planId, String planNombre, LocalDate fechaInicio, LocalDate fechaFin) {
}
