import { useCallback, useEffect, useMemo, useState, type ReactNode } from "react";
import { metrosEntre } from "@/utils/distancia";
import { UbicacionContexto, type EstadoUbicacion, type Posicion, type ValorUbicacion } from "./UbicacionContexto";

/** Movimiento mínimo para mover el punto azul del mapa. */
const METROS_PUNTO = 10;
/** Movimiento mínimo para volver a pedir distancias y rutas al back. */
const METROS_CONSULTA = 100;

const OPCIONES_GPS: PositionOptions = { enableHighAccuracy: true, maximumAge: 15_000, timeout: 20_000 };

function estadoInicial(): EstadoUbicacion {
  return typeof navigator !== "undefined" && "geolocation" in navigator ? "buscando" : "no_disponible";
}

/**
 * Sigue la ubicación del socio en tiempo real (web y celular, con su permiso) y la comparte con las pantallas del
 * espacio del socio. Si el socio da el permiso después, en la configuración del navegador, empieza sola.
 */
export function ProveedorUbicacion({ children }: { children: ReactNode }) {
  const [estado, setEstado] = useState<EstadoUbicacion>(estadoInicial);
  const [posicion, setPosicion] = useState<Posicion | null>(null);
  const [posicionParaConsultar, setPosicionParaConsultar] = useState<Posicion | null>(null);
  const [intento, setIntento] = useState(0);

  useEffect(() => {
    if (!("geolocation" in navigator)) return;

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
  }, [intento]);

  // Si el socio cambia el permiso en el navegador, se vuelve a empezar sin recargar la página
  useEffect(() => {
    if (!navigator.permissions?.query) return;
    let permiso: PermissionStatus | null = null;
    const alCambiar = () => setIntento((n) => n + 1);
    navigator.permissions
      .query({ name: "geolocation" })
      .then((estadoPermiso) => {
        permiso = estadoPermiso;
        permiso.addEventListener("change", alCambiar);
      })
      .catch(() => undefined);
    return () => permiso?.removeEventListener("change", alCambiar);
  }, []);

  const reintentar = useCallback(() => {
    setEstado("buscando");
    setIntento((n) => n + 1);
  }, []);

  const valor = useMemo<ValorUbicacion>(
    () => ({ estado, posicion, posicionParaConsultar, reintentar }),
    [estado, posicion, posicionParaConsultar, reintentar],
  );

  return <UbicacionContexto value={valor}>{children}</UbicacionContexto>;
}
