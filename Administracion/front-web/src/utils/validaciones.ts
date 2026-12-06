/**
 * Validaciones de los campos del acceso y del personal. Cada función devuelve el mensaje que se muestra
 * en rojo debajo del campo, o undefined si el campo está bien.
 * Los textos coinciden con los del back; las reglas que solo conoce el back
 * (contraseña común o parecida al correo) llegan en su respuesta y se muestran en el mismo lugar.
 */
import { DIAS_SEMANA } from "@/constantes/clinicas";
import type { HorarioDia } from "@/tipos/clinicas";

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

// Personal (HU-007): mismas reglas que personal/api/serializers.py
const FORMATO_NOMBRE = /^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ' -]+$/;

/** campo: "nombres" o "apellidos" */
export function validarNombre(texto: string, campo: string): string | undefined {
  const limpio = texto.trim();
  if (!limpio) return `Ingresa los ${campo}.`;
  if (!FORMATO_NOMBRE.test(limpio)) return `Los ${campo} solo pueden tener letras, espacios, apóstrofos y guiones.`;
  if (limpio.length > 80) return `Los ${campo} pueden tener como máximo 80 caracteres.`;
  return undefined;
}

/** Mientras escribe: solo letras, espacios, apóstrofos y guiones, hasta 80 (igual que el back). */
export function soloNombre(texto: string): string {
  return texto.replace(/[^A-Za-zÁÉÍÓÚÜÑáéíóúüñ' -]/g, "").replace(/ {2,}/g, " ").slice(0, 80);
}

export function validarDni(dni: string): string | undefined {
  if (!dni.trim()) return "Ingresa el DNI.";
  if (!/^\d{8}$/.test(dni.trim())) return "El DNI tiene 8 dígitos.";
  return undefined;
}

// Sedes (HU-010): mismas reglas que sedes/api/serializers.py
const FORMATO_TELEFONO = /^\d{9}$/;

/** Texto obligatorio con tope de largo. mensaje: "Ingresa el nombre de la sede." */
export function validarTexto(texto: string, mensaje: string, maximo: number): string | undefined {
  const limpio = texto.trim();
  if (!limpio) return mensaje;
  if (limpio.length > maximo) return `Puede tener como máximo ${maximo} caracteres.`;
  return undefined;
}

/** Peruano de 9 dígitos; el +51 va aparte, los espacios, guiones y paréntesis no cuentan. */
export function validarTelefono(telefono: string, obligatorio: boolean): string | undefined {
  const limpio = telefono.replace(/[\s\-()]/g, "").replace(/^\+51/, "");
  if (!limpio) return obligatorio ? "Ingresa el teléfono principal." : undefined;
  if (!FORMATO_TELEFONO.test(limpio)) return "El teléfono debe tener 9 dígitos.";
  return undefined;
}

// Clínicas (HU-010): RUC con el dígito verificador de SUNAT (la misma regla de clinicas/dominio/ruc.py)
const PREFIJOS_RUC = ["10", "15", "16", "17", "20"];
const FACTORES_RUC = [5, 4, 3, 2, 7, 6, 5, 4, 3, 2];

export function validarRuc(ruc: string): string | undefined {
  const limpio = ruc.replace(/\s/g, "");
  if (!limpio) return "Ingresa el RUC.";
  if (!/^\d{11}$/.test(limpio) || !PREFIJOS_RUC.includes(limpio.slice(0, 2))) {
    return "Ingresa un RUC válido de 11 dígitos.";
  }
  const suma = FACTORES_RUC.reduce((total, factor, i) => total + Number(limpio[i]) * factor, 0);
  const resto = 11 - (suma % 11);
  const verificador = resto === 10 ? 0 : resto === 11 ? 1 : resto;
  return verificador === Number(limpio[10]) ? undefined : "Ingresa un RUC válido de 11 dígitos.";
}

// Horario por día de las clínicas (las mismas reglas de clinicas/api/serializers.py)
/** Problema del horario o undefined (las mismas reglas del back). */
export function validarHorario(horario: HorarioDia[]): string | undefined {
  if (!horario.some((dia) => dia.abierto)) return "Marca al menos un día de atención.";
  const mal = horario.find((dia) => dia.abierto && (!dia.apertura || !dia.cierre || dia.cierre <= dia.apertura));
  if (mal) {
    const nombre = DIAS_SEMANA.find((d) => d.dia === mal.dia)?.nombre.toLowerCase();
    return `El ${nombre} la hora de cierre debe ser después de la apertura.`;
  }
  return undefined;
}
