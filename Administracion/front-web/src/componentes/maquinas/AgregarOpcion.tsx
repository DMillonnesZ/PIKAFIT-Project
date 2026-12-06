import { useState, type KeyboardEvent } from "react";
import { IconoMas } from "@/componentes/ui/Iconos";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { maquinasServicio } from "@/servicios/maquinasServicio";
import type { OpcionCatalogo, TipoOpcion } from "@/tipos/maquinas";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import estilos from "./AgregarOpcion.module.css";

interface Props {
  tipo: TipoOpcion;
  /** "Agregar categoría" / "Agregar grupo muscular". */
  texto: string;
  onAgregada: (opcion: OpcionCatalogo) => void;
  /** Dentro de una lista desplegable: sin el margen que lo pega al campo de arriba. */
  enLista?: boolean;
}

/**
 * Enlace "+ Agregar…" bajo un selector: se abre un campo corto y el back crea la opción en el catálogo (solo la
 * administración general lo ve). No es un <form>: vive dentro del formulario de la máquina.
 */
export function AgregarOpcion({ tipo, texto, onAgregada, enLista = false }: Props) {
  const [abierto, setAbierto] = useState(false);
  const [nombre, setNombre] = useState("");
  const [guardando, setGuardando] = useState(false);
  const [error, setError] = useState<string>();

  function cerrar() {
    setAbierto(false);
    setNombre("");
    setError(undefined);
  }

  async function agregar() {
    if (guardando) return;
    if (!nombre.trim()) {
      setError("Ingresa el nombre.");
      return;
    }
    setGuardando(true);
    try {
      onAgregada(await maquinasServicio.crearOpcion(tipo, nombre.trim()));
      cerrar();
    } catch (e) {
      const errorApi = ErrorApi.desde(e);
      setError(errorApi.errorDe("nombre") ?? mensajeParaMostrar(errorApi));
    } finally {
      setGuardando(false);
    }
  }

  function alTeclear(evento: KeyboardEvent<HTMLInputElement>) {
    if (evento.key === "Enter") {
      evento.preventDefault(); // no envía el formulario de la máquina
      void agregar();
    } else if (evento.key === "Escape") {
      evento.preventDefault(); // Esc cierra este campo, no el panel
      evento.stopPropagation();
      cerrar();
    }
  }

  if (!abierto) {
    return (
      <button
        type="button"
        className={`${estilos.enlace} ${enLista ? estilos.enLista : ""}`}
        onClick={() => setAbierto(true)}
      >
        <IconoMas tamano={14} />
        {texto}
      </button>
    );
  }

  return (
    <div className={`${estilos.caja} ${enLista ? estilos.enLista : ""}`}>
      <div className={estilos.fila}>
        <input
          className={estilos.campo}
          value={nombre}
          onChange={(evento) => {
            setNombre(evento.target.value.slice(0, 40));
            setError(undefined);
          }}
          onKeyDown={alTeclear}
          placeholder="Nombre"
          aria-label={texto}
          aria-invalid={error ? true : undefined}
          autoFocus
        />
        <button type="button" className={estilos.agregar} onClick={() => void agregar()} disabled={guardando}>
          {guardando ? "Agregando…" : "Agregar"}
        </button>
        <button type="button" className={estilos.cancelar} onClick={cerrar} disabled={guardando}>
          Cancelar
        </button>
      </div>
      {error && <p className={estilos.error}>{error}</p>}
    </div>
  );
}
