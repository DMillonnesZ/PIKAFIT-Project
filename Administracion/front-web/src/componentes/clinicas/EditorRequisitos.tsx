import { useId, useState } from "react";
import { IconoCerrar, IconoMas } from "@/componentes/ui/Iconos";
import { LARGO_REQUISITO, MAXIMO_REQUISITOS, PASO_QR } from "@/constantes/clinicas";
import estilos from "./EditorRequisitos.module.css";

interface Props {
  valor: string[];
  onCambiar: (requisitos: string[]) => void;
  error?: string;
  deshabilitado?: boolean;
}

/**
 * Guía del chequeo general: el primer paso (QR) es fijo y lo agrega el sistema; debajo, los requisitos de la
 * clínica, que se agregan y quitan uno por uno.
 */
export function EditorRequisitos({ valor, onCambiar, error, deshabilitado = false }: Props) {
  const [nuevo, setNuevo] = useState("");
  const [aviso, setAviso] = useState<string>();
  const id = useId();
  const lleno = valor.length >= MAXIMO_REQUISITOS;

  function agregar() {
    const texto = nuevo.trim().replace(/\s+/g, " ");
    if (!texto) return;
    if (valor.some((requisito) => requisito.toLowerCase() === texto.toLowerCase())) {
      setAviso("Ese requisito ya está en la guía.");
      return;
    }
    onCambiar([...valor, texto]);
    setNuevo("");
    setAviso(undefined);
  }

  return (
    <div className={estilos.editor}>
      <ol className={estilos.lista}>
        <li className={estilos.fijo}>
          <span className={estilos.numero}>1</span>
          <span className={estilos.texto}>
            {PASO_QR}
            <small>Paso fijo de todas las clínicas</small>
          </span>
        </li>
        {valor.map((requisito, indice) => (
          <li key={requisito} className={estilos.item}>
            <span className={estilos.numero}>{indice + 2}</span>
            <span className={estilos.texto}>{requisito}</span>
            <button
              type="button"
              className={estilos.quitar}
              aria-label={`Quitar "${requisito}"`}
              disabled={deshabilitado}
              onClick={() => onCambiar(valor.filter((_, i) => i !== indice))}
            >
              <IconoCerrar tamano={14} />
            </button>
          </li>
        ))}
      </ol>

      <div className={`${estilos.agregar} ${error || aviso ? estilos.conError : ""}`}>
        <label htmlFor={id} className="solo-lectores">
          Nuevo requisito
        </label>
        <input
          id={id}
          value={nuevo}
          maxLength={LARGO_REQUISITO}
          disabled={deshabilitado || lleno}
          placeholder={lleno ? `Máximo ${MAXIMO_REQUISITOS} requisitos` : "Ej.: Ayuno de 8 horas"}
          onChange={(evento) => {
            setNuevo(evento.target.value);
            setAviso(undefined);
          }}
          onKeyDown={(evento) => {
            if (evento.key === "Enter") {
              evento.preventDefault(); // agrega el requisito en vez de enviar el formulario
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
        {aviso ?? error ?? `${valor.length}/${MAXIMO_REQUISITOS} requisitos · Enter para agregar`}
      </p>
    </div>
  );
}
