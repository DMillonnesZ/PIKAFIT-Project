import type { DiaSemana, HorarioDia } from "@/tipos/clinicas";

export const DIAS_SEMANA: readonly { dia: DiaSemana; nombre: string; corto: string }[] = [
  { dia: "lunes", nombre: "Lunes", corto: "Lun" },
  { dia: "martes", nombre: "Martes", corto: "Mar" },
  { dia: "miercoles", nombre: "Miércoles", corto: "Mié" },
  { dia: "jueves", nombre: "Jueves", corto: "Jue" },
  { dia: "viernes", nombre: "Viernes", corto: "Vie" },
  { dia: "sabado", nombre: "Sábado", corto: "Sáb" },
  { dia: "domingo", nombre: "Domingo", corto: "Dom" },
];

/** Horario inicial de una clínica nueva: lunes a sábado de 8 a 18, domingo cerrado. */
export const HORARIO_INICIAL: HorarioDia[] = DIAS_SEMANA.map(({ dia }) => ({
  dia,
  abierto: dia !== "domingo",
  apertura: dia === "domingo" ? "" : "08:00",
  cierre: dia === "domingo" ? "" : "18:00",
}));

/** Topes de la guía (los mismos del back). */
export const MAXIMO_REQUISITOS = 15;
export const LARGO_REQUISITO = 120;
/** Primer paso fijo de toda guía (lo agrega el back; aquí solo se muestra como vista previa). */
export const PASO_QR = "Presenta tu QR de PikaFit en recepción.";
