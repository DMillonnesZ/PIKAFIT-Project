import L from "leaflet";
import "leaflet/dist/leaflet.css";
import { useEffect, useRef } from "react";
import { MAPA_BASE } from "@/constantes/mapa";
import type { PuntoRuta } from "@/tipos/clinicas";
import estilos from "./MapaRuta.module.css";

interface Props {
  desde: PuntoRuta;
  hasta: PuntoRuta;
  /** "ubicacion": punto azul de "Mi ubicación" · "sede": marca de la sede. */
  origen: "ubicacion" | "sede";
  /** Puntos [latitud, longitud] de la ruta elegida; vacío si no se pudo calcular (solo se ven los marcadores). */
  trazo: [number, number][];
  /** Posición en vivo del socio: mueve el punto azul sin volver a encuadrar el mapa. */
  enVivo: { latitud: number; longitud: number } | null;
}

/** Mapa con la ruta hasta la clínica (Leaflet + OpenStreetMap). */
export function MapaRuta({ desde, hasta, origen, trazo, enVivo }: Props) {
  const contenedor = useRef<HTMLDivElement>(null);
  const mapa = useRef<L.Map | null>(null);
  const capaRuta = useRef<L.LayerGroup | null>(null);
  const marcaOrigen = useRef<L.Marker | null>(null);

  // Se crea una vez; al salir de la pantalla se destruye
  useEffect(() => {
    if (!contenedor.current) return;
    const nuevo = L.map(contenedor.current, { zoomControl: true, scrollWheelZoom: false });
    L.tileLayer(MAPA_BASE.teselas, { attribution: MAPA_BASE.creditos, maxZoom: 19 }).addTo(nuevo);
    capaRuta.current = L.layerGroup().addTo(nuevo);
    mapa.current = nuevo;
    return () => {
      nuevo.remove();
      mapa.current = null;
      capaRuta.current = null;
      marcaOrigen.current = null;
    };
  }, []);

  // Ruta, clínica y punto de partida: se redibujan y se encuadran al cambiar la ruta
  useEffect(() => {
    const actual = mapa.current;
    const capa = capaRuta.current;
    if (!actual || !capa) return;
    capa.clearLayers();

    const inicio = L.latLng(desde.latitud, desde.longitud);
    const fin = L.latLng(hasta.latitud, hasta.longitud);
    // Sin ruta calculada solo van los dos marcadores: una línea recta cruzaría casas y confundiría
    const puntos = trazo.length > 1 ? trazo.map(([lat, lng]) => L.latLng(lat, lng)) : [inicio, fin];
    if (trazo.length > 1) {
      L.polyline(puntos, { className: estilos.halo, interactive: false }).addTo(capa);
      L.polyline(puntos, { className: estilos.linea, interactive: false }).addTo(capa);
    }

    L.marker(fin, { icon: iconoClinica(hasta.nombre), keyboard: false, title: hasta.nombre }).addTo(capa);
    marcaOrigen.current = L.marker(inicio, {
      icon: origen === "ubicacion" ? iconoUbicacion() : iconoSede(desde.nombre),
      keyboard: false,
      title: desde.nombre,
      zIndexOffset: 500,
    }).addTo(capa);

    actual.fitBounds(L.latLngBounds([...puntos, inicio, fin]), { padding: [36, 36], maxZoom: 17 });
  }, [desde.latitud, desde.longitud, desde.nombre, hasta.latitud, hasta.longitud, hasta.nombre, origen, trazo]);

  // El punto azul sigue al socio en tiempo real
  useEffect(() => {
    if (origen === "ubicacion" && enVivo && marcaOrigen.current) {
      marcaOrigen.current.setLatLng([enVivo.latitud, enVivo.longitud]);
    }
  }, [enVivo, origen]);

  return (
    <div
      ref={contenedor}
      className={`${estilos.mapa} ${MAPA_BASE.oscurecer ? estilos.oscurecido : ""}`}
      role="img"
      aria-label={`Mapa de la ruta desde ${desde.nombre} hasta ${hasta.nombre}`}
    />
  );
}

function iconoUbicacion(): L.DivIcon {
  return L.divIcon({
    className: estilos.marca,
    html: `<span class="${estilos.yo}"><span class="${estilos.yoPunto}"></span><span class="${estilos.etiqueta}">Mi ubicación</span></span>`,
    iconSize: [0, 0],
  });
}

function iconoSede(nombre: string): L.DivIcon {
  return L.divIcon({
    className: estilos.marca,
    html: `<span class="${estilos.yo}"><span class="${estilos.sedePunto}"></span><span class="${estilos.etiqueta}">${escapar(nombre)}</span></span>`,
    iconSize: [0, 0],
  });
}

/** Cruz de clínica para el marcador (el SVG va dentro del HTML de Leaflet). */
const CRUZ =
  '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" ' +
  'stroke-linecap="round" aria-hidden="true"><path d="M12 5v14M5 12h14"/></svg>';

function iconoClinica(nombre: string): L.DivIcon {
  return L.divIcon({
    className: estilos.marca,
    html: `<span class="${estilos.pin}"><span class="${estilos.cruz}">${CRUZ}</span><span class="${estilos.pinNombre}">${escapar(nombre)}</span></span>`,
    iconSize: [0, 0],
  });
}

/** Los nombres vienen del panel: se escapan antes de ponerlos en el HTML del marcador. */
function escapar(texto: string): string {
  return texto.replace(/[&<>"']/g, (c) => `&#${c.charCodeAt(0)};`);
}
