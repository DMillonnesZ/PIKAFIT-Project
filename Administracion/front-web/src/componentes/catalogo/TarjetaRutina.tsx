import type { CSSProperties } from "react";
import { IconoEstrella } from "@/componentes/ui/Iconos";
import type { Rutina } from "@/tipos/rutinas";
import { MedioEjercicio } from "./MedioEjercicio";
import estilos from "./TarjetaRutina.module.css";

interface Props {
  rutina: Rutina;
  onAbrir: () => void;
  retraso?: number;
}

/** Rutina en la grilla: su GIF o video, la sede, el nombre, duración · ejercicios · nivel y el objetivo. */
export function TarjetaRutina({ rutina, onAbrir, retraso = 0 }: Props) {
  const ejercicios = rutina.ejercicios.length;
  return (
    <button
      type="button"
      className={`${estilos.tarjeta} anim-entrar-arriba`}
      style={{ "--retraso": `${retraso}ms` } as CSSProperties}
      onClick={onAbrir}
    >
      <span className={estilos.marco}>
        <MedioEjercicio medio={rutina.portada} nombre={rutina.nombre} conEtiqueta />
        {rutina.destacada && (
          <span className={estilos.destacada} title="Rutina destacada">
            <IconoEstrella tamano={14} />
            <span className="solo-lectores">Destacada</span>
          </span>
        )}
      </span>
      <span className={estilos.cuerpo}>
        <span className={estilos.sede}>{rutina.sede?.nombre ?? "Sin sede"}</span>
        <span className={estilos.nombre} title={rutina.nombre}>
          {rutina.nombre}
        </span>
        <span className={estilos.datos}>
          {rutina.duracion_minutos} min · {ejercicios}{" "}
          {ejercicios === 1 ? "ejercicio" : "ejercicios"} · {rutina.nivel_texto}
        </span>
        <span className={estilos.pie}>
          <span className={estilos.objetivo}>{rutina.objetivo_texto}</span>
          {rutina.generando && <span className={estilos.generando}>Generando video…</span>}
        </span>
      </span>
    </button>
  );
}
