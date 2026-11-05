import { useState, type FormEvent } from "react";
import { CampoAreaTexto, CampoSeleccion } from "@/componentes/sedes/CamposSede";
import { SelectorFoto } from "@/componentes/sedes/SelectorFoto";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { CampoTexto } from "@/componentes/ui/CampoTexto";
import { PanelLateral } from "@/componentes/ui/PanelLateral";
import { Seccion } from "@/componentes/ui/SeccionFormulario";
import { MAXIMOS_DURACION, OPCIONES_UNIDAD } from "@/constantes/planes";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { planesServicio } from "@/servicios/planesServicio";
import type { DatosPlan, DetallePlan, PeticionEditarPlan, UnidadDuracion } from "@/tipos/planes";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import { EditorBeneficios } from "./EditorBeneficios";
import estilos from "./FormularioPlan.module.css";

interface Props {
  /** Sin plan: alta. Con plan: edición. */
  plan?: DetallePlan;
  /** Cada vez que el back confirma un paso (datos, foto), para actualizar la lista. */
  onActualizado: (plan: DetallePlan) => void;
  onGuardado: (plan: DetallePlan, creado: boolean) => void;
  onCerrar: () => void;
}

const ERRORES_DE_CAMPO = new Set(["DATOS_INVALIDOS", "DATO_DUPLICADO"]);

/** Duración como texto mientras se escribe (el back recibe el número). */
type Campos = Omit<DatosPlan, "duracion"> & { duracion: string };
type Errores = Partial<Record<keyof Campos, string>>;

function camposDe(plan?: DetallePlan): Campos {
  return {
    nombre: plan?.nombre ?? "",
    descripcion: plan?.descripcion ?? "",
    duracion: String(plan?.duracion ?? 1),
    unidad_duracion: plan?.unidad_duracion ?? "meses",
    precio: plan?.precio ?? "",
    beneficios: plan?.beneficios ?? [],
  };
}

function validar(campos: Campos): Errores {
  const duracion = Number(campos.duracion);
  const maximo = MAXIMOS_DURACION[campos.unidad_duracion];
  const errores: Errores = {
    nombre: campos.nombre.trim() ? undefined : "Ingresa el nombre del plan.",
    precio: campos.precio.trim() ? undefined : "Indica el precio.",
    duracion:
      Number.isInteger(duracion) && duracion >= 1 && duracion <= maximo
        ? undefined
        : `La duración va de 1 a ${maximo} ${campos.unidad_duracion === "dias" ? "días" : "meses"}.`,
  };
  return Object.fromEntries(Object.entries(errores).filter(([, mensaje]) => mensaje)) as Errores;
}

/** Solo lo que cambió respecto del plan guardado. */
function cambios(datos: DatosPlan, plan: DetallePlan): PeticionEditarPlan {
  const resultado: PeticionEditarPlan = {};
  if (datos.nombre !== plan.nombre) resultado.nombre = datos.nombre;
  if (datos.descripcion !== plan.descripcion) resultado.descripcion = datos.descripcion;
  if (datos.duracion !== plan.duracion) resultado.duracion = datos.duracion;
  if (datos.unidad_duracion !== plan.unidad_duracion) resultado.unidad_duracion = datos.unidad_duracion;
  if (datos.precio !== plan.precio) resultado.precio = datos.precio;
  if (datos.beneficios.join("\n") !== plan.beneficios.join("\n")) resultado.beneficios = datos.beneficios;
  return resultado;
}

/**
 * Panel para crear o editar un plan: datos, foto, precio y duración, y beneficios. Se guarda por pasos
 * (datos → foto); si la foto falla, los datos ya quedaron. El back valida todo y registra cada cambio.
 */
export function FormularioPlan({ plan, onActualizado, onGuardado, onCerrar }: Props) {
  const [base, setBase] = useState<DetallePlan | undefined>(plan);
  const [campos, setCampos] = useState<Campos>(() => camposDe(plan));
  const [fotoNueva, setFotoNueva] = useState<{ archivo: File; vista: string } | null>(null);
  const [quitarFoto, setQuitarFoto] = useState(false);
  const [errorFoto, setErrorFoto] = useState<string>();
  const [intentado, setIntentado] = useState(false);
  const [guardando, setGuardando] = useState(false);
  const [error, setError] = useState<ErrorApi | null>(null);
  const editando = plan !== undefined;

  const erroresFront = intentado ? validar(campos) : {};
  const errorDe = (campo: keyof Campos) => erroresFront[campo] ?? error?.errorDe(campo);
  const mostrarAlerta = error !== null && !ERRORES_DE_CAMPO.has(error.codigo) && !error.errorDe("foto");

  function cambiar(nuevos: Partial<Campos>) {
    setCampos((actuales) => ({ ...actuales, ...nuevos }));
    if (error && ERRORES_DE_CAMPO.has(error.codigo)) setError(null);
  }

  async function guardar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (guardando) return;
    setIntentado(true);
    if (Object.keys(validar(campos)).length || errorFoto) return;

    const datos: DatosPlan = { ...campos, duracion: Number(campos.duracion) };
    setGuardando(true);
    setError(null);
    let actual = base;
    const confirmar = (nuevo: DetallePlan) => {
      actual = nuevo;
      setBase(nuevo);
      onActualizado(nuevo);
    };
    try {
      if (!actual) {
        confirmar(await planesServicio.crear(datos));
      } else {
        const datosCambiados = cambios(datos, actual);
        if (Object.keys(datosCambiados).length) {
          confirmar(await planesServicio.editar(actual.identificador, datosCambiados));
        }
      }
      if (!actual) return;
      if (fotoNueva) {
        confirmar(await planesServicio.subirFoto(actual.identificador, fotoNueva.archivo));
        setFotoNueva(null);
      } else if (quitarFoto && actual.foto_url) {
        confirmar(await planesServicio.quitarFoto(actual.identificador));
        setQuitarFoto(false);
      }
      onGuardado(actual, !editando);
    } catch (e) {
      const errorApi = ErrorApi.desde(e);
      setError(errorApi);
      if (errorApi.errorDe("foto")) setErrorFoto(errorApi.errorDe("foto"));
    } finally {
      setGuardando(false);
    }
  }

  const textoBoton = guardando
    ? "Guardando…"
    : editando
      ? "Guardar cambios"
      : base
        ? "Terminar de guardar"
        : "Crear plan";

  return (
    <PanelLateral
      titulo={editando ? "Editar plan" : "Nuevo plan"}
      descripcion={editando ? "El precio y la duración nuevos rigen para las membresías que se vendan desde ahora." : undefined}
      bloqueado={guardando}
      onCerrar={onCerrar}
      pie={
        <>
          <Boton variante="discreto" onClick={onCerrar} deshabilitado={guardando}>
            Cancelar
          </Boton>
          <Boton tipo="submit" tamano="compacto" cargando={guardando} formulario="formulario-plan">
            {textoBoton}
          </Boton>
        </>
      }
    >
      <form id="formulario-plan" className={estilos.formulario} onSubmit={guardar} noValidate>
        {mostrarAlerta && <Alerta>{mensajeParaMostrar(error)}</Alerta>}
        {!editando && base && (
          <Alerta tipo="aviso">El plan ya quedó creado. Guarda de nuevo para terminar de subir la foto.</Alerta>
        )}

        <Seccion numero={1} titulo="Información">
          <CampoTexto
            etiqueta="Nombre del plan"
            valor={campos.nombre}
            onCambiar={(nombre) => cambiar({ nombre })}
            autoComplete="off"
            autoFocus={!editando}
            error={errorDe("nombre")}
          />
          <CampoAreaTexto
            etiqueta="Descripción (opcional)"
            valor={campos.descripcion}
            onCambiar={(descripcion) => cambiar({ descripcion })}
            maximo={200}
            pista="Ej.: Acceso total al gimnasio, clases grupales y más beneficios."
            error={errorDe("descripcion")}
          />
          <SelectorFoto
            actual={quitarFoto ? null : (base?.foto_url ?? null)}
            vistaNueva={fotoNueva?.vista ?? null}
            onElegir={(archivo, vista) => {
              setFotoNueva({ archivo, vista });
              setQuitarFoto(false);
              setErrorFoto(undefined);
            }}
            onQuitar={() => {
              setFotoNueva(null);
              setQuitarFoto(true);
              setErrorFoto(undefined);
            }}
            error={errorFoto}
            onError={setErrorFoto}
          />
        </Seccion>

        <Seccion numero={2} titulo="Precio y duración">
          <CampoTexto
            etiqueta="Precio (S/)"
            valor={campos.precio}
            onCambiar={(precio) => cambiar({ precio: precio.replace(/[^\d.]/g, "").slice(0, 9) })}
            pista="Ej.: 139 o 99.90"
            autoComplete="off"
            error={errorDe("precio")}
          />
          <div className={estilos.fila2}>
            <CampoTexto
              etiqueta="Duración"
              valor={campos.duracion}
              onCambiar={(duracion) => cambiar({ duracion: duracion.replace(/\D/g, "").slice(0, 2) })}
              autoComplete="off"
              error={errorDe("duracion")}
            />
            <CampoSeleccion
              etiqueta="En"
              valor={campos.unidad_duracion}
              onCambiar={(unidad) => cambiar({ unidad_duracion: unidad as UnidadDuracion })}
              opciones={OPCIONES_UNIDAD}
              error={errorDe("unidad_duracion")}
            />
          </div>
          <p className={estilos.nota}>
            Para un pase diario usa 1 día. El tipo (mensual, anual…) sale de la duración.
          </p>
        </Seccion>

        <Seccion numero={3} titulo="Beneficios">
          <EditorBeneficios
            valor={campos.beneficios}
            onCambiar={(beneficios) => cambiar({ beneficios })}
            error={errorDe("beneficios")}
            deshabilitado={guardando}
          />
        </Seccion>
      </form>
    </PanelLateral>
  );
}
