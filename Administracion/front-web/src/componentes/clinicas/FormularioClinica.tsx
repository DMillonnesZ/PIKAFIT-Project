import { useState, type FormEvent } from "react";
import { CampoAreaTexto, Interruptor } from "@/componentes/sedes/CamposSede";
import { SelectorFoto } from "@/componentes/sedes/SelectorFoto";
import { CamposUbicacion } from "@/componentes/ubicacion/CamposUbicacion";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { CampoTelefono } from "@/componentes/ui/CampoTelefono";
import { CampoTexto } from "@/componentes/ui/CampoTexto";
import { IconoCorreo } from "@/componentes/ui/Iconos";
import { PanelLateral } from "@/componentes/ui/PanelLateral";
import { Seccion } from "@/componentes/ui/SeccionFormulario";
import { HORARIO_INICIAL } from "@/constantes/clinicas";
import { clinicasServicio } from "@/servicios/clinicasServicio";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import type { AfiliacionClinica, Clinica, DatosClinica, PeticionEditarClinica } from "@/tipos/clinicas";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import { formatearTelefono } from "@/utils/sedes";
import { validarCorreo, validarHorario, validarRuc, validarTelefono, validarTexto } from "@/utils/validaciones";
import { EditorHorario } from "./EditorHorario";
import { EditorRequisitos } from "./EditorRequisitos";
import estilos from "./FormularioClinica.module.css";

interface Props {
  /** Sin clínica: registro. Con clínica: edición. */
  clinica?: Clinica;
  /** Cada vez que el back confirma un paso (datos, foto, estado), para actualizar la lista. */
  onActualizado: (clinica: Clinica) => void;
  onGuardado: (clinica: Clinica, creada: boolean) => void;
  onCerrar: () => void;
}

const ERRORES_DE_CAMPO = new Set(["DATOS_INVALIDOS", "DATO_DUPLICADO", "ARCHIVO_MUY_GRANDE"]);
const VACIO: DatosClinica = {
  nombre: "",
  ruc: "",
  descripcion: "",
  direccion: "",
  departamento: "Lima",
  provincia: "Lima",
  distrito: "",
  latitud: null,
  longitud: null,
  telefono: "",
  correo: "",
  horario: HORARIO_INICIAL,
  requisitos: [],
};
const CAMPOS = Object.keys(VACIO) as (keyof DatosClinica)[];
/** Lo único que la gerencia cambia después de afiliarla; el contacto, el horario y la guía los mantiene la clínica. */
const CAMPOS_AFILIACION: (keyof AfiliacionClinica)[] = [
  "nombre",
  "ruc",
  "descripcion",
  "direccion",
  "departamento",
  "provincia",
  "distrito",
  "latitud",
  "longitud",
];

function datosDe(clinica: Clinica | undefined): DatosClinica {
  if (!clinica) return VACIO;
  return Object.fromEntries(CAMPOS.map((campo) => [campo, clinica[campo]])) as DatosClinica;
}

/** Deja los datos como los guarda el back. */
function limpiar(datos: DatosClinica): DatosClinica {
  const espacios = (texto: string) => texto.trim().replace(/\s+/g, " ");
  return {
    ...datos,
    nombre: espacios(datos.nombre),
    ruc: datos.ruc.replace(/\s/g, ""),
    descripcion: espacios(datos.descripcion),
    direccion: espacios(datos.direccion),
    telefono: datos.telefono.replace(/[\s\-()]/g, ""),
    correo: datos.correo.trim().toLowerCase(),
    horario: datos.horario.map((dia) => (dia.abierto ? dia : { ...dia, apertura: "", cierre: "" })),
  };
}

type Errores = Partial<Record<keyof DatosClinica, string>>;

/** Al editar no se valida el contacto, el horario ni la guía: no se muestran ni se envían. */
function validar(datos: DatosClinica, editando: boolean): Errores {
  const errores: Errores = {
    nombre: validarTexto(datos.nombre, "Ingresa el nombre de la clínica.", 100),
    ruc: validarRuc(datos.ruc),
    direccion: validarTexto(datos.direccion, "Ingresa la dirección.", 150),
    departamento: datos.departamento ? undefined : "Elige el departamento.",
    provincia: datos.provincia ? undefined : "Elige la provincia.",
    distrito: datos.distrito ? undefined : "Elige el distrito.",
    ...(editando
      ? {}
      : {
          telefono: validarTelefono(datos.telefono, true),
          correo: datos.correo.trim() ? validarCorreo(datos.correo) : undefined,
          horario: validarHorario(datos.horario),
        }),
  };
  return Object.fromEntries(Object.entries(errores).filter(([, mensaje]) => mensaje)) as Errores;
}

/** Lo que cambió de la afiliación frente a lo guardado (la ubicación va completa). */
function cambios(limpios: DatosClinica, guardada: Clinica): PeticionEditarClinica {
  const resultado: Record<string, unknown> = {};
  for (const campo of CAMPOS_AFILIACION) {
    if (JSON.stringify(limpios[campo]) !== JSON.stringify(guardada[campo])) resultado[campo] = limpios[campo];
  }
  if ("latitud" in resultado || "longitud" in resultado) {
    resultado.latitud = limpios.latitud;
    resultado.longitud = limpios.longitud;
  }
  return resultado as PeticionEditarClinica;
}

/**
 * Panel para registrar o editar una clínica afiliada (HU-010). Al afiliarla, la gerencia registra su información,
 * ubicación, contacto, horario por día y la guía del chequeo general; después solo edita la afiliación (información,
 * foto, ubicación y estado), porque el contacto, el horario y la guía los mantiene la propia clínica.
 * Se guarda por pasos (datos → foto → estado); si uno falla, lo anterior ya quedó.
 */
export function FormularioClinica({ clinica, onActualizado, onGuardado, onCerrar }: Props) {
  const [base, setBase] = useState<Clinica | undefined>(clinica);
  const [datos, setDatos] = useState<DatosClinica>(() => datosDe(clinica));
  const [fotoNueva, setFotoNueva] = useState<{ archivo: File; vista: string } | null>(null);
  const [quitarFoto, setQuitarFoto] = useState(false);
  const [errorFoto, setErrorFoto] = useState<string>();
  const [activa, setActiva] = useState(clinica?.activa ?? true);
  const [intentado, setIntentado] = useState(false);
  const [guardando, setGuardando] = useState(false);
  const [error, setError] = useState<ErrorApi | null>(null);
  const editando = clinica !== undefined;

  const erroresFront = intentado ? validar(datos, editando) : {};
  const errorDe = (campo: keyof DatosClinica) => erroresFront[campo] ?? error?.errorDe(campo);
  const errorUbicacion = error?.errorDe("ubicacion") ?? error?.errorDe("latitud") ?? error?.errorDe("longitud");
  const mostrarAlerta = error !== null && !ERRORES_DE_CAMPO.has(error.codigo);

  function cambiar<C extends keyof DatosClinica>(campo: C) {
    return (valor: DatosClinica[C]) => actualizar({ [campo]: valor } as Partial<DatosClinica>);
  }

  function actualizar(nuevos: Partial<DatosClinica>) {
    setDatos((actuales) => ({ ...actuales, ...nuevos }));
    if (error && ERRORES_DE_CAMPO.has(error.codigo)) setError(null);
  }

  async function guardar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (guardando) return;
    setIntentado(true);
    if (Object.keys(validar(datos, editando)).length || errorFoto) return;

    const limpios = limpiar(datos);
    setGuardando(true);
    setError(null);
    let actual = base;
    const confirmar = (nueva: Clinica) => {
      actual = nueva;
      setBase(nueva);
      onActualizado(nueva);
    };
    try {
      if (!actual) {
        confirmar(await clinicasServicio.crear(limpios));
      } else {
        const datosCambiados = cambios(limpios, actual);
        if (Object.keys(datosCambiados).length) {
          confirmar(await clinicasServicio.editar(actual.identificador, datosCambiados));
        }
      }
      if (!actual) return;
      if (fotoNueva) {
        confirmar(await clinicasServicio.subirFoto(actual.identificador, fotoNueva.archivo));
        setFotoNueva(null);
      } else if (quitarFoto && actual.foto_url) {
        confirmar(await clinicasServicio.quitarFoto(actual.identificador));
        setQuitarFoto(false);
      }
      if (activa !== actual.activa) confirmar(await clinicasServicio.cambiarEstado(actual.identificador, activa));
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
        : "Registrar clínica";

  return (
    <PanelLateral
      titulo={editando ? "Editar clínica" : "Nueva clínica"}
      bloqueado={guardando}
      onCerrar={onCerrar}
      pie={
        <>
          <Boton variante="discreto" onClick={onCerrar} deshabilitado={guardando}>
            Cancelar
          </Boton>
          <Boton tipo="submit" tamano="compacto" cargando={guardando} formulario="formulario-clinica">
            {textoBoton}
          </Boton>
        </>
      }
    >
      <form id="formulario-clinica" className={estilos.formulario} onSubmit={guardar} noValidate>
        {mostrarAlerta && <Alerta>{mensajeParaMostrar(error)}</Alerta>}
        {!editando && base && (
          <Alerta tipo="aviso">La clínica ya quedó registrada. Guarda de nuevo para terminar lo que faltó.</Alerta>
        )}

        <Seccion numero={1} titulo="Información">
          <CampoTexto
            etiqueta="Nombre de la clínica"
            valor={datos.nombre}
            onCambiar={(nombre) => cambiar("nombre")(nombre.slice(0, 100))}
            autoComplete="off"
            autoFocus={!editando}
            error={errorDe("nombre")}
          />
          <CampoTexto
            etiqueta="RUC"
            valor={datos.ruc}
            onCambiar={(valor) => cambiar("ruc")(valor.replace(/\D/g, "").slice(0, 11))}
            autoComplete="off"
            error={errorDe("ruc")}
          />
          <CampoAreaTexto
            etiqueta="Descripción (opcional)"
            valor={datos.descripcion}
            onCambiar={cambiar("descripcion")}
            maximo={300}
            pista="Ej.: Chequeo médico general con laboratorio propio."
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

        <Seccion numero={2} titulo="Ubicación">
          <CamposUbicacion
            valor={datos}
            onCambiar={actualizar}
            errores={{
              direccion: errorDe("direccion"),
              departamento: errorDe("departamento"),
              provincia: errorDe("provincia"),
              distrito: errorDe("distrito"),
              ubicacion: errorUbicacion,
            }}
            yaUbicada={clinica?.latitud != null}
            tituloMapa="Ubicación de la clínica"
          />
        </Seccion>

        {editando ? (
          <Seccion numero={3} titulo="Contacto, horario y guía">
            <p className={estilos.nota}>
              Los mantiene la propia clínica desde su panel: ahí su jefe actualiza el teléfono, el correo, el horario y
              lo que el socio debe llevar.
            </p>
            <dl className={estilos.datosClinica}>
              <div>
                <dt>Teléfono</dt>
                <dd>{formatearTelefono(clinica.telefono)}</dd>
              </div>
              <div>
                <dt>Horario</dt>
                <dd>{clinica.horario_resumen}</dd>
              </div>
            </dl>
          </Seccion>
        ) : (
          <>
            <Seccion numero={3} titulo="Contacto">
              <div className={estilos.fila2}>
                <CampoTelefono
                  etiqueta="Teléfono"
                  valor={datos.telefono}
                  onCambiar={cambiar("telefono")}
                  error={errorDe("telefono")}
                />
                <CampoTexto
                  etiqueta="Correo (opcional)"
                  tipo="email"
                  maxLength={254}
                  valor={datos.correo}
                  onCambiar={cambiar("correo")}
                  icono={<IconoCorreo />}
                  autoComplete="off"
                  error={errorDe("correo")}
                />
              </div>
            </Seccion>

            <Seccion numero={4} titulo="Horario de atención">
              <EditorHorario
                valor={datos.horario}
                onCambiar={cambiar("horario")}
                error={errorDe("horario")}
                deshabilitado={guardando}
              />
            </Seccion>

            <Seccion numero={5} titulo="Guía del chequeo general">
              <p className={estilos.nota}>Lo que el socio debe llevar o cumplir al ir a la clínica.</p>
              <EditorRequisitos
                valor={datos.requisitos}
                onCambiar={cambiar("requisitos")}
                error={errorDe("requisitos")}
                deshabilitado={guardando}
              />
            </Seccion>
          </>
        )}

        {editando && (
          <Seccion numero={4} titulo="Estado">
            <Interruptor
              titulo="Clínica activa"
              detalle={
                activa
                  ? "Se muestra a los socios y su personal entra al panel."
                  : "No se muestra a los socios y su personal no entra al panel. Su historial se conserva."
              }
              activo={activa}
              onCambiar={setActiva}
              deshabilitado={guardando}
            />
          </Seccion>
        )}
      </form>
    </PanelLateral>
  );
}
