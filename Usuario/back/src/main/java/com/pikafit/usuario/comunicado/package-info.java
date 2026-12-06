/**
 * Comunicados del gimnasio para el socio: los publicados para todas las sedes o para la suya. La colección
 * "comunicados" es del panel: aquí solo se lee. Los que el panel publica con "Avisar al celular" (notificar) la web
 * y la app los consultan para mostrarlos como notificación del sistema (sin servicio de push externo).
 *
 * Colección propia: lecturas_comunicados (hasta cuándo vio cada socio sus comunicados, para el número de no leídos).
 */
@ApplicationModule(displayName = "Comunicados")
package com.pikafit.usuario.comunicado;

import org.springframework.modulith.ApplicationModule;
