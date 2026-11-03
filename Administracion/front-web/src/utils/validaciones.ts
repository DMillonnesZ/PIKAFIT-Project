/**
 * Validaciones de los campos del acceso y del personal. Cada función devuelve el mensaje que se muestra
 * en rojo debajo del campo, o undefined si el campo está bien.
 * Los textos coinciden con los del back; las reglas que solo conoce el back
 * (contraseña común o parecida al correo) llegan en su respuesta y se muestran en el mismo lugar.
 */

const FORMATO_CORREO = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export function validarCorreo(correo: string): string | undefined {
  const limpio = correo.trim();
  if (!limpio) return "Ingresa tu correo electrónico.";
  if (!FORMATO_CORREO.test(limpio)) return "Ingresa un correo electrónico válido.";
  return undefined;
}

export function validarContrasena(contrasena: string): string | undefined {
  if (!contrasena) return "Ingresa tu contraseña.";
  return undefined;
}

export function validarNuevaContrasena(contrasena: string): string | undefined {
  if (!contrasena) return "Ingresa la nueva contraseña.";
  if (contrasena.length < 8) return "La contraseña debe tener al menos 8 caracteres.";
  if (/^\d+$/.test(contrasena)) return "La contraseña no puede tener solo números.";
  return undefined;
}

export function validarConfirmacion(confirmacion: string, contrasena: string): string | undefined {
  if (!confirmacion) return "Confirma la nueva contraseña.";
  if (confirmacion !== contrasena) return "Las contraseñas no coinciden.";
  return undefined;
}

export function validarCodigo(codigo: string): string | undefined {
  if (!codigo) return "Ingresa el código que recibiste por correo.";
  if (!/^\d{6}$/.test(codigo)) return "El código tiene 6 dígitos.";
  return undefined;
}

// Personal (HU-007): mismas reglas que personal/serializers.py
const FORMATO_NOMBRE = /^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ' -]+$/;

/** campo: "nombres" o "apellidos" */
export function validarNombre(texto: string, campo: string): string | undefined {
  const limpio = texto.trim();
  if (!limpio) return `Ingresa los ${campo}.`;
  if (!FORMATO_NOMBRE.test(limpio)) return `Los ${campo} solo pueden tener letras, espacios, apóstrofos y guiones.`;
  if (limpio.length > 80) return `Los ${campo} pueden tener como máximo 80 caracteres.`;
  return undefined;
}

export function validarDni(dni: string): string | undefined {
  if (!dni.trim()) return "Ingresa el DNI.";
  if (!/^\d{8}$/.test(dni.trim())) return "El DNI tiene 8 dígitos.";
  return undefined;
}
