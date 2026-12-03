import { useCallback, useMemo, useState } from "react";
import { Outlet, useLocation } from "react-router-dom";
import type { ContextoRecuperacion, ModoFlujo } from "./contextoRecuperacion";

interface EstadoEntrada {
  /** Correo con el que se llegó (por ejemplo, desde el aviso "¡Activa tu cuenta!"). */
  correo?: string;
}

/**
 * Padre de los pasos de la recuperación o de la activación (estado elevado): guarda el correo y la autorización y
 * los pasa a cada paso por el contexto del Outlet. Cada paso solo se ocupa de su formulario y avisa con callbacks.
 */
export function FlujoRecuperacion({ modo = "recuperacion" }: { modo?: ModoFlujo }) {
  const { pathname, state } = useLocation();
  const [correo, setCorreo] = useState(() => (state as EstadoEntrada | null)?.correo ?? "");
  const [autorizacion, setAutorizacion] = useState<string | null>(null);

  const codigoEnviado = useCallback((nuevoCorreo: string) => {
    setCorreo(nuevoCorreo);
    setAutorizacion(null); // Un código nuevo invalida cualquier autorización anterior
  }, []);

  const codigoVerificado = useCallback((correoVerificado: string, nueva: string) => {
    setCorreo(correoVerificado);
    setAutorizacion(nueva);
  }, []);

  const contexto = useMemo<ContextoRecuperacion>(
    () => ({ modo, correo, autorizacion, codigoEnviado, codigoVerificado }),
    [modo, correo, autorizacion, codigoEnviado, codigoVerificado],
  );

  // Cada paso entra como página de libro; el padre no se vuelve a montar, así no pierde los datos
  return (
    <div key={pathname} className="anim-pagina-entrar">
      <Outlet context={contexto} />
    </div>
  );
}
