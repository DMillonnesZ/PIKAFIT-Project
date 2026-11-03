import { useCallback, useMemo, useState } from "react";
import { Outlet, useLocation } from "react-router-dom";
import type { RespuestaRecuperacion, RespuestaVerificacion } from "@/tipos/autenticacion";
import type { ContextoRecuperacion, ModoFlujo } from "./contextoRecuperacion";

/**
 * Padre de los pasos de la recuperación o de la activación de una cuenta nueva (estado elevado): guarda el correo,
 * los tiempos y la autorización, y los pasa a cada paso por el contexto del Outlet.
 * Cada paso solo se ocupa de su formulario y avisa al padre con callbacks.
 */
export function FlujoRecuperacion({ modo = "recuperacion" }: { modo?: ModoFlujo }) {
  const { pathname } = useLocation();
  const [correo, setCorreo] = useState("");
  const [vigenciaMinutos, setVigenciaMinutos] = useState(10);
  const [reenvioDisponibleEn, setReenvioDisponibleEn] = useState(0);
  const [token, setToken] = useState<string | null>(null);

  const codigoEnviado = useCallback((nuevoCorreo: string, respuesta: RespuestaRecuperacion) => {
    setCorreo(nuevoCorreo);
    setVigenciaMinutos(Math.round(respuesta.vigencia_segundos / 60));
    setReenvioDisponibleEn(Date.now() + respuesta.reenvio_segundos * 1000);
    setToken(null); // Un código nuevo invalida cualquier autorización anterior
  }, []);

  const codigoVerificado = useCallback((respuesta: RespuestaVerificacion) => {
    setToken(respuesta.token_restablecimiento);
  }, []);

  const contexto = useMemo<ContextoRecuperacion>(
    () => ({ modo, correo, vigenciaMinutos, reenvioDisponibleEn, token, codigoEnviado, codigoVerificado }),
    [modo, correo, vigenciaMinutos, reenvioDisponibleEn, token, codigoEnviado, codigoVerificado],
  );

  // Cada paso entra como página de libro; el padre no se vuelve a montar, así no pierde los datos
  return (
    <div key={pathname} className="anim-pagina-entrar">
      <Outlet context={contexto} />
    </div>
  );
}
