/**
 * Cuenta del socio en la app: activación con el código que llega al correo, contraseña, inicio de sesión (con
 * contraseña o con Google una vez activada), recuperación de la contraseña y sesiones.
 *
 * Colecciones propias: cuentas_socio, sesiones_socio e intentos_acceso_socio (solo las escribe este back; el panel
 * lee el estado de la cuenta). solicitudes_codigo_socio la crea el panel (alta del socio y "Reenviar código") y
 * aquí se atiende. En eventos_seguridad (del panel) solo agrega los bloqueos y límites por IP superados.
 */
@ApplicationModule(displayName = "Cuenta del socio")
package com.pikafit.usuario.cuenta;

import org.springframework.modulith.ApplicationModule;
