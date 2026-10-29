import { useRef } from "react";
import { NavLink } from "react-router-dom";
import {
  IconoChevronDerecha,
  IconoChevronIzquierda,
  IconoMenu,
  IconoSalir,
} from "@/componentes/ui/Iconos";
import type { GrupoMenu } from "@/constantes/menu";
import { useFundidoScroll } from "@/hooks/useFundidoScroll";
import estilos from "./BarraLateral.module.css";

interface Props {
  grupos: readonly GrupoMenu[];
  /** Escritorio: solo íconos. */
  oculta: boolean;
  /** Celular: el cajón está abierto sobre el contenido. */
  abiertaMovil: boolean;
  onAlternar: () => void;
  onCerrarMovil: () => void;
  onCerrarSesion: () => void;
}

/** Menú lateral del panel: se oculta a solo íconos en escritorio y se abre como cajón en el celular. */
export function BarraLateral({ grupos, oculta, abiertaMovil, onAlternar, onCerrarMovil, onCerrarSesion }: Props) {
  const refLista = useRef<HTMLDivElement>(null);
  const fundido = useFundidoScroll(refLista); // difumina el borde detrás del cual quedan opciones

  const clases = [estilos.barra, oculta && estilos.oculta, abiertaMovil && estilos.abiertaMovil]
    .filter(Boolean)
    .join(" ");

  return (
    <>
      <div
        className={`${estilos.velo} ${abiertaMovil ? estilos.veloVisible : ""}`}
        onClick={onCerrarMovil}
        aria-hidden="true"
      />

      <aside id="barra-lateral" className={clases}>
        <div className={estilos.superior}>
          <span className={estilos.logo} role="img" aria-label="PikaFit">
            <span aria-hidden="true">PIKA</span>
            <span aria-hidden="true" className={estilos.fit}>
              FIT
            </span>
          </span>
          <button
            type="button"
            className={estilos.alternar}
            onClick={onAlternar}
            aria-label={oculta ? "Mostrar el menú" : "Ocultar el menú"}
            aria-expanded={!oculta}
            aria-controls="barra-lateral"
          >
            {oculta ? <IconoMenu /> : <IconoChevronIzquierda />}
          </button>
        </div>

        <nav className={estilos.menu} aria-label="Menú principal">
          <div ref={refLista} className={estilos.lista} data-fundido={fundido}>
            {grupos.map(({ titulo, opciones }) => (
              <section key={titulo ?? "principal"} className={estilos.grupo} aria-label={titulo ?? undefined}>
                {titulo && (
                  <p className={estilos.tituloGrupo} aria-hidden="true">
                    {titulo}
                  </p>
                )}
                <ul className={estilos.opciones}>
                  {opciones.map(({ etiqueta, ruta, Icono, exacta }) => (
                    <li key={etiqueta}>
                      {ruta === undefined ? (
                        // Módulo aún no disponible: visible pero sin enlace
                        <span
                          className={`${estilos.opcion} ${estilos.proximamente}`}
                          aria-disabled="true"
                          title={`${etiqueta}: próximamente`}
                        >
                          <Icono />
                          <span className={estilos.etiqueta}>{etiqueta}</span>
                        </span>
                      ) : (
                        <NavLink
                          to={ruta}
                          end={exacta}
                          onClick={onCerrarMovil}
                          title={oculta ? etiqueta : undefined}
                          className={({ isActive }) => `${estilos.opcion} ${isActive ? estilos.activa : ""}`}
                        >
                          <Icono />
                          <span className={estilos.etiqueta}>{etiqueta}</span>
                          <span className={estilos.flecha}>
                            <IconoChevronDerecha tamano={16} />
                          </span>
                        </NavLink>
                      )}
                    </li>
                  ))}
                </ul>
              </section>
            ))}
          </div>

          <div className={estilos.separador}>
            <button
              type="button"
              className={`${estilos.opcion} ${estilos.salir}`}
              onClick={onCerrarSesion}
              title={oculta ? "Cerrar sesión" : undefined}
            >
              <IconoSalir />
              <span className={estilos.etiqueta}>Cerrar sesión</span>
            </button>
          </div>
        </nav>
      </aside>
    </>
  );
}
