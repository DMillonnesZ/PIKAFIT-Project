/**
 * Resultados médicos del socio: los PDF de su chequeo general. Subirlos es obligatorio antes de entrar al inicio
 * de la app y solo los usa el asistente (LLM) para recomendar rutinas y nutrición. Nadie más los ve: ni el panel
 * ni otros socios. Se guardan en Mongo (GridFS, colecciones resultados_medicos.files y .chunks).
 */
@ApplicationModule(displayName = "Resultados médicos")
package com.pikafit.usuario.resultado;

import org.springframework.modulith.ApplicationModule;
