import { useCallback, useEffect, useMemo, useState, type ReactNode } from "react";
import { metrosEntre } from "@/utils/distancia";
import { UbicacionContexto, type EstadoUbicacion, type Posicion, type ValorUbicacion } from "./UbicacionContexto";

/** Movimiento mínimo para mover el punto azul del mapa. */
const METROS_PUNTO = 10;
/** Movimiento mínimo para volver a pedir distancias y rutas al back. */
const METROS_CONSULTA = 100;

const OPCIONES_GPS: PositionOptions = { enableHighAccuracy: true, maximumAge: 15_000, timeout: 20_000 };

function estadoInicial(): EstadoUbicacion {
  if (typeof navigator === "undefined" || !("geolocation" in navigator)) return "no_disponible";
  // Con la API de permisos se sabe en un instante si ya lo había dado; sin ella, se trata como no pedido
  return "permissions" in navigator ? "verificando" : "sin_pedir";
}

/**
 * Sigue la ubicación del socio en tiempo real (web y celular) y la comparte con las pantallas del espacio del socio.
 * El permiso se pide solo cuando una pantalla la necesita (solicitar, en el detalle de la clínica); si el socio ya lo
 * había dado, se usa desde el inicio sin preguntar. Si cambia el permiso en el navegador, se adapta sola.
 */
export function ProveedorUbicacion({ children }: { children: ReactNode }) {
  const [estado, setEstado] = useState<EstadoUbicacion>(estadoInicial);
  const [posicion, setPosicion] = useState<Posicion | null>(null);
  const [posicionParaConsultar, setPosicionParaConsultar] = useState<Posicion | null>(null);
  const [intento, setIntento] = useState(0);
  // Una pantalla la pidió o el permiso ya estaba dado: recién entonces se lee el GPS
  const [activa, setActiva] = useState(false);

  useEffect(() => {
    if (!activa || !("geolocation" in navigator)) return;

    const alLeer = ({ coords }: GeolocationPosition) => {
      const nueva: Posicion = { latitud: coords.latitude, longitud: coords.longitude, precision: coords.accuracy };
      setEstado("activa");
      setPosicion((actual) => (actual && metrosEntre(actual, nueva) < METROS_PUNTO ? actual : nueva));
      setPosicionParaConsultar((actual) => (actual && metrosEntre(actual, nueva) < METROS_CONSULTA ? actual : nueva));
    };
    const alFallar = (error: GeolocationPositionError) => {
      if (error.code === error.PERMISSION_DENIED) {
        setEstado("denegada");
        setPosicion(null);
        setPosicionParaConsultar(null);
      } else {
        // Sin señal o tardó demasiado: se mantiene la última posición conocida, si la hay
        setEstado((actual) => (actual === "activa" ? actual : "no_disponible"));
      }
    };
    const vigilancia = navigator.geolocation.watchPosition(alLeer, alFallar, OPCIONES_GPS);
    return () => navigator.geolocation.clearWatch(vigilancia);
  }, [intento, activa]);

  // Si el socio cambia el permiso en el navegador, se vuelve a empezar sin recargar la página
  useEffect(() => {
    if (!navigator.permissions?.query) return;
    let permiso: PermissionStatus | null = null;
    const usarSiYaEstaPermitida = (estadoPermiso: PermissionStatus) => {
      if (estadoPermiso.state === "granted") {
        setActiva(true);
        setEstado((actual) => (actual === "sin_pedir" || actual === "verificando" ? "buscando" : actual));
      } else {
        const sinPermiso = estadoPermiso.state === "denied" ? "denegada" : "sin_pedir";
        setEstado((actual) => (actual === "verificando" ? sinPermiso : actual));
      }
    };
    const alCambiar = () => {
      if (permiso) usarSiYaEstaPermitida(permiso);
      setIntento((n) => n + 1);
    };
    navigator.permissions
      .query({ name: "geolocation" })
      .then((estadoPermiso) => {
        permiso = estadoPermiso;
        usarSiYaEstaPermitida(estadoPermiso);
        permiso.addEventListener("change", alCambiar);
      })
      .catch(() => setEstado((actual) => (actual === "verificando" ? "sin_pedir" : actual)));
    return () => permiso?.removeEventListener("change", alCambiar);
  }, []);

  const solicitar = useCallback(() => {
    if (!("geolocation" in navigator)) return;
    setActiva(true);
    setEstado((actual) => (actual === "sin_pedir" || actual === "verificando" ? "buscando" : actual));
  }, []);

  const valor = useMemo<ValorUbicacion>(
    () => ({ estado, posicion, posicionParaConsultar, solicitar }),
    [estado, posicion, posicionParaConsultar, solicitar],
  );

  return <UbicacionContexto value={valor}>{children}</UbicacionContexto>;
}
