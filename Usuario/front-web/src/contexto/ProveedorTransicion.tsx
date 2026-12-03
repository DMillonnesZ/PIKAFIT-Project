import { useCallback, useMemo, useState, type ReactNode } from "react";
import { useNavigate } from "react-router-dom";
import { TransicionPixeles } from "@/componentes/ui/TransicionPixeles";
import { TransicionContexto, type ValorTransicion } from "./TransicionContexto";

/**
 * Transición en pixeles entre pantallas del socio. Vive en el marco del espacio del socio para que la pantalla siga
 * tapada mientras cambia la página de debajo.
 */
export function ProveedorTransicion({ children }: { children: ReactNode }) {
  const navegar = useNavigate();
  const [destino, setDestino] = useState<string | null>(null);

  // Si ya hay una en curso, se ignora la nueva
  const irConPixeles = useCallback((ruta: string) => setDestino((actual) => actual ?? ruta), []);
  const alCubrir = useCallback(() => {
    if (!destino) return;
    navegar(destino);
    window.scrollTo(0, 0);
  }, [destino, navegar]);
  const alTerminar = useCallback(() => setDestino(null), []);

  const valor = useMemo<ValorTransicion>(() => ({ irConPixeles, enCurso: destino !== null }), [irConPixeles, destino]);

  return (
    <TransicionContexto.Provider value={valor}>
      {children}
      {destino && <TransicionPixeles onCubierta={alCubrir} onTerminar={alTerminar} />}
    </TransicionContexto.Provider>
  );
}
