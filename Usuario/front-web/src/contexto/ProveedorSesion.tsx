import { useCallback, useEffect, useMemo, useState, type ReactNode } from "react";
import { autenticacionServicio } from "@/servicios/autenticacionServicio";
import { alPerderChequeo, alVencerSesion, esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import type { PeticionInicioSesion, Socio } from "@/tipos/autenticacion";
import { SesionContexto, type EstadoSesion, type ValorSesion } from "./SesionContexto";

/** Padre de toda la app: guarda qué socio está conectado y lo comparte con cualquier pantalla. */
export function ProveedorSesion({ children }: { children: ReactNode }) {
  const [socio, setSocio] = useState<Socio | null>(null);
  const [estado, setEstado] = useState<EstadoSesion>(() =>
    autenticacionServicio.haySesionGuardada() ? "verificando" : "desconectado",
  );
  const [error, setError] = useState<ErrorApi | null>(null);
  const [sesionVencida, setSesionVencida] = useState(false);
  const [sesionCerrada, setSesionCerrada] = useState(false);
  const [intento, setIntento] = useState(0);

  // GET inicial: al abrir o recargar la página, recupera la sesión si hay un token guardado
  useEffect(() => {
    if (!autenticacionServicio.haySesionGuardada()) return;

    const controlador = new AbortController();

    async function recuperarSesion() {
      try {
        const conectado = await autenticacionServicio.obtenerSesion({ signal: controlador.signal });
        setSocio(conectado);
        setEstado("conectado");
      } catch (e) {
        if (esCancelacion(e)) return;
        const fallo = ErrorApi.desde(e);
        if (fallo.sinRespuesta || fallo.deServidor) {
          // El servidor no respondió: la sesión puede seguir siendo válida, se ofrece reintentar
          setError(fallo);
          setEstado("error");
        } else {
          // Sesión vencida o cuenta desactivada: se borra y se va al login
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
        setSocio(null);
        setEstado("desconectado");
        setSesionVencida(true);
      }),
    [],
  );

  const sesionAbierta = useCallback((conectado: Socio) => {
    setSocio(conectado);
    setEstado("conectado");
    setError(null);
    setSesionVencida(false);
    setSesionCerrada(false);
  }, []);

  const iniciarSesion = useCallback(
    async (datos: PeticionInicioSesion) => sesionAbierta(await autenticacionServicio.iniciarSesion(datos)),
    [sesionAbierta],
  );

  const iniciarConGoogle = useCallback(
    async (idToken: string) => sesionAbierta(await autenticacionServicio.iniciarConGoogle({ id_token: idToken })),
    [sesionAbierta],
  );

  const cerrarSesion = useCallback(async () => {
    try {
      await autenticacionServicio.cerrarSesion();
    } catch {
      // Aunque el back no responda, la sesión local ya se borró
    } finally {
      setSocio(null);
      setSesionCerrada(true);
      setEstado("desconectado");
    }
  }, []);

  const actualizarSocio = useCallback(async () => {
    try {
      setSocio(await autenticacionServicio.obtenerSesion());
    } catch {
      // Si falla, se queda con lo que ya sabía; una sesión vencida la maneja alVencerSesion
    }
  }, []);

  // Si el back cierra el espacio del socio (su chequeo ya no está completo), se piden de nuevo sus pendientes
  useEffect(() => alPerderChequeo(() => void actualizarSocio()), [actualizarSocio]);

  const reintentar = useCallback(() => {
    setError(null);
    setEstado("verificando");
    setIntento((n) => n + 1);
  }, []);

  const valor = useMemo<ValorSesion>(
    () => ({
      socio,
      estado,
      error,
      sesionVencida,
      sesionCerrada,
      iniciarSesion,
      iniciarConGoogle,
      sesionAbierta,
      cerrarSesion,
      actualizarSocio,
      reintentar,
    }),
    [
      socio,
      estado,
      error,
      sesionVencida,
      sesionCerrada,
      iniciarSesion,
      iniciarConGoogle,
      sesionAbierta,
      cerrarSesion,
      actualizarSocio,
      reintentar,
    ],
  );

  return <SesionContexto value={valor}>{children}</SesionContexto>;
}