import { useEffect, useRef, useState } from "react";
import { IconoCalendarioCheck } from "@/componentes/ui/Iconos";
import type { ClaveRango, FiltroRango, Opcion } from "@/tipos/reportes";
import estilos from "./SelectorRango.module.css";

interface Props {
  opciones: readonly Opcion<ClaveRango>[];
  valor: FiltroRango;
  onCambiar: (valor: FiltroRango) => void;
}

const hoy = () => {
  const fecha = new Date();
  const dos = (numero: number) => String(numero).padStart(2, "0");
  return `${fecha.getFullYear()}-${dos(fecha.getMonth() + 1)}-${dos(fecha.getDate())}`;
};

/** Botón "Rango de fechas" con los atajos y, en Personalizado, dos fechas. El back valida el rango. */
export function SelectorRango({ opciones, valor, onCambiar }: Props) {
  const [abierto, setAbierto] = useState(false);
  const [personal, setPersonal] = useState({ desde: valor.desde, hasta: valor.hasta });
  const [elegido, setElegido] = useState<ClaveRango>(valor.rango);
  const contenedor = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!abierto) return;
    const alPulsar = (evento: PointerEvent) => {
      if (!contenedor.current?.contains(evento.target as Node)) setAbierto(false);
    };
    const alTeclear = (evento: KeyboardEvent) => {
      if (evento.key === "Escape") setAbierto(false);
    };
    document.addEventListener("pointerdown", alPulsar);
    document.addEventListener("keydown", alTeclear);
    return () => {
      document.removeEventListener("pointerdown", alPulsar);
      document.removeEventListener("keydown", alTeclear);
    };
  }, [abierto]);

  const texto =
    valor.rango === "personalizado" && valor.desde && valor.hasta
      ? `${valor.desde.split("-").reverse().join("/")} – ${valor.hasta.split("-").reverse().join("/")}`
      : (opciones.find((opcion) => opcion.valor === valor.rango)?.texto ?? "Rango de fechas");
  const listoPersonal = Boolean(personal.desde && personal.hasta && personal.desde <= personal.hasta);

  function elegir(clave: ClaveRango) {
    setElegido(clave);
    if (clave !== "personalizado") {
      onCambiar({ rango: clave, desde: "", hasta: "" });
      setAbierto(false);
    }
  }

  return (
    <div className={estilos.selector} ref={contenedor}>
      <button
        type="button"
        className={estilos.boton}
        aria-haspopup="dialog"
        aria-expanded={abierto}
        onClick={() => {
          setElegido(valor.rango);
          setAbierto((actual) => !actual);
        }}
      >
        <IconoCalendarioCheck tamano={18} />
        <span>{texto}</span>
        <span className={estilos.flecha} aria-hidden="true" />
      </button>
      {abierto && (
        <div className={estilos.lista} role="dialog" aria-label="Rango de fechas">
          <ul>
            {opciones.map((opcion) => (
              <li key={opcion.valor}>
                <button
                  type="button"
                  className={`${estilos.opcion} ${elegido === opcion.valor ? estilos.elegida : ""}`}
                  aria-pressed={elegido === opcion.valor}
                  onClick={() => elegir(opcion.valor)}
                >
                  {opcion.texto}
                </button>
              </li>
            ))}
          </ul>
          {elegido === "personalizado" && (
            <div className={estilos.personalizado}>
              <label>
                Desde
                <input
                  type="date"
                  value={personal.desde}
                  max={personal.hasta || hoy()}
                  onChange={(evento) => setPersonal({ ...personal, desde: evento.target.value })}
                />
              </label>
              <label>
                Hasta
                <input
                  type="date"
                  value={personal.hasta}
                  min={personal.desde || undefined}
                  max={hoy()}
                  onChange={(evento) => setPersonal({ ...personal, hasta: evento.target.value })}
                />
              </label>
              <button
                type="button"
                className={estilos.aplicar}
                disabled={!listoPersonal}
                onClick={() => {
                  onCambiar({ rango: "personalizado", ...personal });
                  setAbierto(false);
                }}
              >
                Aplicar
              </button>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
