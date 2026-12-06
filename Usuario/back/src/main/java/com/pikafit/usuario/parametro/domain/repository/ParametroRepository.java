package com.pikafit.usuario.parametro.domain.repository;

import java.util.Optional;

/** Puerto: el valor que guardó el administrador para un parámetro (vacío si nunca lo cambió). */
public interface ParametroRepository {

    Optional<Integer> valorGuardado(String clave);
}
