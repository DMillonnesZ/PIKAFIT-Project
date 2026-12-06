import { useCallback, useEffect, useMemo, useState, type ReactNode } from "react";
import { autenticacionServicio } from "@/servicios/autenticacionServicio";
import { alVencerSesion, esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import type { Administrador, PeticionInicioSesion } from "@/tipos/autenticacion";
import { SesionContexto, type EstadoSesion, type ValorSesion } from "./SesionContexto";

/** Padre de toda la app: guarda quién está conectado y lo comparte con cualquier pantalla. */
export function ProveedorSesion({ children }: { children: ReactNode }) {
  const [administrador, setAdministrador] = useState<Administrador | null>(null);
  const [estado, setEstado] = useState<EstadoSesion>(() =>
    autenticacionServicio.haySesionGuardada() ? "verificando" : "desconectado",
  );
  const [error, setError] = useState<ErrorApi | null>(null);
  const [sesionVencida, setSesionVencida] = useState(false);
  const [intento, setIntento] = useState(0);

  // GET inicial: al abrir o recargar la página, recupera la sesión si hay un token guardado
  useEffect(() => {
    if (!autenticacionServicio.haySesionGuardada()) return;

    const controlador = new AbortController();

    async function recuperarSesion() {
      try {
        const cuenta = await autenticacionServicio.obtenerSesion({ signal: controlador.signal });
        setAdministrador(cuenta);
        setEstado("conectado");
      } catch (e) {
        if (esCancelacion(e)) return;
        const fallo = ErrorApi.desde(e);
        if (fallo.sinRespuesta || fallo.deServidor) {
          // El servidor no respondió: la sesión puede seguir siendo válida, se ofrece reintentar
          setError(fallo);
          setEstado("error");
        } else {
          // Token vencido o cuenta desactivada: se borra y se va al login
          autenticacionServicio.olvidarSesion();
          setSesionVencida(fallo.status === 401);
          setEstado("desconectado");
        }
      }
    }

    void recuperarSesion();
    return () => controlador.abort();
  }, [intento]);

  // Si la sesión vence mientras se usa la app (el token ya no se pudo renovar)
  useEffect(
    () =>
      alVencerSesion(() => {
        setAdministrador(null);
        setEstado("desconectado");
        setSesionVencida(true);
      }),
    [],
  );

  const iniciarSesion = useCallback(async (datos: PeticionInicioSesion) => {
    const cuenta = await autenticacionServicio.iniciarSesion(datos);
    setAdministrador(cuenta);
    setEstado("conectado");
    setError(null);
    setSesionVencida(false);
  }, []);

  const cerrarSesion = useCallback(async () => {
    try {
      await autenticacionServicio.cerrarSesion();
    } catch {
      // Aunque el back no responda, la sesión local ya se borró
    } finally {
      setAdministrador(null);
      setEstado("desconectado");
    }
  }, []);

  const reintentar = useCallback(() => {
    setError(null);
    setEstado("verificando");
    setIntento((n) => n + 1);
  }, []);

  const valor = useMemo<ValorSesion>(
    () => ({ administrador, estado, error, sesionVencida, iniciarSesion, cerrarSesion, reintentar }),
    [administrador, estado, error, sesionVencida, iniciarSesion, cerrarSesion, reintentar],
  );

  return <SesionContexto value={valor}>{children}</SesionContexto>;
}