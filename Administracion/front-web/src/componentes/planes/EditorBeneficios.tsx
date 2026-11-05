import { useId, useState } from "react";
import { IconoCerrar, IconoCheck, IconoMas } from "@/componentes/ui/Iconos";
import { LARGO_BENEFICIO, MAXIMO_BENEFICIOS } from "@/constantes/planes";
import estilos from "./EditorBeneficios.module.css";

interface Props {
  valor: string[];
  onCambiar: (beneficios: string[]) => void;
  error?: string;
  deshabilitado?: boolean;
}

/** Lo que incluye el plan: se agregan y quitan uno por uno (el back vuelve a revisar repetidos y largos). */
export function EditorBeneficios({ valor, onCambiar, error, deshabilitado = false }: Props) {
  const [nuevo, setNuevo] = useState("");
  const [aviso, setAviso] = useState<string>();
  const id = useId();
  const lleno = valor.length >= MAXIMO_BENEFICIOS;

  function agregar() {
    const texto = nuevo.trim().replace(/\s+/g, " ");
    if (!texto) return;
    if (valor.some((beneficio) => beneficio.toLowerCase() === texto.toLowerCase())) {
      setAviso("Ese beneficio ya está en la lista.");
      return;
    }
    onCambiar([...valor, texto]);
    setNuevo("");
    setAviso(undefined);
  }

  return (
    <div className={estilos.editor}>
      {valor.length > 0 && (
        <ul className={estilos.lista}>
          {valor.map((beneficio, indice) => (
            <li key={beneficio} className={estilos.item}>
              <span className={estilos.check} aria-hidden="true">
                <IconoCheck tamano={13} />
              </span>
              <span className={estilos.texto}>{beneficio}</span>
              <button
                type="button"
                className={estilos.quitar}
                aria-label={`Quitar "${beneficio}"`}
                disabled={deshabilitado}
                onClick={() => onCambiar(valor.filter((_, i) => i !== indice))}
              >
                <IconoCerrar tamano={14} />
              </button>
            </li>
          ))}
        </ul>
      )}

      <div className={`${estilos.agregar} ${error || aviso ? estilos.conError : ""}`}>
        <label htmlFor={id} className="solo-lectores">
          Nuevo beneficio
        </label>
        <input
          id={id}
          value={nuevo}
          maxLength={LARGO_BENEFICIO}
          disabled={deshabilitado || lleno}
          placeholder={lleno ? `Máximo ${MAXIMO_BENEFICIOS} beneficios` : "Ej.: Clases grupales"}
          onChange={(evento) => {
            setNuevo(evento.target.value);
            setAviso(undefined);
          }}
          onKeyDown={(evento) => {
            if (evento.key === "Enter") {
              evento.preventDefault(); // agrega el beneficio en vez de enviar el formulario
              agregar();
            }
          }}
        />
        <button type="button" onClick={agregar} disabled={deshabilitado || lleno || !nuevo.trim()}>
          <IconoMas tamano={16} />
          Agregar
        </button>
      </div>
      <p className={aviso || error ? estilos.error : estilos.ayuda}>
        {aviso ?? error ?? `${valor.length}/${MAXIMO_BENEFICIOS} beneficios · Enter para agregar`}
      </p>
    </div>
  );
}
