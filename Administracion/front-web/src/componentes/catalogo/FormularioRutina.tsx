import { useEffect, useRef, useState, type FormEvent } from "react";
import { CampoAreaTexto, CampoSeleccion } from "@/componentes/sedes/CamposSede";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { CampoTexto } from "@/componentes/ui/CampoTexto";
import { IconoMas, IconoTacho } from "@/componentes/ui/Iconos";
import { PanelLateral } from "@/componentes/ui/PanelLateral";
import { Seccion } from "@/componentes/ui/SeccionFormulario";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { rutinasServicio } from "@/servicios/rutinasServicio";
import type { Sede } from "@/tipos/sedes";
import type {
  MaquinaParaEjercicio,
  Medio,
  NivelRutina,
  ObjetivoRutina,
  PeticionRutina,
  ResumenRutinas,
  Rutina,
} from "@/tipos/rutinas";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import estilos from "./FormularioRutina.module.css";
import { SelectorMedio, type MedioElegido } from "./SelectorMedio";

interface Props {
  /** Sin rutina: alta. Con rutina: edición. */
  rutina?: Rutina;
  opciones: ResumenRutinas["opciones"];
  /** El back puede generar videos con IA. */
  generacionIa: boolean;
  /** Sedes activas para elegir; null: jefe de sede (el back usa la suya). */
  sedes: readonly Sede[] | null;
  sedePropia?: string;
  /** Cada vez que el back confirma un paso (datos o un GIF), para actualizar la pantalla. */
  onActualizado: () => void;
  onGuardado: (rutina: Rutina, creada: boolean) => void;
  onCerrar: () => void;
}

interface CamposEjercicio {
  /** Clave del back (vacía en uno nuevo) y una id local para la lista. */
  clave: string;
  id: number;
  nombre: string;
  maquina: string;
  series: string;
  repeticiones: string;
  descanso: string;
  /** Foto, GIF o video elegido (o pedido a la IA) que se sube al guardar. */
  medio: MedioElegido;
  /** Lo que ya tiene guardado. */
  actual: Medio | null;
}

interface Campos {
  nombre: string;
  descripcion: string;
  objetivo: string;
  nivel: string;
  duracion: string;
  sede: string;
  portada: MedioElegido;
  ejercicios: CamposEjercicio[];
}

const ERRORES_DE_CAMPO = new Set(["DATOS_INVALIDOS"]);
const SIN_MEDIO: MedioElegido = { archivo: null, ia: null };
let siguienteId = 1;

function ejercicioVacio(): CamposEjercicio {
  return {
    clave: "",
    id: siguienteId++,
    nombre: "",
    maquina: "",
    series: "3",
    repeticiones: "12",
    descanso: "60",
    medio: SIN_MEDIO,
    actual: null,
  };
}

function camposDe(rutina: Rutina | undefined, sedes: readonly Sede[] | null): Campos {
  return {
    nombre: rutina?.nombre ?? "",
    descripcion: rutina?.descripcion ?? "",
    objetivo: rutina?.objetivo ?? "",
    nivel: rutina?.nivel ?? "",
    duracion: rutina ? String(rutina.duracion_minutos) : "45",
    sede: rutina?.sede?.identificador ?? (sedes?.length === 1 ? sedes[0].identificador : ""),
    portada: SIN_MEDIO,
    ejercicios: rutina
      ? rutina.ejercicios.map((ejercicio) => ({
          clave: ejercicio.clave,
          id: siguienteId++,
          nombre: ejercicio.nombre,
          maquina: ejercicio.maquina?.identificador ?? "",
          series: String(ejercicio.series),
          repeticiones: ejercicio.repeticiones,
          descanso: String(ejercicio.descanso_segundos),
          medio: SIN_MEDIO,
          actual: ejercicio.medio,
        }))
      : [ejercicioVacio()],
  };
}

/** Solo lo obligatorio: rangos, formatos y que la máquina sea de la sede los valida el back. */
function validar(campos: Campos, eligeSede: boolean): Record<string, string> {
  const errores: Record<string, string | undefined> = {
    nombre: campos.nombre.trim() ? undefined : "Ingresa el nombre de la rutina.",
    objetivo: campos.objetivo ? undefined : "Elige el objetivo.",
    nivel: campos.nivel ? undefined : "Elige el nivel.",
    duracion_minutos: campos.duracion.trim() ? undefined : "Indica la duración.",
    sede: eligeSede && !campos.sede ? "Elige la sede." : undefined,
  };
  campos.ejercicios.forEach((ejercicio, i) => {
    if (!ejercicio.nombre.trim())
      errores[`ejercicios.${i}.nombre`] = "Ingresa el nombre del ejercicio.";
    if (!ejercicio.maquina) errores[`ejercicios.${i}.maquina`] = "Elige la máquina.";
  });
  return Object.fromEntries(Object.entries(errores).filter(([, mensaje]) => mensaje)) as Record<
    string,
    string
  >;
}

function peticion(campos: Campos, eligeSede: boolean): PeticionRutina {
  return {
    nombre: campos.nombre.trim(),
    descripcion: campos.descripcion.trim(),
    objetivo: campos.objetivo as ObjetivoRutina,
    nivel: campos.nivel as NivelRutina,
    duracion_minutos: Number(campos.duracion),
    ...(eligeSede ? { sede: campos.sede } : {}),
    ejercicios: campos.ejercicios.map((ejercicio) => ({
      ...(ejercicio.clave ? { clave: ejercicio.clave } : {}),
      nombre: ejercicio.nombre.trim(),
      maquina: ejercicio.maquina,
      series: Number(ejercicio.series),
      repeticiones: ejercicio.repeticiones.trim(),
      descanso_segundos: Number(ejercicio.descanso),
    })),
  };
}

const soloNumeros = (texto: string, largo: number) => texto.replace(/\D/g, "").slice(0, largo);

/**
 * Panel para subir o editar una rutina: datos, sede, portada y sus ejercicios, cada uno ligado a una máquina de la sede
 * y con su foto, GIF o video opcional (subido o generado con IA). Se guarda por pasos (rutina → archivos y pedidos a la
 * IA); el back valida todo. Si un archivo falla, la rutina ya quedó guardada y se reintenta lo que faltó.
 */
export function FormularioRutina({
  rutina,
  opciones,
  generacionIa,
  sedes,
  sedePropia,
  onActualizado,
  onGuardado,
  onCerrar,
}: Props) {
  const [base, setBase] = useState<Rutina | undefined>(rutina);
  const [campos, setCampos] = useState<Campos>(() => camposDe(rutina, sedes));
  const [cargadas, setCargadas] = useState<{ sede: string; lista: MaquinaParaEjercicio[] } | null>(
    null,
  );
  const [intentado, setIntentado] = useState(false);
  const [guardando, setGuardando] = useState(false);
  const [error, setError] = useState<ErrorApi | null>(null);
  /** Lo que falló al subir o pedir a la IA: "portada" o la id local del ejercicio. */
  const [fallosMedio, setFallosMedio] = useState<Record<string, string>>({});
  const vistas = useRef<MedioElegido[]>([]);
  const editando = rutina !== undefined;
  const eligeSede = sedes !== null;
  const sedeElegida = eligeSede ? campos.sede : "propia";
  const sedeAnterior = useRef(campos.sede);

  // Máquinas de la sede de la rutina (al cambiar de sede, los ejercicios eligen de nuevo)
  useEffect(() => {
    if (!sedeElegida) return;
    const control = new AbortController();
    rutinasServicio
      .maquinas(eligeSede ? sedeElegida : "", { signal: control.signal })
      .then((lista) => setCargadas({ sede: sedeElegida, lista }))
      .catch((e: unknown) => {
        if (!esCancelacion(e)) setCargadas({ sede: sedeElegida, lista: [] });
      });
    return () => control.abort();
  }, [sedeElegida, eligeSede]);

  // Al cerrar se liberan las vistas previas de los archivos elegidos
  useEffect(() => {
    vistas.current = [campos.portada, ...campos.ejercicios.map((ejercicio) => ejercicio.medio)];
  }, [campos]);
  useEffect(
    () => () => {
      for (const medio of vistas.current)
        if (medio.archivo) URL.revokeObjectURL(medio.archivo.vista);
    },
    [],
  );

  // Las de la sede elegida; mientras llegan las de otra sede, null
  const maquinas = cargadas?.sede === sedeElegida ? cargadas.lista : null;
  const erroresFront = intentado ? validar(campos, eligeSede) : {};
  const errorDe = (campo: string) => erroresFront[campo] ?? error?.errorDe(campo);
  const mostrarAlerta = error !== null && !ERRORES_DE_CAMPO.has(error.codigo);
  const errorGeneral = error?.errorDe("ejercicios") ?? error?.errorDe("general");

  function cambiar(nuevos: Partial<Campos>) {
    setCampos((actuales) => ({ ...actuales, ...nuevos }));
    if (error && ERRORES_DE_CAMPO.has(error.codigo)) setError(null);
  }

  function cambiarEjercicio(id: number, nuevos: Partial<CamposEjercicio>) {
    cambiar({
      ejercicios: campos.ejercicios.map((ejercicio) =>
        ejercicio.id === id ? { ...ejercicio, ...nuevos } : ejercicio,
      ),
    });
  }

  function cambiarSede(sede: string) {
    const otraSede = sede !== sedeAnterior.current;
    sedeAnterior.current = sede;
    cambiar({
      sede,
      ejercicios: otraSede
        ? campos.ejercicios.map((e) => ({ ...e, maquina: "" }))
        : campos.ejercicios,
    });
  }

  async function guardar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (guardando) return;
    setIntentado(true);
    if (Object.keys(validar(campos, eligeSede)).length) return;

    setGuardando(true);
    setError(null);
    setFallosMedio({});
    try {
      let actual = base
        ? await rutinasServicio.editar(base.identificador, peticion(campos, eligeSede))
        : await rutinasServicio.crear(peticion(campos, eligeSede));
      setBase(actual);
      onActualizado();
      // Los ejercicios vuelven en el mismo orden: cada archivo va al ejercicio de su posición
      const claves = actual.ejercicios.map((ejercicio) => ejercicio.clave);
      const pendientes = campos.ejercicios.map((ejercicio, i) => ({
        ...ejercicio,
        clave: claves[i],
      }));
      setCampos((actuales) => ({ ...actuales, ejercicios: pendientes }));

      // Portada y luego cada ejercicio: se sube el archivo o se pide el video a la IA
      const fallos: Record<string, string> = {};
      const pasos = [
        { destino: "portada", clave: null, medio: campos.portada },
        ...pendientes.map((e) => ({ destino: String(e.id), clave: e.clave, medio: e.medio })),
      ];
      for (const { destino, clave, medio } of pasos) {
        if (!medio.archivo && !medio.ia) continue;
        const identificador = actual.identificador;
        try {
          if (medio.archivo) {
            actual = clave
              ? await rutinasServicio.subirMedio(identificador, clave, medio.archivo.archivo)
              : await rutinasServicio.subirPortada(identificador, medio.archivo.archivo);
          } else if (medio.ia) {
            const pedido = { ...medio.ia, indicaciones: medio.ia.indicaciones.trim() };
            actual = clave
              ? await rutinasServicio.generarMedio(identificador, clave, pedido)
              : await rutinasServicio.generarPortada(identificador, pedido);
          }
        } catch (e) {
          fallos[destino] = mensajeParaMostrar(ErrorApi.desde(e));
          continue;
        }
        if (medio.archivo) URL.revokeObjectURL(medio.archivo.vista);
        const guardado = actual.ejercicios.find((e) => e.clave === clave)?.medio ?? null;
        setBase(actual);
        onActualizado();
        setCampos((actuales) =>
          destino === "portada"
            ? { ...actuales, portada: SIN_MEDIO }
            : {
                ...actuales,
                ejercicios: actuales.ejercicios.map((e) =>
                  String(e.id) === destino ? { ...e, medio: SIN_MEDIO, actual: guardado } : e,
                ),
              },
        );
      }
      setFallosMedio(fallos);
      if (Object.keys(fallos).length === 0) onGuardado(actual, !editando);
    } catch (e) {
      setError(ErrorApi.desde(e));
    } finally {
      setGuardando(false);
    }
  }

  const sinMaquinas = maquinas !== null && maquinas.length === 0;
  const opcionesMaquina = (maquinas ?? []).map((maquina) => ({
    valor: maquina.valor,
    texto: maquina.disponible ? maquina.texto : `${maquina.texto} · ${maquina.descripcion ?? ""}`,
  }));
  const conFotoDe = (maquina: string) =>
    (maquinas ?? []).find((opcion) => opcion.valor === maquina)?.con_foto ?? false;
  const portadaActual = base?.portada_rutina.medio ?? null;
  const textoBoton = guardando
    ? "Guardando…"
    : editando
      ? "Guardar cambios"
      : base
        ? "Terminar de guardar"
        : "Subir rutina";

  return (
    <PanelLateral
      titulo={editando ? "Editar rutina" : "Subir rutina"}
      descripcion={
        editando
          ? undefined
          : "Cada ejercicio va con su máquina y, si quieres, su foto, GIF o video (subido o con IA)."
      }
      bloqueado={guardando}
      onCerrar={onCerrar}
      pie={
        <>
          <Boton variante="discreto" onClick={onCerrar} deshabilitado={guardando}>
            Cancelar
          </Boton>
          <Boton
            tipo="submit"
            tamano="compacto"
            cargando={guardando}
            formulario="formulario-rutina"
          >
            {textoBoton}
          </Boton>
        </>
      }
    >
      <form id="formulario-rutina" className={estilos.formulario} onSubmit={guardar} noValidate>
        {mostrarAlerta && <Alerta>{mensajeParaMostrar(error)}</Alerta>}
        {!editando && base && (
          <Alerta tipo="aviso">
            La rutina ya quedó guardada. Guarda de nuevo para terminar de subir lo que faltó.
          </Alerta>
        )}

        <Seccion numero={1} titulo="Rutina">
          <CampoTexto
            etiqueta="Nombre de la rutina"
            valor={campos.nombre}
            onCambiar={(nombre) => cambiar({ nombre: nombre.slice(0, 80) })}
            pista="Ej.: Piernas y glúteos"
            autoComplete="off"
            autoFocus={!editando}
            error={errorDe("nombre")}
          />
          <CampoAreaTexto
            etiqueta="Descripción (opcional)"
            valor={campos.descripcion}
            onCambiar={(descripcion) => cambiar({ descripcion })}
            maximo={240}
            pista="Para quién es y qué trabaja"
            error={errorDe("descripcion")}
          />
          <div className={estilos.fila3}>
            <CampoSeleccion
              etiqueta="Objetivo"
              valor={campos.objetivo}
              onCambiar={(objetivo) => cambiar({ objetivo })}
              opciones={opciones.objetivos}
              vacio="Elige"
              error={errorDe("objetivo")}
            />
            <CampoSeleccion
              etiqueta="Nivel"
              valor={campos.nivel}
              onCambiar={(nivel) => cambiar({ nivel })}
              opciones={opciones.niveles}
              vacio="Elige"
              error={errorDe("nivel")}
            />
            <CampoTexto
              etiqueta="Duración (min)"
              valor={campos.duracion}
              onCambiar={(duracion) => cambiar({ duracion: soloNumeros(duracion, 3) })}
              autoComplete="off"
              error={errorDe("duracion_minutos")}
            />
          </div>
          {sedes ? (
            <CampoSeleccion
              etiqueta="Sede"
              valor={campos.sede}
              onCambiar={cambiarSede}
              opciones={sedes.map((sede) => ({ valor: sede.identificador, texto: sede.nombre }))}
              vacio="Elige la sede"
              ayuda={sedes.length === 0 ? "Aún no hay sedes activas." : undefined}
              error={errorDe("sede")}
            />
          ) : (
            <p className={estilos.sedeFija}>
              Sede: <strong>{base?.sede?.nombre ?? sedePropia ?? "tu sede"}</strong>
            </p>
          )}
        </Seccion>

        <Seccion numero={2} titulo="Portada (opcional)">
          <p className={estilos.aviso}>
            La imagen de la tarjeta. Si no eliges una, se muestra la del primer ejercicio.
          </p>
          <SelectorMedio
            nombre="la portada"
            {...campos.portada}
            actual={portadaActual}
            conFoto={conFotoDe(campos.ejercicios[0]?.maquina ?? "")}
            generacionIa={generacionIa}
            maximoMb={opciones.maximo_medio_mb}
            personaInicial="mujer"
            error={fallosMedio.portada ?? error?.errorDe("portada")}
            onCambiar={(portada) => cambiar({ portada })}
          />
        </Seccion>

        <Seccion numero={3} titulo={`Ejercicios (${campos.ejercicios.length})`}>
          {eligeSede && !campos.sede ? (
            <p className={estilos.aviso}>Elige la sede para ver sus máquinas.</p>
          ) : sinMaquinas ? (
            <p className={estilos.aviso}>
              Esta sede aún no tiene máquinas. Regístralas primero en Máquinas.
            </p>
          ) : null}
          {errorGeneral && <Alerta>{errorGeneral}</Alerta>}
          <ol className={estilos.ejercicios}>
            {campos.ejercicios.map((ejercicio, i) => (
              <li key={ejercicio.id} className={estilos.ejercicio}>
                <div className={estilos.cabeceraEjercicio}>
                  <span className={estilos.numero}>{i + 1}</span>
                  <span className={estilos.tituloEjercicio}>
                    {ejercicio.nombre.trim() || "Ejercicio nuevo"}
                  </span>
                  {campos.ejercicios.length > 1 && (
                    <button
                      type="button"
                      className={estilos.quitar}
                      aria-label={`Quitar el ejercicio ${i + 1}`}
                      onClick={() => {
                        if (ejercicio.medio.archivo)
                          URL.revokeObjectURL(ejercicio.medio.archivo.vista);
                        cambiar({
                          ejercicios: campos.ejercicios.filter((e) => e.id !== ejercicio.id),
                        });
                      }}
                    >
                      <IconoTacho tamano={16} />
                    </button>
                  )}
                </div>
                <CampoTexto
                  etiqueta="Ejercicio"
                  valor={ejercicio.nombre}
                  onCambiar={(nombre) =>
                    cambiarEjercicio(ejercicio.id, { nombre: nombre.slice(0, 60) })
                  }
                  pista="Ej.: Sentadilla guiada"
                  autoComplete="off"
                  error={errorDe(`ejercicios.${i}.nombre`)}
                />
                <CampoSeleccion
                  etiqueta="Máquina"
                  valor={ejercicio.maquina}
                  onCambiar={(maquina) => cambiarEjercicio(ejercicio.id, { maquina })}
                  opciones={opcionesMaquina}
                  vacio={
                    !sedeElegida
                      ? "Elige primero la sede"
                      : maquinas === null
                        ? "Cargando máquinas…"
                        : sinMaquinas
                          ? "Esta sede no tiene máquinas"
                          : "Elige la máquina"
                  }
                  deshabilitado={maquinas === null || sinMaquinas}
                  error={errorDe(`ejercicios.${i}.maquina`)}
                />
                <div className={estilos.fila3}>
                  <CampoTexto
                    etiqueta="Series"
                    valor={ejercicio.series}
                    onCambiar={(series) =>
                      cambiarEjercicio(ejercicio.id, { series: soloNumeros(series, 2) })
                    }
                    autoComplete="off"
                    error={errorDe(`ejercicios.${i}.series`)}
                  />
                  <CampoTexto
                    etiqueta="Repeticiones"
                    valor={ejercicio.repeticiones}
                    onCambiar={(repeticiones) =>
                      cambiarEjercicio(ejercicio.id, { repeticiones: repeticiones.slice(0, 12) })
                    }
                    pista="12, 8-10 o 30 s"
                    autoComplete="off"
                    error={errorDe(`ejercicios.${i}.repeticiones`)}
                  />
                  <CampoTexto
                    etiqueta="Descanso (s)"
                    valor={ejercicio.descanso}
                    onCambiar={(descanso) =>
                      cambiarEjercicio(ejercicio.id, { descanso: soloNumeros(descanso, 3) })
                    }
                    autoComplete="off"
                    error={errorDe(`ejercicios.${i}.descanso_segundos`)}
                  />
                </div>
                <SelectorMedio
                  nombre={`el ejercicio ${i + 1}`}
                  {...ejercicio.medio}
                  actual={ejercicio.actual}
                  conFoto={conFotoDe(ejercicio.maquina)}
                  generacionIa={generacionIa}
                  maximoMb={opciones.maximo_medio_mb}
                  personaInicial={i % 2 === 0 ? "mujer" : "hombre"}
                  error={fallosMedio[String(ejercicio.id)]}
                  onCambiar={(medio) => cambiarEjercicio(ejercicio.id, { medio })}
                />
              </li>
            ))}
          </ol>
          {campos.ejercicios.length < opciones.maximo_ejercicios && (
            <button
              type="button"
              className={estilos.agregar}
              onClick={() => cambiar({ ejercicios: [...campos.ejercicios, ejercicioVacio()] })}
            >
              <IconoMas tamano={16} />
              Agregar ejercicio
            </button>
          )}
        </Seccion>
      </form>
    </PanelLateral>
  );
}
