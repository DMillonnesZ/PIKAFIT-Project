/**
 * Socio y su perfil. La colección "socios" la crea el panel (alta del socio); la app solo cambia los datos que el
 * socio puede editar de sí mismo: nombres, apellidos y teléfono. Nunca el correo, el DNI, la sede ni el plan.
 */
@ApplicationModule(displayName = "Socio")
package com.pikafit.usuario.socio;

import org.springframework.modulith.ApplicationModule;
