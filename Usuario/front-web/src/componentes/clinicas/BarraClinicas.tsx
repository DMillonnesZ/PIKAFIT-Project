import { Casilla } from "@/componentes/ui/Casilla";
import { Desplegable } from "@/componentes/ui/Desplegable";
import { IconoBuscar, IconoCerrar, IconoChevron, IconoFiltro, IconoQr, IconoUbicacion } from "@/componentes/ui/Iconos";
import { useUbicacion } from "@/hooks/useUbicacion";
import estilos from "./BarraClinicas.module.css";

/** Desde dónde se miden las distancias: la ubicación del socio o su sede. */
export type Origen = "ubicacion" | "sede";

interface Props {
  busqueda: string;
  onBuscar: (texto: string) => void;
  origen: Origen;
  onOrigen: (origen: Origen) => void;
  conServicio: boolean;
  onConServicio: (conServicio: boolean) => void;
  /** Tiene una atención pedida: solo entonces se puede escanear el QR de recepción. */
  puedeEscanear: boolean;
  /** Ya está en la clínica: el botón del QR se resalta. */
  destacarQr: boolean;
  onEscanear: () => void;
}

/**
 * Barra sobre el carrusel de clínicas: buscador (nombre o distrito), desde dónde ordenar (cerca de mí o de mi sede),
 * filtros (solo las que atienden ahora) y el botón para escanear el QR de la recepción.
 */
export function BarraClinicas({
  busqueda,
  onBuscar,
  origen,
  onOrigen,
  conServicio,
  onConServicio,
  puedeEscanear,
  destacarQr,
  onEscanear,
}: Props) {
  const { estado, solicitar } = useUbicacion();
  const sinUbicacion = estado === "denegada" || estado === "no_disponible";
  const cercaDeMi = origen === "ubicacion" && !sinUbicacion;

  const opciones: { valor: Origen; texto: string; detalle: string; deshabilitada?: boolean }[] = [
    {
      valor: "ubicacion",
      texto: "Cerca de mí",
      detalle: sinUbicacion ? "Permite tu ubicación en el navegador para usarla" : "Desde donde estás ahora",
      deshabilitada: sinUbicacion,
    },
    { valor: "sede", texto: "Cerca de mi sede", detalle: "Desde la sede donde entrenas" },
  ];

  return (
    <div className={estilos.barra}>
      <label className={estilos.buscador}>
        <IconoBuscar tamano={18} />
        <span className="solo-lectores">Buscar clínica</span>
        <input
          type="search"
          value={busqueda}
          maxLength={80}
          placeholder="Buscar clínica o distrito…"
          onChange={(evento) => onBuscar(evento.target.value)}
        />
        {busqueda && (
          <button type="button" className={estilos.limpiar} onClick={() => onBuscar("")} aria-label="Borrar búsqueda">
            <IconoCerrar tamano={14} />
          </button>
        )}
      </label>

      <div className={estilos.controles}>
        <Desplegable
          etiqueta="Ordenar clínicas"
          boton={
            <>
              <IconoUbicacion tamano={16} />
              {cercaDeMi ? "Cerca de mí" : "Cerca de mi sede"}
              <span className={estilos.flechaAbajo}>
                <IconoChevron tamano={16} />
              </span>
            </>
          }
        >
          {(cerrar) =>
            opciones.map((opcion) => {
              const elegida = opcion.valor === "ubicacion" ? cercaDeMi : !cercaDeMi;
              return (
                <button
                  key={opcion.valor}
                  type="button"
                  className={`${estilos.opcion} ${elegida ? estilos.elegida : ""}`}
                  aria-pressed={elegida}
                  disabled={opcion.deshabilitada}
                  onClick={() => {
                    if (opcion.valor === "ubicacion" && estado === "sin_pedir") solicitar();
                    onOrigen(opcion.valor);
                    cerrar();
                  }}
                >
                  <span>{opcion.texto}</span>
                  <small>{opcion.detalle}</small>
                </button>
              );
            })
          }
        </Desplegable>

        <Desplegable
          etiqueta="Filtros"
          marcado={conServicio}
          boton={
            <>
              <IconoFiltro tamano={16} />
              Filtros
              {conServicio && <span className={estilos.contador}>1</span>}
            </>
          }
        >
          {() => (
            <div className={estilos.filtros}>
              <p className={estilos.tituloFiltro}>Disponibilidad</p>
              <Casilla marcada={conServicio} onCambiar={onConServicio}>
                Solo las que atienden ahora
              </Casilla>
            </div>
          )}
        </Desplegable>

        <button
          type="button"
          className={`${estilos.qr} ${destacarQr ? estilos.qrDestacado : ""}`}
          onClick={onEscanear}
          disabled={!puedeEscanear}
          aria-label="Escanear el QR de recepción"
          title={puedeEscanear ? "Escanear el QR de recepción" : "Pide tu atención en una clínica para escanear su QR"}
        >
          <IconoQr tamano={20} />
          <span className={estilos.textoQr}>Escanear QR</span>
        </button>
      </div>
    </div>
  );
}
