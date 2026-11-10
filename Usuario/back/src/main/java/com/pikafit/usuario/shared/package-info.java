/**
 * Piezas transversales que usan todos los módulos: configuración, seguridad y errores. No contiene reglas del
 * negocio. Es un módulo abierto: los demás pueden usar sus subpaquetes.
 */
@ApplicationModule(displayName = "Compartido", type = ApplicationModule.Type.OPEN)
package com.pikafit.usuario.shared;

import org.springframework.modulith.ApplicationModule;
