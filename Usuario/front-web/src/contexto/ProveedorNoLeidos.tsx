import { useCallback, useEffect, useRef, useState, type ReactNode } from "react";
import { comunicadosServicio } from "@/servicios/comunicadosServicio";
import { sonarAviso } from "@/utils/sonido";
import { EVENTO_COMUNICADOS_NUEVOS, NoLeidosContexto } from "./NoLeidosContexto";

/** Cada cuánto se vuelve a contar mientras la web está abierta (y al volver a la pestaña). */
const CADA_MS = 60_000;

/**
 * Cuenta los comunicados no leídos para el número sobre la campana. Si el número sube (llegó uno nuevo), suena la
 * campanita. Al abrir Comunicados se marcan todos como vistos.
 */
export function ProveedorNoLeidos({ children }: { children: ReactNode }) {
  const [cantidad, setCantidad] = useState(0);
  // La primera cuenta no suena: son los que ya estaban
  const anterior = useRef<number | null>(null);

  const contar = useCallback(async () => {
    if (document.visibilityState !== "visible") return;
    try {
      const nueva = await comunicadosServicio.noLeidos();
      if (anterior.current !== null && nueva > anterior.current) sonarAviso();
      anterior.current = nueva;
      setCantidad(nueva);
    } catch {
      // Sin conexión: se vuelve a contar en la siguiente vuelta
    }
  }, []);

  useEffect(() => {
    const primera = window.setTimeout(() => void contar(), 0);
    const intervalo = window.setInterval(() => void contar(), CADA_MS);
    const alVolver = () => void contar();
    document.addEventListener("visibilitychange", alVolver);
    window.addEventListener(EVENTO_COMUNICADOS_NUEVOS, alVolver);
    return () => {
      window.clearTimeout(primera);
      window.clearInterval(intervalo);
      document.removeEventListener("visibilitychange", alVolver);
      window.removeEventListener(EVENTO_COMUNICADOS_NUEVOS, alVolver);
    };
  }, [contar]);

  const marcarVistos = useCallback(async () => {
    anterior.current = 0;
    setCantidad(0);
    try {
      await comunicadosServicio.marcarVistos();
    } catch {
      // Si no se pudo marcar, la siguiente cuenta los vuelve a mostrar
    }
  }, []);

  return <NoLeidosContexto.Provider value={{ cantidad, marcarVistos }}>{children}</NoLeidosContexto.Provider>;
}
