import { useState, type FormEvent } from "react";
import { CampoAreaTexto, CampoFechaHora, CampoSeleccion, Interruptor } from "@/componentes/sedes/CamposSede";
import { SelectorFoto } from "@/componentes/sedes/SelectorFoto";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { CampoTexto } from "@/componentes/ui/CampoTexto";
import { IconoCalendarioCheck, IconoDocumento, IconoRayo, type PropsIcono } from "@/componentes/ui/Iconos";
import { PanelLateral } from "@/componentes/ui/PanelLateral";
import { Seccion } from "@/componentes/ui/SeccionFormulario";
import { LARGO_MENSAJE, LARGO_TITULO } from "@/constantes/comunicados";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { comunicadosServicio } from "@/servicios/comunicadosServicio";
import type {
  AccionPublicacion,
  Comunicado,
  Opcion,
  PeticionComunicado,
  TipoComunicado,
} from "@/tipos/comunicados";
import type { Sede } from "@/tipos/sedes";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import { aFechaHoraLocal, desdeFechaHoraLocal, formatearFechaHora } from "@/utils/tiempo";
import type { ComponentType } from "react";
import estilos from "./FormularioComunicado.module.css";

interface Props {
  /** Sin comunicado: alta. Con comunicado: edición. */
  comunicado?: Comunicado;
  tipos: readonly Opcion[];
  /** Sedes activas para elegir; null: administrador de sede (el back usa la suya). */
  sedes: readonly Sede[] | null;
  sedePropia?: string;
  /** Cada vez que el back confirma un paso (datos, imagen), para actualizar la lista. */
  onActualizado: () => void;
  onGuardado: (comunicado: Comunicado, creado: boolean) => void;
  onCerrar: () => void;
}

const ERRORES_DE_CAMPO = new Set(["DATOS_INVALIDOS"]);

const PUBLICACION: { valor: AccionPublicacion; texto: string; detalle: string; Icono: ComponentType<PropsIcono> }[] = [
  { valor: "publicar", texto: "Publicar ahora", detalle: "Los socios lo ven al instante", Icono: IconoRayo },
  { valor: "programar", texto: "Programar", detalle: "Elige el día y la hora", Icono: IconoCalendarioCheck },
  { valor: "borrador", texto: "Borrador", detalle: "Guárdalo para después", Icono: IconoDocumento },
];

/** El aviso al celular sale una sola vez, cuando el comunicado se publica: un borrador lo guarda para entonces. */
const DETALLE_AVISO: Record<AccionPublicacion, string> = {
  publicar: "Los socios reciben una notificación al publicarse.",
  programar: "Los socios reciben una notificación al llegar la fecha programada.",
  borrador: "Queda guardado: la notificación sale cuando lo publiques o programes.",
};

interface Campos {
  titulo: string;
  mensaje: string;
  tipo: TipoComunicado;
  sede: string;
  notificar: boolean;
  accion: AccionPublicacion;
  fechaProgramada: string;
  visibleHasta: string;
}
type Errores = Partial<Record<keyof Campos, string>>;

function camposDe(comunicado: Comunicado | undefined): Campos {
  return {
    titulo: comunicado?.titulo ?? "",
    mensaje: comunicado?.mensaje ?? "",
    tipo: comunicado?.tipo ?? "aviso",
    sede: comunicado?.sede?.identificador ?? "",
    notificar: comunicado?.notificar ?? false,
    accion: comunicado?.estado === "programado" ? "programar" : comunicado ? "borrador" : "publicar",
    fechaProgramada: comunicado?.estado === "programado" ? aFechaHoraLocal(comunicado.fecha_publicacion) : "",
    visibleHasta: aFechaHoraLocal(comunicado?.visible_hasta ?? null),
  };
}

/** Solo lo obligatorio: fechas válidas y reglas de estado las valida el back. */
function validar(campos: Campos, conPublicacion: boolean): Errores {
  const errores: Errores = {
    titulo: campos.titulo.trim() ? undefined : "Ingresa el título.",
    mensaje: campos.mensaje.trim() ? undefined : "Ingresa el mensaje.",
    fechaProgramada:
      conPublicacion && campos.accion === "programar" && !campos.fechaProgramada
        ? "Elige la fecha y hora de publicación."
        : undefined,
  };
  return Object.fromEntries(Object.entries(errores).filter(([, mensaje]) => mensaje)) as Errores;
}

/** Solo lo que cambió respecto del comunicado guardado. */
function cambios(campos: Campos, comunicado: Comunicado, eligeSede: boolean, sinPublicar: boolean): PeticionComunicado {
  const resultado: PeticionComunicado = {};
  const inicial = camposDe(comunicado);
  if (campos.titulo.trim() !== comunicado.titulo) resultado.titulo = campos.titulo.trim();
  if (campos.mensaje.trim() !== comunicado.mensaje) resultado.mensaje = campos.mensaje.trim();
  if (campos.tipo !== comunicado.tipo) resultado.tipo = campos.tipo;
  if (campos.visibleHasta !== inicial.visibleHasta) resultado.visible_hasta = desdeFechaHoraLocal(campos.visibleHasta);
  if (!sinPublicar) return resultado;
  if (eligeSede && campos.sede !== inicial.sede) resultado.sede = campos.sede;
  if (campos.notificar !== comunicado.notificar) resultado.notificar = campos.notificar;
  if (campos.accion !== inicial.accion || campos.fechaProgramada !== inicial.fechaProgramada) {
    resultado.accion = campos.accion;
    if (campos.accion === "programar") resultado.fecha_programada = desdeFechaHoraLocal(campos.fechaProgramada);
  }
  return resultado;
}

/**
 * Panel para crear o editar un comunicado: contenido (tipo, título, mensaje e imagen), destino (sede y aviso al
 * celular) y publicación (ahora, programado o borrador; y hasta cuándo se ve). Ya publicado, solo cambian el
 * contenido y la fecha de fin. Se guarda por pasos (datos → imagen); el back valida y decide el estado.
 */
export function FormularioComunicado({
  comunicado,
  tipos,
  sedes,
  sedePropia,
  onActualizado,
  onGuardado,
  onCerrar,
}: Props) {
  const [base, setBase] = useState<Comunicado | undefined>(comunicado);
  const [campos, setCampos] = useState<Campos>(() => camposDe(comunicado));
  const [fotoNueva, setFotoNueva] = useState<{ archivo: File; vista: string } | null>(null);
  const [quitarFoto, setQuitarFoto] = useState(false);
  const [errorFoto, setErrorFoto] = useState<string>();
  const [intentado, setIntentado] = useState(false);
  const [guardando, setGuardando] = useState(false);
  const [error, setError] = useState<ErrorApi | null>(null);
  const editando = comunicado !== undefined;
  const eligeSede = sedes !== null;
  const sinPublicar = !comunicado || comunicado.estado === "borrador" || comunicado.estado === "programado";

  const erroresFront = intentado ? validar(campos, sinPublicar) : {};
  const errorDe = (campo: keyof Campos, deBack: string) => erroresFront[campo] ?? error?.errorDe(deBack);
  const mostrarAlerta = error !== null && !ERRORES_DE_CAMPO.has(error.codigo) && !error.errorDe("foto");

  function cambiar(nuevos: Partial<Campos>) {
    setCampos((actuales) => ({ ...actuales, ...nuevos }));
    if (error && ERRORES_DE_CAMPO.has(error.codigo)) setError(null);
  }

  async function guardar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (guardando) return;
    setIntentado(true);
    if (Object.keys(validar(campos, sinPublicar)).length || errorFoto) return;

    setGuardando(true);
    setError(null);
    let actual = base;
    const confirmar = (nuevo: Comunicado) => {
      actual = nuevo;
      setBase(nuevo);
      onActualizado();
    };
    try {
      if (!actual) {
        confirmar(
          await comunicadosServicio.crear({
            titulo: campos.titulo.trim(),
            mensaje: campos.mensaje.trim(),
            tipo: campos.tipo,
            accion: campos.accion,
            notificar: campos.notificar,
            visible_hasta: desdeFechaHoraLocal(campos.visibleHasta),
            ...(campos.accion === "programar" ? { fecha_programada: desdeFechaHoraLocal(campos.fechaProgramada) } : {}),
            ...(eligeSede ? { sede: campos.sede } : {}),
          }),
        );
      } else {
        const datos = cambios(campos, actual, eligeSede, sinPublicar);
        if (Object.keys(datos).length) confirmar(await comunicadosServicio.editar(actual.identificador, datos));
      }
      if (!actual) return;
      if (fotoNueva) {
        confirmar(await comunicadosServicio.subirFoto(actual.identificador, fotoNueva.archivo));
        setFotoNueva(null);
      } else if (quitarFoto && actual.foto_url) {
        confirmar(await comunicadosServicio.quitarFoto(actual.identificador));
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
        : { publicar: "Publicar", programar: "Programar", borrador: "Guardar borrador" }[campos.accion];

  return (
    <PanelLateral
      titulo={editando ? "Editar comunicado" : "Nuevo comunicado"}
      bloqueado={guardando}
      onCerrar={onCerrar}
      pie={
        <>
          <Boton variante="discreto" onClick={onCerrar} deshabilitado={guardando}>
            Cancelar
          </Boton>
          <Boton tipo="submit" tamano="compacto" cargando={guardando} formulario="formulario-comunicado">
            {textoBoton}
          </Boton>
        </>
      }
    >
      <form id="formulario-comunicado" className={estilos.formulario} onSubmit={guardar} noValidate>
        {mostrarAlerta && <Alerta>{mensajeParaMostrar(error)}</Alerta>}
        {!editando && base && (
          <Alerta tipo="aviso">El comunicado ya quedó guardado. Guarda de nuevo para terminar de subir la imagen.</Alerta>
        )}

        <Seccion numero={1} titulo="Contenido">
          <div className={estilos.tipos} role="radiogroup" aria-label="Tipo de comunicado">
            {tipos.map((tipo) => (
              <button
                key={tipo.valor}
                type="button"
                role="radio"
                aria-checked={campos.tipo === tipo.valor}
                className={`${estilos.tipo} ${campos.tipo === tipo.valor ? estilos.tipoElegido : ""}`}
                onClick={() => cambiar({ tipo: tipo.valor as TipoComunicado })}
              >
                {tipo.texto}
              </button>
            ))}
          </div>
          <CampoTexto
            etiqueta="Título"
            valor={campos.titulo}
            onCambiar={(titulo) => cambiar({ titulo: titulo.slice(0, LARGO_TITULO) })}
            pista="Ej.: Horario especial por feriado"
            autoComplete="off"
            autoFocus={!editando}
            error={errorDe("titulo", "titulo")}
          />
          <CampoAreaTexto
            etiqueta="Mensaje"
            valor={campos.mensaje}
            onCambiar={(mensaje) => cambiar({ mensaje })}
            maximo={LARGO_MENSAJE}
            filas={6}
            pista="Lo que verán los socios en PikaFit."
            error={errorDe("mensaje", "mensaje")}
          />
          <SelectorFoto
            titulo="Imagen"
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

        <Seccion numero={2} titulo="Destino">
          {sedes && sinPublicar ? (
            <CampoSeleccion
              etiqueta="Para los socios de"
              valor={campos.sede}
              onCambiar={(sede) => cambiar({ sede })}
              opciones={sedes.map((sede) => ({ valor: sede.identificador, texto: sede.nombre }))}
              vacio="Todas las sedes"
              error={errorDe("sede", "sede")}
            />
          ) : (
            <p className={estilos.fijo}>
              Para los socios de <strong>{base?.destino ?? sedePropia ?? "tu sede"}</strong>
            </p>
          )}
          {sinPublicar ? (
            <Interruptor
              titulo="Avisar al celular"
              detalle={DETALLE_AVISO[campos.accion]}
              activo={campos.notificar}
              onCambiar={(notificar) => cambiar({ notificar })}
            />
          ) : (
            <p className={estilos.fijo}>
              Aviso al celular: <strong>{base?.notificar ? "sí" : "no"}</strong>
            </p>
          )}
        </Seccion>

        <Seccion numero={3} titulo="Publicación">
          {sinPublicar ? (
            <>
              <div className={estilos.opciones} role="radiogroup" aria-label="Cuándo publicarlo">
                {PUBLICACION.map(({ valor, texto, detalle, Icono }) => (
                  <button
                    key={valor}
                    type="button"
                    role="radio"
                    aria-checked={campos.accion === valor}
                    className={`${estilos.opcion} ${campos.accion === valor ? estilos.opcionElegida : ""}`}
                    onClick={() => cambiar({ accion: valor })}
                  >
                    <Icono tamano={20} />
                    <strong>{texto}</strong>
                    <small>{detalle}</small>
                  </button>
                ))}
              </div>
              {campos.accion === "programar" && (
                <CampoFechaHora
                  etiqueta="Fecha y hora de publicación"
                  valor={campos.fechaProgramada}
                  onCambiar={(fechaProgramada) => cambiar({ fechaProgramada })}
                  minimo={aFechaHoraLocal(new Date().toISOString())}
                  error={errorDe("fechaProgramada", "fecha_programada")}
                />
              )}
            </>
          ) : (
            <p className={estilos.fijo}>
              Publicado el <strong>{base?.fecha_publicacion ? formatearFechaHora(base.fecha_publicacion) : "—"}</strong>
            </p>
          )}
          <div className={estilos.fin}>
            <CampoFechaHora
              etiqueta="Visible hasta (opcional)"
              valor={campos.visibleHasta}
              onCambiar={(visibleHasta) => cambiar({ visibleHasta })}
              minimo={campos.fechaProgramada || aFechaHoraLocal(new Date().toISOString())}
              error={errorDe("visibleHasta", "visible_hasta")}
            />
            {campos.visibleHasta && (
              <button type="button" className={estilos.quitar} onClick={() => cambiar({ visibleHasta: "" })}>
                Sin fecha de fin
              </button>
            )}
          </div>
        </Seccion>
      </form>
    </PanelLateral>
  );
}
