/**
 * Cuenta del socio en la app: activación con el código que llega al correo, contraseña, inicio de sesión (con
 * contraseña o con Google una vez activada), recuperación de la contraseña y sesiones.
 *
 * Colecciones propias: cuentas_socio y sesiones_socio (solo las escribe este back; el panel lee el estado de la
 * cuenta). solicitudes_codigo_socio la crea el panel (alta del socio y "Reenviar código") y aquí se atiende.
 */
@ApplicationModule(displayName = "Cuenta del socio")
package com.pikafit.usuario.cuenta;

import org.springframework.modulith.ApplicationModule;
