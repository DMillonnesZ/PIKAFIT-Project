import { useEffect, useRef, useState } from "react";
import { GOOGLE_MAPA_ID, GOOGLE_MAPAS_LLAVE } from "@/config/env";
import type { PuntoRuta } from "@/tipos/clinicas";
import { cargarGoogleMapas, siGoogleRechazaLaLlave } from "@/utils/googleMapas";
import estilos from "./MapaRuta.module.css";

interface Elementos {
  halo: google.maps.Polyline;
  ruta: google.maps.Polyline;
  clinica: google.maps.marker.AdvancedMarkerElement;
  partida: google.maps.marker.AdvancedMarkerElement;
}

interface Props {
  desde: PuntoRuta;
  hasta: PuntoRuta;
  /** "ubicacion": punto azul de "Mi ubicación" · "sede": marca de la sede. */
  origen: "ubicacion" | "sede";
  /** Puntos [latitud, longitud] de la ruta elegida; vacío si no se pudo calcular (solo se ven los marcadores). */
  trazo: [number, number][];
  /** Posición en vivo del socio: mueve el punto azul sin volver a encuadrar el mapa. */
  enVivo: { latitud: number; longitud: number } | null;
  /** Google no cargó o rechazó la llave: se muestra el otro mapa. */
  onFalla: () => void;
}

/** Mapa de Google con la ruta hasta la clínica (la ruta la calcula Google en el back). */
export function MapaGoogle({ desde, hasta, origen, trazo, enVivo, onFalla }: Props) {
  const contenedor = useRef<HTMLDivElement>(null);
  const [mapa, setMapa] = useState<google.maps.Map | null>(null);
  const elementos = useRef<Elementos | null>(null);
  const falla = useRef(onFalla);
  // Google no deja poner marcadores en un mapa que aún no tiene centro ni zoom: el mapa nace centrado en la clínica
  const centroInicial = useRef({ lat: hasta.latitud, lng: hasta.longitud });
  // La ruta llega de nuevo cada vez que se consulta: se compara por su contenido, no por ser otro arreglo
  const claveTrazo = JSON.stringify(trazo);

  useEffect(() => {
    falla.current = onFalla;
  }, [onFalla]);

  // Se crea una vez, cuando el script de Google está listo
  useEffect(() => {
    if (!GOOGLE_MAPAS_LLAVE) return;
    let vigente = true;
    const dejarDeEscuchar = siGoogleRechazaLaLlave(() => falla.current());
    cargarGoogleMapas(GOOGLE_MAPAS_LLAVE)
      .then(async () => {
        const { Map: MapaDeGoogle } = (await google.maps.importLibrary("maps")) as google.maps.MapsLibrary;
        await google.maps.importLibrary("marker");
        if (!vigente || !contenedor.current) return;
        setMapa(
          new MapaDeGoogle(contenedor.current, {
            center: centroInicial.current,
            zoom: 14,
            mapId: GOOGLE_MAPA_ID,
            colorScheme: "DARK",
            disableDefaultUI: true,
            zoomControl: true,
            clickableIcons: false,
            gestureHandling: "cooperative",
          }),
        );
      })
      .catch(() => {
        if (vigente) falla.current();
      });
    return () => {
      vigente = false;
      dejarDeEscuchar();
    };
  }, []);

  // Marcadores y líneas: se crean una sola vez y luego solo se actualizan (se mueven y se reescriben). Los marcadores
  // se ponen en el mapa recién cuando ya está encuadrado, y nunca se quitan: se van con el mapa al salir.
  useEffect(() => {
    if (!mapa) return;
    const colores = getComputedStyle(document.documentElement);
    const color = (token: string) => colores.getPropertyValue(token).trim();
    const linea = (token: string, grosor: number) =>
      new google.maps.Polyline({ map: mapa, clickable: false, strokeColor: color(token), strokeOpacity: 1, strokeWeight: grosor });
    // Con la llave rechazada (por ejemplo, la URL de la web no está permitida) Google falla al crear sus piezas:
    // en vez de romper la pantalla, se muestra el otro mapa
    let halo: google.maps.Polyline | null = null;
    let ruta: google.maps.Polyline | null = null;
    try {
      halo = linea("--color-primario-brillo", 12);
      ruta = linea("--color-primario", 5);
      elementos.current = {
        halo,
        ruta,
        clinica: new google.maps.marker.AdvancedMarkerElement({ zIndex: 400 }),
        partida: new google.maps.marker.AdvancedMarkerElement({ zIndex: 500 }),
      };
    } catch {
      elementos.current = null;
      falla.current();
    }
    return () => {
      halo?.setMap(null);
      ruta?.setMap(null);
      elementos.current = null;
    };
  }, [mapa]);

  // Al cambiar la ruta (otro modo o nueva ubicación): se redibuja y se encuadra. Si llega la misma ruta, no se toca
  useEffect(() => {
    const actuales = elementos.current;
    if (!mapa || !actuales) return;
    let alto: google.maps.MapsEventListener | null = null;
    try {
      const inicio = { lat: desde.latitud, lng: desde.longitud };
      const fin = { lat: hasta.latitud, lng: hasta.longitud };
      const camino = (JSON.parse(claveTrazo) as [number, number][]).map(([lat, lng]) => ({ lat, lng }));
      // Sin ruta calculada solo van los dos marcadores: una línea recta cruzaría casas y confundiría
      const trazado = camino.length > 1 ? camino : [];
      actuales.halo.setPath(trazado);
      actuales.ruta.setPath(trazado);

      actuales.clinica.position = fin;
      actuales.clinica.title = hasta.nombre;
      actuales.clinica.content = marca(
        `<span class="${estilos.pin}"><span class="${estilos.cruz}">${CRUZ}</span><span class="${estilos.pinNombre}">${escapar(hasta.nombre)}</span></span>`,
      );
      actuales.partida.position = inicio;
      actuales.partida.title = desde.nombre;
      actuales.partida.content = marca(
        origen === "ubicacion"
          ? `<span class="${estilos.yo}"><span class="${estilos.yoPunto}"></span><span class="${estilos.etiqueta}">Mi ubicación</span></span>`
          : `<span class="${estilos.yo}"><span class="${estilos.sedePunto}"></span><span class="${estilos.etiqueta}">${escapar(desde.nombre)}</span></span>`,
      );

      const limites = new google.maps.LatLngBounds();
      [inicio, fin, ...camino].forEach((punto) => limites.extend(punto));
      mapa.fitBounds(limites, 48);
      poner(actuales.clinica, mapa);
      poner(actuales.partida, mapa);
      // Si los puntos están muy cerca, no acercar de más
      alto = google.maps.event.addListenerOnce(mapa, "idle", () => {
        if ((mapa.getZoom() ?? 0) > 17) mapa.setZoom(17);
      });
    } catch {
      falla.current();
    }
    return () => {
      if (alto) google.maps.event.removeListener(alto);
    };
  }, [mapa, desde.latitud, desde.longitud, desde.nombre, hasta.latitud, hasta.longitud, hasta.nombre, origen, claveTrazo]);

  // El punto azul sigue al socio en tiempo real
  useEffect(() => {
    if (origen === "ubicacion" && enVivo && elementos.current) {
      try {
        elementos.current.partida.position = { lat: enVivo.latitud, lng: enVivo.longitud };
      } catch {
        // Google ya no responde: el otro mapa toma su lugar
      }
    }
  }, [enVivo, origen]);

  return (
    <div
      ref={contenedor}
      className={estilos.mapa}
      role="img"
      aria-label={`Mapa de la ruta desde ${desde.nombre} hasta ${hasta.nombre}`}
    />
  );
}

/** Pone el marcador en el mapa una sola vez. Si Google aún no puede dibujarlo, el mapa sigue sin ese marcador. */
function poner(marcador: google.maps.marker.AdvancedMarkerElement, mapa: google.maps.Map) {
  if (marcador.map === mapa) return;
  try {
    marcador.map = mapa;
  } catch {
    // Google no lo aceptó: la ruta y las indicaciones se siguen viendo
  }
}

/** Cruz de clínica para el marcador. */
const CRUZ =
  '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" ' +
  'stroke-linecap="round" aria-hidden="true"><path d="M12 5v14M5 12h14"/></svg>';

/** Google ancla el contenido por su centro inferior: una caja de 0×0 deja el punto exacto en la coordenada. */
function marca(html: string): HTMLElement {
  const ancla = document.createElement("div");
  ancla.className = estilos.ancla;
  ancla.innerHTML = html;
  return ancla;
}

/** Los nombres vienen del panel: se escapan antes de ponerlos en el HTML del marcador. */
function escapar(texto: string): string {
  return texto.replace(/[&<>"']/g, (c) => `&#${c.charCodeAt(0)};`);
}
