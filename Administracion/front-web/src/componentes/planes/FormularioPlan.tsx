import { useState, type FormEvent } from "react";
import { CampoAreaTexto, CampoSeleccion } from "@/componentes/sedes/CamposSede";
import { SelectorFoto } from "@/componentes/sedes/SelectorFoto";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { CampoTexto } from "@/componentes/ui/CampoTexto";
import { PanelLateral } from "@/componentes/ui/PanelLateral";
import { Seccion } from "@/componentes/ui/SeccionFormulario";
import {
  CIFRAS_PRECIO,
  LARGO_INSIGNIA,
  LARGO_NOTA,
  MAXIMOS_DURACION,
  OPCIONES_DURACION,
  OPCIONES_UNIDAD,
  TEMAS_PLAN,
} from "@/constantes/planes";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { planesServicio } from "@/servicios/planesServicio";
import type { DatosPlan, DetallePlan, PeticionEditarPlan, UnidadDuracion } from "@/tipos/planes";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import { EditorBeneficios } from "./EditorBeneficios";
import { SelectorDuracion } from "./SelectorDuracion";
import { TarjetaVistaPlan } from "./TarjetaVistaPlan";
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

/** "1234.5" → "1,234.5": separadores de miles mientras se escribe (el back recibe el número sin comas). */
function conSeparadores(precio: string): string {
  const [entero, decimal] = precio.split(".");
  const miles = entero.replace(/\B(?=(\d{3})+(?!\d))/g, ",");
  return decimal === undefined ? miles : `${miles}.${decimal}`;
}

/** Lo escrito → número sin comas: hasta 5 cifras enteras y 2 decimales (S/ 99,999.99 como máximo). */
function soloPrecio(texto: string): string {
  const limpio = texto.replace(/[^\d.]/g, "");
  const [entero = "", ...resto] = limpio.split(".");
  const cifras = entero.replace(/^0+(?=\d)/, "").slice(0, CIFRAS_PRECIO);
  return limpio.includes(".") ? `${cifras}.${resto.join("").slice(0, 2)}` : cifras;
}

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
    tema: plan?.tema ?? "claro",
    insignia: plan?.insignia ?? "",
    nota: plan?.nota ?? "",
  };
}

const SOLES = new Intl.NumberFormat("es-PE", { minimumFractionDigits: 2, maximumFractionDigits: 2 });

/** Precio y periodo para la vista previa (al guardar, los textos los arma el back). */
function precioDe(precio: string): string {
  const numero = Number(precio);
  return precio && Number.isFinite(numero) ? `S/ ${SOLES.format(numero)}` : "S/ 0.00";
}

function periodoDe(duracion: string, unidad: UnidadDuracion): string {
  const numero = Number(duracion) || 1;
  if (unidad === "dias") return numero === 1 ? "día" : `${numero} días`;
  if (numero === 12) return "año";
  return numero === 1 ? "mes" : `${numero} meses`;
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
  if (datos.tema !== plan.tema) resultado.tema = datos.tema;
  if (datos.insignia !== plan.insignia) resultado.insignia = datos.insignia;
  if (datos.nota !== plan.nota) resultado.nota = datos.nota;
  return resultado;
}

/**
 * Panel para crear o editar un plan: datos, precio y duración, beneficios y la tarjeta que ve el socio (color, imagen de
 * fondo, icono, insignia y nota, con vista previa). Se guarda por pasos (datos → fondo → icono); si una imagen falla,
 * los datos ya quedaron. El back valida todo y registra cada cambio.
 */
export function FormularioPlan({ plan, onActualizado, onGuardado, onCerrar }: Props) {
  const [base, setBase] = useState<DetallePlan | undefined>(plan);
  const [campos, setCampos] = useState<Campos>(() => camposDe(plan));
  const [fotoNueva, setFotoNueva] = useState<{ archivo: File; vista: string } | null>(null);
  const [quitarFoto, setQuitarFoto] = useState(false);
  const [errorFoto, setErrorFoto] = useState<string>();
  const [iconoNuevo, setIconoNuevo] = useState<{ archivo: File; vista: string } | null>(null);
  const [quitarIcono, setQuitarIcono] = useState(false);
  const [errorIcono, setErrorIcono] = useState<string>();
  const [intentado, setIntentado] = useState(false);
  const [guardando, setGuardando] = useState(false);
  const [error, setError] = useState<ErrorApi | null>(null);
  const editando = plan !== undefined;

  const erroresFront = intentado ? validar(campos) : {};
  const errorDe = (campo: keyof Campos) => erroresFront[campo] ?? error?.errorDe(campo);
  const mostrarAlerta =
    error !== null && !ERRORES_DE_CAMPO.has(error.codigo) && !error.errorDe("foto") && !error.errorDe("icono");

  function cambiar(nuevos: Partial<Campos>) {
    setCampos((actuales) => ({ ...actuales, ...nuevos }));
    if (error && ERRORES_DE_CAMPO.has(error.codigo)) setError(null);
  }

  async function guardar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (guardando) return;
    setIntentado(true);
    if (Object.keys(validar(campos)).length || errorFoto || errorIcono) return;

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
      if (iconoNuevo) {
        confirmar(await planesServicio.subirIcono(actual.identificador, iconoNuevo.archivo));
        setIconoNuevo(null);
      } else if (quitarIcono && actual.icono_url) {
        confirmar(await planesServicio.quitarIcono(actual.identificador));
        setQuitarIcono(false);
      }
      onGuardado(actual, !editando);
    } catch (e) {
      const errorApi = ErrorApi.desde(e);
      setError(errorApi);
      if (errorApi.errorDe("foto")) setErrorFoto(errorApi.errorDe("foto"));
      if (errorApi.errorDe("icono")) setErrorIcono(errorApi.errorDe("icono"));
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
          <Alerta tipo="aviso">El plan ya quedó creado. Guarda de nuevo para terminar de subir las imágenes.</Alerta>
        )}

        <Seccion numero={1} titulo="Información">
          <CampoTexto
            etiqueta="Nombre del plan"
            valor={campos.nombre}
            onCambiar={(nombre) => cambiar({ nombre: nombre.slice(0, 60) })}
            autoComplete="off"
            autoFocus={!editando}
            error={errorDe("nombre")}
          />
          <CampoAreaTexto
            etiqueta="Lema o descripción corta (opcional)"
            valor={campos.descripcion}
            onCambiar={(descripcion) => cambiar({ descripcion })}
            maximo={200}
            pista="Ej.: Todo lo esencial para comenzar. Va bajo el nombre en la tarjeta."
            error={errorDe("descripcion")}
          />
        </Seccion>

        <Seccion numero={2} titulo="Precio y duración">
          <CampoTexto
            etiqueta="Precio (S/)"
            valor={conSeparadores(campos.precio)}
            onCambiar={(precio) => cambiar({ precio: soloPrecio(precio) })}
            pista="Ej.: 139 o 1,299.90"
            autoComplete="off"
            error={errorDe("precio")}
          />
          <div className={estilos.fila2}>
            <SelectorDuracion
              valor={Number(campos.duracion) || 1}
              unidad={campos.unidad_duracion}
              onCambiar={(duracion) => cambiar({ duracion: String(duracion) })}
              error={errorDe("duracion")}
            />
            <CampoSeleccion
              etiqueta="En"
              valor={campos.unidad_duracion}
              onCambiar={(unidad) => {
                // Si la duración no existe en la otra unidad (ej. 30 → meses), vuelve a 1
                const nueva = unidad as UnidadDuracion;
                const existe = OPCIONES_DURACION[nueva].includes(Number(campos.duracion));
                cambiar({ unidad_duracion: nueva, ...(existe ? {} : { duracion: "1" }) });
              }}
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

        <Seccion numero={4} titulo="Tarjeta del plan">
          <div className={estilos.vistaPrevia}>
            <span className={estilos.etiquetaVista}>Así la ve el socio en PikaFit</span>
            <TarjetaVistaPlan
              plan={{
                nombre: campos.nombre.trim(),
                descripcion: campos.descripcion.trim(),
                precio_texto: precioDe(campos.precio),
                periodo_texto: periodoDe(campos.duracion, campos.unidad_duracion),
                beneficios: campos.beneficios,
                tema: campos.tema,
                insignia: campos.insignia.trim(),
                nota: campos.nota.trim(),
                fondo: fotoNueva?.vista ?? (quitarFoto ? null : (base?.foto_url ?? null)),
                icono: iconoNuevo?.vista ?? (quitarIcono ? null : (base?.icono_url ?? null)),
              }}
            />
          </div>

          <fieldset className={estilos.temas}>
            <legend>Color de la tarjeta</legend>
            <div className={estilos.muestras} role="radiogroup">
              {TEMAS_PLAN.map((tema) => (
                <button
                  key={tema.valor}
                  type="button"
                  role="radio"
                  aria-checked={campos.tema === tema.valor}
                  className={`${estilos.muestra} ${campos.tema === tema.valor ? estilos.muestraElegida : ""}`}
                  onClick={() => cambiar({ tema: tema.valor })}
                >
                  <span style={{ background: tema.muestra }} aria-hidden="true" />
                  {tema.texto}
                </button>
              ))}
            </div>
            {errorDe("tema") && <p className={estilos.error}>{errorDe("tema")}</p>}
          </fieldset>

          <SelectorFoto
            titulo="Imagen de fondo"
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
          <SelectorFoto
            titulo="Icono"
            modo="icono"
            actual={quitarIcono ? null : (base?.icono_url ?? null)}
            vistaNueva={iconoNuevo?.vista ?? null}
            onElegir={(archivo, vista) => {
              setIconoNuevo({ archivo, vista });
              setQuitarIcono(false);
              setErrorIcono(undefined);
            }}
            onQuitar={() => {
              setIconoNuevo(null);
              setQuitarIcono(true);
              setErrorIcono(undefined);
            }}
            error={errorIcono}
            onError={setErrorIcono}
          />
          <div className={estilos.fila2}>
            <CampoTexto
              etiqueta="Insignia (opcional)"
              valor={campos.insignia}
              onCambiar={(insignia) => cambiar({ insignia: insignia.slice(0, LARGO_INSIGNIA) })}
              pista="Ej.: Más popular"
              autoComplete="off"
              error={errorDe("insignia")}
            />
            <CampoTexto
              etiqueta="Nota al pie (opcional)"
              valor={campos.nota}
              onCambiar={(nota) => cambiar({ nota: nota.slice(0, LARGO_NOTA) })}
              pista="Ej.: Ideal para quienes están comenzando"
              autoComplete="off"
              error={errorDe("nota")}
            />
          </div>
        </Seccion>
      </form>
    </PanelLateral>
  );
}
