import { createContext } from "react";

/**
 * - verificando: al abrir, se revisa si el socio ya había dado el permiso (un instante)
 * - sin_pedir: ninguna pantalla la necesitó aún y el socio no la había permitido antes (no se le pregunta)
 * - buscando: se pidió el permiso o se espera la primera lectura del GPS
 * - activa: hay una posición y se sigue en tiempo real
 * - denegada: el socio no dio permiso (se usa su sede para medir distancias)
 * - no_disponible: el navegador no tiene ubicación o no logra obtenerla
 */
export type EstadoUbicacion = "verificando" | "sin_pedir" | "buscando" | "activa" | "denegada" | "no_disponible";

export interface Posicion {
  latitud: number;
  longitud: number;
  /** Margen de error en metros. */
  precision: number;
}

export interface ValorUbicacion {
  estado: EstadoUbicacion;
  /** Se actualiza cuando el socio se mueve unos metros: para el punto azul del mapa. */
  posicion: Posicion | null;
  /** Cambia solo al moverse más de 100 m: para volver a consultar distancias y rutas sin saturar al back. */
  posicionParaConsultar: Posicion | null;
  /** La pantalla necesita la ubicación (el mapa de "Cómo llegar"): si aún no hay permiso, el navegador lo pide. */
  solicitar: () => void;
}

export const UbicacionContexto = createContext<ValorUbicacion | null>(null);
