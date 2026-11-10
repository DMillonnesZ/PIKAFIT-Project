import { useEffect, useState, type FormEvent } from "react";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { IconoEditar, IconoMas, IconoTacho } from "@/componentes/ui/Iconos";
import { PanelLateral } from "@/componentes/ui/PanelLateral";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { maquinasServicio } from "@/servicios/maquinasServicio";
import type { CatalogoMaquinas as Catalogo, OpcionCatalogo, TipoOpcion } from "@/tipos/maquinas";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import estilos from "./CatalogoMaquinas.module.css";

interface Props {
  /** Tras cada cambio, para que la pantalla recargue filtros, tarjetas y nombres. */
  onCambiado: () => void;
  onCerrar: () => void;
}

const PESTANAS: { id: TipoOpcion; texto: string; singular: string; clave: keyof Catalogo }[] = [
  { id: "categoria", texto: "Categorías", singular: "categoría", clave: "categorias" },
  { id: "grupo_muscular", texto: "Grupos musculares", singular: "grupo muscular", clave: "grupos_musculares" },
];

interface Edicion {
  identificador: string;
  nombre: string;
  descripcion: string;
}

/**
 * Catálogo de categorías y grupos musculares (solo la administración general): agregar, renombrar, desactivar o
 * eliminar sin depender de un despliegue. El back decide qué se permite (nombre repetido, opción en uso, última
 * activa) y responde con el motivo.
 */
export function CatalogoMaquinas({ onCambiado, onCerrar }: Props) {
  const [catalogo, setCatalogo] = useState<Catalogo | null>(null);
  const [errorCarga, setErrorCarga] = useState(false);
  const [version, setVersion] = useState(0);
  const [pestana, setPestana] = useState<TipoOpcion>("categoria");
  const [nombre, setNombre] = useState("");
  const [descripcion, setDescripcion] = useState("");
  const [edicion, setEdicion] = useState<Edicion | null>(null);
  const [ocupado, setOcupado] = useState<string | null>(null); // identificador en proceso ("nueva" al agregar)
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const control = new AbortController();
    maquinasServicio
      .catalogo({ signal: control.signal })
      .then((datos) => {
        setCatalogo(datos);
        setErrorCarga(false);
      })
      .catch((e: unknown) => {
        if (!esCancelacion(e)) setErrorCarga(true);
      });
    return () => control.abort();
  }, [version]);

  const actual = PESTANAS.find((p) => p.id === pestana) ?? PESTANAS[0];
  const lista = catalogo?.[actual.clave] ?? [];

  async function ejecutar(clave: string, accion: () => Promise<unknown>): Promise<boolean> {
    setOcupado(clave);
    setError(null);
    try {
      await accion();
      setVersion((valor) => valor + 1);
      onCambiado();
      return true;
    } catch (e) {
      const errorApi = ErrorApi.desde(e);
      setError(errorApi.errorDe("nombre") ?? mensajeParaMostrar(errorApi));
      return false;
    } finally {
      setOcupado(null);
    }
  }

  async function agregar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (ocupado) return;
    if (!nombre.trim()) {
      setError("Ingresa el nombre.");
      return;
    }
    const listo = await ejecutar("nueva", () =>
      maquinasServicio.crearOpcion(pestana, nombre.trim(), descripcion.trim()),
    );
    if (listo) {
      setNombre("");
      setDescripcion("");
    }
  }

  async function guardarEdicion(opcion: OpcionCatalogo) {
    if (!edicion) return;
    if (!edicion.nombre.trim()) {
      setError("Ingresa el nombre.");
      return;
    }
    const datos = {
      ...(edicion.nombre.trim() !== opcion.nombre ? { nombre: edicion.nombre.trim() } : {}),
      ...(edicion.descripcion.trim() !== opcion.descripcion ? { descripcion: edicion.descripcion.trim() } : {}),
    };
    if (!Object.keys(datos).length) {
      setEdicion(null);
      return;
    }
    if (await ejecutar(opcion.identificador, () => maquinasServicio.editarOpcion(opcion.identificador, datos))) {
      setEdicion(null);
    }
  }

  return (
    <PanelLateral
      titulo="Categorías y grupos musculares"
      descripcion="Se usan al registrar máquinas y para armar las rutinas. Los cambios rigen al instante."
      bloqueado={ocupado !== null}
      onCerrar={onCerrar}
      pie={
        <Boton variante="discreto" onClick={onCerrar} deshabilitado={ocupado !== null}>
          Cerrar
        </Boton>
      }
    >
      <div className={estilos.catalogo}>
        <div className={estilos.pestanas} role="tablist" aria-label="Catálogo">
          {PESTANAS.map(({ id, texto, clave }) => (
            <button
              key={id}
              type="button"
              role="tab"
              aria-selected={pestana === id}
              className={`${estilos.pestana} ${pestana === id ? estilos.pestanaActiva : ""}`}
              onClick={() => {
                setPestana(id);
                setEdicion(null);
                setError(null);
                setNombre("");
                setDescripcion("");
              }}
            >
              {texto}
              {catalogo && <span className={estilos.cuenta}>{catalogo[clave].length}</span>}
            </button>
          ))}
        </div>

        <form className={estilos.nueva} onSubmit={agregar} noValidate>
          <input
            className={estilos.campo}
            value={nombre}
            onChange={(evento) => {
              setNombre(evento.target.value.slice(0, 40));
              setError(null);
            }}
            placeholder={pestana === "categoria" ? "Nueva categoría" : "Nuevo grupo muscular"}
            aria-label={`Nombre (${actual.singular})`}
          />
          <input
            className={estilos.campo}
            value={descripcion}
            onChange={(evento) => setDescripcion(evento.target.value.slice(0, 80))}
            placeholder="Descripción (opcional)"
            aria-label="Descripción"
          />
          <button type="submit" className={estilos.agregar} disabled={ocupado !== null}>
            <IconoMas tamano={15} />
            {ocupado === "nueva" ? "Agregando…" : "Agregar"}
          </button>
        </form>

        {error && <Alerta>{error}</Alerta>}

        {errorCarga ? (
          <Alerta>
            No se pudo cargar el catálogo.{" "}
            <button type="button" className={estilos.reintentar} onClick={() => setVersion((v) => v + 1)}>
              Reintentar
            </button>
          </Alerta>
        ) : !catalogo ? (
          <p className={estilos.vacio}>Cargando…</p>
        ) : (
          <ul className={estilos.lista}>
            {lista.map((opcion) => {
              const editando = edicion?.identificador === opcion.identificador;
              const procesando = ocupado === opcion.identificador;
              return (
                <li key={opcion.identificador} className={`${estilos.fila} ${opcion.activa ? "" : estilos.inactiva}`}>
                  {editando && edicion ? (
                    <div className={estilos.edicion}>
                      <input
                        className={estilos.campo}
                        value={edicion.nombre}
                        onChange={(e) => setEdicion({ ...edicion, nombre: e.target.value.slice(0, 40) })}
                        aria-label="Nombre"
                        autoFocus
                      />
                      <input
                        className={estilos.campo}
                        value={edicion.descripcion}
                        onChange={(e) => setEdicion({ ...edicion, descripcion: e.target.value.slice(0, 80) })}
                        placeholder="Descripción (opcional)"
                        aria-label="Descripción"
                      />
                      <div className={estilos.botonesEdicion}>
                        <button type="button" className={estilos.cancelar} onClick={() => setEdicion(null)}>
                          Cancelar
                        </button>
                        <button
                          type="button"
                          className={estilos.agregar}
                          disabled={procesando}
                          onClick={() => void guardarEdicion(opcion)}
                        >
                          {procesando ? "Guardando…" : "Guardar"}
                        </button>
                      </div>
                    </div>
                  ) : (
                    <>
                      <div className={estilos.textos}>
                        <p className={estilos.nombre}>
                          {opcion.nombre}
                          {!opcion.activa && <span className={estilos.pildora}>Desactivada</span>}
                        </p>
                        {opcion.descripcion && <p className={estilos.descripcion}>{opcion.descripcion}</p>}
                        <p className={estilos.uso}>
                          {opcion.en_uso === 0
                            ? "Sin máquinas"
                            : `En ${opcion.en_uso} ${opcion.en_uso === 1 ? "máquina" : "máquinas"}`}
                        </p>
                      </div>
                      <div className={estilos.acciones}>
                        <button
                          type="button"
                          className={estilos.icono}
                          aria-label={`Editar ${opcion.nombre}`}
                          title="Editar"
                          disabled={ocupado !== null}
                          onClick={() => {
                            setEdicion({ ...opcion });
                            setError(null);
                          }}
                        >
                          <IconoEditar tamano={16} />
                        </button>
                        <button
                          type="button"
                          className={estilos.alternar}
                          disabled={ocupado !== null}
                          onClick={() =>
                            void ejecutar(opcion.identificador, () =>
                              maquinasServicio.editarOpcion(opcion.identificador, { activa: !opcion.activa }),
                            )
                          }
                        >
                          {procesando ? "…" : opcion.activa ? "Desactivar" : "Activar"}
                        </button>
                        <button
                          type="button"
                          className={`${estilos.icono} ${estilos.peligro}`}
                          aria-label={`Eliminar ${opcion.nombre}`}
                          title={opcion.en_uso ? "En uso: desactívala en lugar de eliminarla" : "Eliminar"}
                          disabled={ocupado !== null || opcion.en_uso > 0}
                          onClick={() =>
                            void ejecutar(opcion.identificador, () => maquinasServicio.eliminarOpcion(opcion.identificador))
                          }
                        >
                          <IconoTacho tamano={16} />
                        </button>
                      </div>
                    </>
                  )}
                </li>
              );
            })}
          </ul>
        )}
        <p className={estilos.nota}>
          Una opción desactivada no se ofrece en máquinas nuevas; las que ya la tienen la conservan. Solo se elimina
          si ninguna máquina la usa.
        </p>
      </div>
    </PanelLateral>
  );
}
