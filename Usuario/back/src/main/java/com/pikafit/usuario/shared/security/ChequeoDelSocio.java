package com.pikafit.usuario.shared.security;

/**
 * Lo implementa el módulo de la cuenta. Dice si el socio ya completó su chequeo general (atención en una clínica
 * afiliada y resultados vigentes, sin pendientes): solo entonces puede usar el espacio del socio.
 */
public interface ChequeoDelSocio {

    boolean completo(String cuentaId);
}
