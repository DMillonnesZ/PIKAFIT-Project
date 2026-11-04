import { useEffect, useRef, useState } from "react";
import { IconoUbicacion } from "@/componentes/ui/Iconos";
import { GOOGLE_MAPS_API_KEY, GOOGLE_MAPS_MAP_ID } from "@/config/env";
import { CENTRO_POR_DEFECTO } from "@/constantes/sedes";
import {
  aCoordenadas,
  alRechazarClave,
  cargarGoogleMaps,
  claveFueRechazada,
  enlaceGoogleMaps,
  type Coordenadas,
  type MapaGoogle,
  type MarcadorGoogle,
} from "@/utils/googleMaps";
import estilos from "./MapaUbicacion.module.css";

interface Props {
  posicion: Coordenadas | null;
  /** Con onCambiar el mapa es editable: un clic marca el punto y el marcador se puede arrastrar. */
  onCambiar?: (posicion: Coordenadas) => void;
  /** Texto para el lector de pantalla. */
  titulo: string;
}

type Estado = "cargando" | "listo" | "sin-clave" | "clave-rechazada" | "error";

const ZOOM_CIUDAD = 12;
const ZOOM_CALLE = 17;

/**
 * Mapa de Google con el punto de la sede. Si falta la clave, Google la rechaza o no hay internet, muestra un aviso
 * en lugar del mapa: el resto del formulario sigue funcionando y la ubicación es opcional.
 */
export function MapaUbicacion({ posicion, onCambiar, titulo }: Props) {
  const contenedor = useRef<HTMLDivElement>(null);
  const mapa = useRef<MapaGoogle | null>(null);
  const marcador = useRef<MarcadorGoogle | null>(null);
  const alCambiar = useRef(onCambiar);
  const [estado, setEstado] = useState<Estado>(() =>
    !GOOGLE_MAPS_API_KEY ? "sin-clave" : claveFueRechazada() ? "clave-rechazada" : "cargando",
  );
  const [intento, setIntento] = useState(0);
  const editable = onCambiar !== undefined;
  const posicionInicial = useRef(posicion);

  useEffect(() => {
    alCambiar.current = onCambiar;
  });

  // Crea el mapa una sola vez (o al reintentar)
  useEffect(() => {
    if (!GOOGLE_MAPS_API_KEY || !contenedor.current || claveFueRechazada()) return;
    let vigente = true;
    const quitarOyente = alRechazarClave(() => setEstado("clave-rechazada"));

    cargarGoogleMaps(GOOGLE_MAPS_API_KEY)
      .then(({ Map, AdvancedMarkerElement, PinElement }) => {
        if (!vigente || !contenedor.current) return;
        const inicial = posicionInicial.current;
        const nuevoMapa = new Map(contenedor.current, {
          center: inicial ?? CENTRO_POR_DEFECTO,
          zoom: inicial ? ZOOM_CALLE : ZOOM_CIUDAD,
          mapId: GOOGLE_MAPS_MAP_ID,
          colorScheme: "DARK",
          disableDefaultUI: true,
          zoomControl: true,
          fullscreenControl: true,
          clickableIcons: false,
          gestureHandling: "cooperative",
        });
        // Pin con los colores de la marca
        const pin = new PinElement({ background: "#fcf400", borderColor: "#111111", glyphColor: "#111111" });
        const nuevoMarcador = new AdvancedMarkerElement({
          map: inicial ? nuevoMapa : null,
          position: inicial,
          content: pin,
          gmpDraggable: editable,
          title: titulo,
        });
        if (editable) {
          nuevoMapa.addListener("click", ({ latLng }) => {
            if (!latLng) return;
            const punto = aCoordenadas(latLng);
            nuevoMarcador.position = punto;
            nuevoMarcador.map = nuevoMapa;
            alCambiar.current?.(punto);
          });
          nuevoMarcador.addEventListener("gmp-dragend", () => {
            if (nuevoMarcador.position) alCambiar.current?.(aCoordenadas(nuevoMarcador.position));
          });
        }
        mapa.current = nuevoMapa;
        marcador.current = nuevoMarcador;
        setEstado("listo");
      })
      .catch(() => {
        if (vigente) setEstado("error");
      });

    return () => {
      vigente = false;
      quitarOyente();
      if (marcador.current) marcador.current.map = null;
      mapa.current = null;
      marcador.current = null;
    };
    // El mapa no se vuelve a crear al cambiar la posición: eso lo hace el efecto de abajo
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [intento]);

  // La posición cambió desde fuera (búsqueda, dirección escrita o "Quitar ubicación"): se mueve o se quita el marcador
  useEffect(() => {
    const actual = marcador.current;
    if (!actual || !mapa.current) return;
    if (!posicion) {
      actual.map = null;
      return;
    }
    const enMapa = actual.position ? aCoordenadas(actual.position) : null;
    if (enMapa?.lat !== posicion.lat || enMapa.lng !== posicion.lng || !actual.map) {
      actual.position = posicion;
      actual.map = mapa.current;
      mapa.current.panTo(posicion);
      mapa.current.setZoom(ZOOM_CALLE);
    }
  }, [posicion]);

  if (estado === "sin-clave" || estado === "clave-rechazada" || estado === "error") {
    // Mensaje simple: los detalles técnicos (clave, servicios) no se muestran en la interfaz
    const textos = {
      "sin-clave": { titulo: "El mapa no está disponible", detalle: "Puedes guardar la sede sin marcar su ubicación." },
      "clave-rechazada": { titulo: "No se pudo cargar el mapa", detalle: "Inténtalo más tarde." },
      error: { titulo: "No se pudo cargar el mapa", detalle: "Revisa tu conexión a internet." },
    }[estado];
    return (
      <div className={estilos.aviso}>
        <IconoUbicacion tamano={28} />
        <p className={estilos.tituloAviso}>{textos.titulo}</p>
        <p className={estilos.detalleAviso}>{textos.detalle}</p>
        {estado === "error" && (
          <button
            type="button"
            className={estilos.reintentar}
            onClick={() => {
              setEstado("cargando");
              setIntento((valor) => valor + 1);
            }}
          >
            Reintentar
          </button>
        )}
        {posicion && (
          <a className={estilos.enlace} href={enlaceGoogleMaps(posicion)} target="_blank" rel="noreferrer">
            Ver el punto guardado
          </a>
        )}
      </div>
    );
  }

  return (
    <div className={estilos.marco}>
      <div ref={contenedor} className={estilos.mapa} role="region" aria-label={titulo} />
      {estado === "cargando" && (
        <div className={estilos.cargando} role="status">
          <span className={`${estilos.spinner} anim-girar`} aria-hidden="true" />
          Cargando el mapa…
        </div>
      )}
      {estado === "listo" && editable && !posicion && (
        <p className={estilos.pista}>Haz clic para marcar la sede</p>
      )}
    </div>
  );
}
