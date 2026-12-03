/**
 * Inteligencia artificial para el socio (Gemini): analiza los PDF de sus resultados médicos y, con el catálogo de
 * rutinas del gimnasio, le recomienda las que le convienen y le restringe las que podrían afectar su salud; el
 * catálogo de rutinas del gimnasio marcado con ese análisis; y el Coach IA de nutrición, que respeta esos cuidados. Lee "rutinas", "maquinas" y "opciones_maquina" del panel.
 * Colección propia: recomendaciones_socio (el último análisis de cada socio).
 */
@ApplicationModule(displayName = "Coach IA")
package com.pikafit.usuario.ia;

import org.springframework.modulith.ApplicationModule;
