package com.pikafit.usuario.sede.application.dto;

import com.pikafit.usuario.sede.domain.model.Sede;

/** Una sede en la lista del socio: si es la suya y si atiende en este momento. */
public record SedeDelGimnasio(Sede sede, boolean esMiSede, boolean abiertaAhora) {
}
