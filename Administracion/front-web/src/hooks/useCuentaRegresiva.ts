import { useEffect, useState } from "react";

/** Segundos que faltan para llegar a `hasta` (marca de tiempo en ms). Se actualiza sola y no baja de 0. */
export function useCuentaRegresiva(hasta: number): number {
  const [ahora, setAhora] = useState(() => Date.now());

  useEffect(() => {
    const intervalo = setInterval(() => setAhora(Date.now()), 500);
    return () => clearInterval(intervalo);
  }, []);

  return Math.max(0, Math.ceil((hasta - ahora) / 1000));
}
