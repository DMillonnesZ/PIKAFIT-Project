import { Navigate, Outlet } from "react-router-dom";
import { useSesion } from "@/hooks/useSesion";
import { chequeoCompleto } from "@/utils/chequeo";
import { RUTAS } from "./rutas";

/**
 * Espacio del socio (coach, rutina, resultados, QR, comunicados y perfil): solo con el chequeo general completo.
 * Si abre una de esas URL antes (o sus resultados vencen o los borra), vuelve a las clínicas, donde ve qué le falta.
 * El back también lo exige: responde 403 CHEQUEO_PENDIENTE.
 */
export function RutaEspacio() {
  const { socio } = useSesion();

  if (!chequeoCompleto(socio)) {
    return <Navigate to={RUTAS.inicio} replace />;
  }

  return <Outlet />;
}
