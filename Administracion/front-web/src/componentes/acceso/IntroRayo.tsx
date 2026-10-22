import { useEffect, useState, type AnimationEvent } from "react";
import { marcarIntroVista } from "@/utils/intro";
import estilos from "./IntroRayo.module.css";
import { LogoPikafit } from "./LogoPikafit";

/** Tiempo mínimo de la intro antes de abrirse (ms). */
const DURACION_MINIMA = 1000;

interface Props {
  /** true cuando la app ya sabe si hay sesión: recién entonces la intro puede abrirse. */
  listo: boolean;
  /** La cortina empieza a abrirse: el padre monta la pantalla que queda detrás. */
  onAbrir: () => void;
  /** La cortina terminó de abrirse: el padre retira la intro. */
  onTerminar: () => void;
}

/**
 * Intro de carga: un rayo amarillo cruza la pantalla, aparece PIKAFIT
 * y la pantalla se abre como cortina por la línea del rayo.
 * Se salta con un clic o una tecla.
 */
export function IntroRayo({ listo, onAbrir, onTerminar }: Props) {
  const [minimoCumplido, setMinimoCumplido] = useState(false);
  const [saltada, setSaltada] = useState(false);
  const abriendo = listo && (minimoCumplido || saltada);

  useEffect(() => {
    marcarIntroVista();
    const temporizador = setTimeout(() => setMinimoCumplido(true), DURACION_MINIMA);
    const saltar = () => setSaltada(true);
    window.addEventListener("keydown", saltar);
    return () => {
      clearTimeout(temporizador);
      window.removeEventListener("keydown", saltar);
    };
  }, []);

  useEffect(() => {
    if (abriendo) onAbrir();
  }, [abriendo, onAbrir]);

  // Cuando la cortina derecha termina de abrirse, la intro ya no hace falta
  function terminarApertura(evento: AnimationEvent<HTMLDivElement>) {
    if (abriendo && evento.target === evento.currentTarget) onTerminar();
  }

  return (
    <div className={`${estilos.intro} ${abriendo ? estilos.abriendo : ""}`} onClick={() => setSaltada(true)}>
      <div className={`${estilos.cortina} ${estilos.izquierda}`} />
      <div className={`${estilos.cortina} ${estilos.derecha}`} onAnimationEnd={terminarApertura} />
      <span className={estilos.eje} aria-hidden="true">
        <span className={estilos.rayo} />
      </span>
      <div className={estilos.logo}>
        <LogoPikafit />
      </div>
      <p className="solo-lectores" role="status">
        Cargando PikaFit…
      </p>
    </div>
  );
}
