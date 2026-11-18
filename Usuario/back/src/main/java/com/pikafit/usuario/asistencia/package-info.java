/**
 * Asistencia al gimnasio: el pase del socio. La app muestra un QR "pikafit:pase:<token>" que dura 60 segundos y sirve
 * una sola vez; el lector de la sede lo lee en el panel, que registra la asistencia.
 *
 * Colección propia: pases_socio (solo guarda el hash del token; Mongo la limpia sola con un índice TTL). El panel la
 * lee y marca el pase como usado; las asistencias las guarda el panel en su colección "asistencias".
 */
@ApplicationModule(displayName = "Asistencia")
package com.pikafit.usuario.asistencia;

import org.springframework.modulith.ApplicationModule;
