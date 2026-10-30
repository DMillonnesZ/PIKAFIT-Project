import { NOMBRES_ROL } from "@/constantes/roles";
import { useSesion } from "@/hooks/useSesion";
import { primeraPalabra } from "@/utils/texto";

export function Inicio() {
  const { administrador } = useSesion();
  if (!administrador) return null;

  return (
    <section style={{ display: "grid", gap: 8 }}>
      <h1>Hola, {primeraPalabra(administrador.nombres)}</h1>
      <p style={{ color: "var(--color-texto-suave)" }}>{NOMBRES_ROL[administrador.rol]}</p>
    </section>
  );
}