/**
 * Membresía del socio: la actual (con su estado y cuántos días le quedan) y el historial de planes que tomó. Las
 * colecciones "socios" y "membresias" son del panel: aquí solo se leen. Al vencer, la cuenta sigue activa y solo se
 * restringen funciones.
 */
@ApplicationModule(displayName = "Membresía")
package com.pikafit.usuario.membresia;

import org.springframework.modulith.ApplicationModule;
