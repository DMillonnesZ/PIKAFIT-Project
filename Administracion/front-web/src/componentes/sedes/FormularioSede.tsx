import { useEffect, useRef, useState, type FormEvent, type ReactNode } from "react";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { CampoTexto } from "@/componentes/ui/CampoTexto";
import { IconoCorreo, IconoTelefono, IconoUbicacion } from "@/componentes/ui/Iconos";
import { PanelLateral } from "@/componentes/ui/PanelLateral";
import { GOOGLE_MAPS_API_KEY } from "@/config/env";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { sedesServicio } from "@/servicios/sedesServicio";
import type { DatosSede, Departamento, PeticionEditarSede, Sede } from "@/tipos/sedes";
import {
  direccionDelPunto,
  ubicarDireccion,
  type Coordenadas,
  type LugarEncontrado,
} from "@/utils/googleMaps";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import { reconocerUbigeo } from "@/utils/ubigeo";
import { validarCorreo, validarTelefono, validarTexto } from "@/utils/validaciones";
import { CampoAreaTexto, CampoHora, CampoSeleccion, Interruptor } from "./CamposSede";
import { BuscadorLugares } from "./BuscadorLugares";
import { MapaUbicacion } from "./MapaUbicacion";
import { SelectorFoto } from "./SelectorFoto";
import estilos from "./FormularioSede.module.css";

interface Props {
  /** Sin sede: registro. Con sede: edición. */
  sede?: Sede;
  /** Aún no hay sedes: la que se registre queda como principal. */
  esPrimera: boolean;
  /** Cada vez que el back confirma un paso (datos, foto, estado, principal), para actualizar la lista. */
  onActualizado: (sede: Sede) => void;
  /** Todo se guardó: se cierra el panel. */
  onGuardado: (sede: Sede, creada: boolean) => void;
  onCerrar: () => void;
}

const comoOpciones = (nombres: readonly string[]) => nombres.map((nombre) => ({ valor: nombre, texto: nombre }));

type PartesDireccion = Pick<DatosSede, "direccion" | "distrito" | "provincia" | "departamento">;

/** Texto que se busca en Google: "Av. Larco 345, Miraflores, Lima, Lima, Perú". */
function consultaDe({ direccion, distrito, provincia, departamento }: PartesDireccion): string {
  return [direccion, distrito, provincia, departamento, "Perú"]
    .map((parte) => parte.trim())
    .filter(Boolean)
    .join(", ");
}

/** Mensaje cuando falla una búsqueda en el mapa (sin detalles técnicos: esos quedan en la consola). */
function mensajeMapa(error: unknown): string {
  console.warn("Búsqueda en el mapa", error);
  return "No se pudo completar la búsqueda. Inténtalo de nuevo o marca el punto en el mapa.";
}
/** Errores del back que van bajo un campo y no en la alerta. */
const ERRORES_DE_CAMPO = new Set(["DATOS_INVALIDOS", "DATO_DUPLICADO", "ARCHIVO_MUY_GRANDE"]);
const VACIO: DatosSede = {
  nombre: "",
  descripcion: "",
  direccion: "",
  departamento: "Lima",
  provincia: "Lima",
  distrito: "",
  latitud: null,
  longitud: null,
  telefono: "",
  telefono_secundario: "",
  correo: "",
  hora_apertura: "06:00",
  hora_cierre: "22:00",
};
const CAMPOS = Object.keys(VACIO) as (keyof DatosSede)[];

function datosDe(sede: Sede | undefined): DatosSede {
  if (!sede) return VACIO;
  return Object.fromEntries(CAMPOS.map((campo) => [campo, sede[campo]])) as DatosSede;
}

/** Deja los datos como los guarda el back: sin espacios de más, teléfonos solo con dígitos y correo en minúsculas. */
function limpiar(datos: DatosSede): DatosSede {
  const limpio = { ...datos };
  for (const campo of CAMPOS) {
    const valor = limpio[campo];
    if (typeof valor === "string") (limpio as Record<string, unknown>)[campo] = valor.trim().replace(/\s+/g, " ");
  }
  limpio.telefono = limpio.telefono.replace(/[\s\-()]/g, "");
  limpio.telefono_secundario = limpio.telefono_secundario.replace(/[\s\-()]/g, "");
  limpio.correo = limpio.correo.toLowerCase();
  return limpio;
}

function validar(datos: DatosSede): Partial<Record<keyof DatosSede, string>> {
  const errores: Partial<Record<keyof DatosSede, string>> = {
    nombre: validarTexto(datos.nombre, "Ingresa el nombre de la sede.", 80),
    direccion: validarTexto(datos.direccion, "Ingresa la dirección.", 150),
    departamento: datos.departamento ? undefined : "Elige el departamento.",
    provincia: datos.provincia ? undefined : "Elige la provincia.",
    distrito: datos.distrito ? undefined : "Elige el distrito.",
    telefono: validarTelefono(datos.telefono, true),
    telefono_secundario: validarTelefono(datos.telefono_secundario, false),
    correo: datos.correo.trim() ? validarCorreo(datos.correo) : undefined,
    hora_apertura: datos.hora_apertura ? undefined : "Indica la hora de apertura.",
    hora_cierre: !datos.hora_cierre
      ? "Indica la hora de cierre."
      : datos.hora_apertura && datos.hora_cierre <= datos.hora_apertura
        ? "La hora de cierre debe ser después de la apertura."
        : undefined,
  };
  return Object.fromEntries(Object.entries(errores).filter(([, mensaje]) => mensaje)) as typeof errores;
}

function Seccion({ numero, titulo, children }: { numero: number; titulo: string; children: ReactNode }) {
  return (
    <section className={estilos.seccion}>
      <h3 className={estilos.tituloSeccion}>
        <span className={estilos.numero}>{numero}</span>
        {titulo}
      </h3>
      {children}
    </section>
  );
}

/**
 * Panel para registrar o editar una sede (HU-010), por secciones: información básica, ubicación, contacto
 * y configuración. Se guarda por pasos (datos → foto → estado → principal); si un paso falla, lo anterior ya quedó
 * guardado y al volver a "Guardar" solo se reintenta lo que falta.
 */
export function FormularioSede({ sede, esPrimera, onActualizado, onGuardado, onCerrar }: Props) {
  // Lo último que confirmó el back: si el registro ya se creó, los siguientes intentos editan esa sede
  const [base, setBase] = useState<Sede | undefined>(sede);
  const [datos, setDatos] = useState<DatosSede>(() => datosDe(sede));
  const [fotoNueva, setFotoNueva] = useState<{ archivo: File; vista: string } | null>(null);
  const [quitarFoto, setQuitarFoto] = useState(false);
  const [errorFoto, setErrorFoto] = useState<string>();
  const [activa, setActiva] = useState(sede?.activa ?? true);
  const [principal, setPrincipal] = useState(sede?.principal ?? esPrimera);
  const [intentado, setIntentado] = useState(false);
  const [guardando, setGuardando] = useState(false);
  const [error, setError] = useState<ErrorApi | null>(null);
  // Ubigeo (listas de departamento, provincia y distrito) y ayudas del mapa
  const [catalogo, setCatalogo] = useState<Departamento[] | null>(null);
  const [errorCatalogo, setErrorCatalogo] = useState(false);
  const [intentoCatalogo, setIntentoCatalogo] = useState(0);
  const [lugarPunto, setLugarPunto] = useState<LugarEncontrado | null>(null);
  const [avisoMapa, setAvisoMapa] = useState<string | null>(null);
  const [ubicando, setUbicando] = useState(false);
  const datosActuales = useRef(datos);
  // Última dirección ubicada en el mapa: no se vuelve a buscar si no cambió (en la edición, la ya guardada)
  const ultimaUbicada = useRef(sede?.latitud != null ? consultaDe(sede) : "");
  const editando = sede !== undefined;
  const yaEraPrincipal = base?.principal ?? esPrimera;

  useEffect(() => {
    datosActuales.current = datos;
  });

  useEffect(() => {
    let vigente = true;
    sedesServicio
      .ubigeo()
      .then((departamentos) => {
        if (vigente) setCatalogo(departamentos);
      })
      .catch((e: unknown) => {
        if (vigente && !esCancelacion(e)) setErrorCatalogo(true);
      });
    return () => {
      vigente = false;
    };
  }, [intentoCatalogo]);

  const departamentoElegido = catalogo?.find((departamento) => departamento.nombre === datos.departamento);
  const provinciaElegida = departamentoElegido?.provincias.find((provincia) => provincia.nombre === datos.provincia);
  const opcionesDepartamento = comoOpciones(catalogo?.map((departamento) => departamento.nombre) ?? []);
  const opcionesProvincia = comoOpciones(departamentoElegido?.provincias.map((provincia) => provincia.nombre) ?? []);
  const opcionesDistrito = comoOpciones(provinciaElegida?.distritos ?? []);

  const erroresFront = intentado ? validar(datos) : {};
  const errorDe = (campo: keyof DatosSede) => erroresFront[campo] ?? error?.errorDe(campo);
  const errorUbicacion = error?.errorDe("ubicacion") ?? error?.errorDe("latitud") ?? error?.errorDe("longitud");
  const mostrarAlerta = error !== null && !ERRORES_DE_CAMPO.has(error.codigo);
  const posicion: Coordenadas | null =
    datos.latitud !== null && datos.longitud !== null ? { lat: datos.latitud, lng: datos.longitud } : null;

  function cambiar<C extends keyof DatosSede>(campo: C) {
    return (valor: DatosSede[C]) => {
      setDatos((actuales) => ({ ...actuales, [campo]: valor }));
      if (error && ERRORES_DE_CAMPO.has(error.codigo)) setError(null);
    };
  }

  function cambiarUbicacion(punto: Coordenadas | null) {
    setDatos((actuales) => ({ ...actuales, latitud: punto?.lat ?? null, longitud: punto?.lng ?? null }));
    if (!punto) setLugarPunto(null);
  }

  /** Al cambiar el departamento o la provincia, lo que dependía de ellos se vuelve a elegir. */
  function elegirDepartamento(departamento: string) {
    setDatos((actuales) => ({ ...actuales, departamento, provincia: "", distrito: "" }));
  }

  function elegirProvincia(provincia: string) {
    setDatos((actuales) => ({ ...actuales, provincia, distrito: "" }));
  }

  /** Pasa la dirección de Google al formulario: calle y número, y el ubigeo si lo reconoce en el catálogo. */
  function usarDireccion(lugar: LugarEncontrado) {
    const ubigeo = catalogo ? reconocerUbigeo(lugar.componentes, catalogo) : null;
    const nuevos = { ...datosActuales.current, direccion: lugar.direccion.slice(0, 150), ...(ubigeo ?? {}) };
    ultimaUbicada.current = consultaDe(nuevos); // ya está en el mapa: salir del campo no lo mueve
    setDatos((actuales) => ({ ...actuales, direccion: nuevos.direccion, ...(ubigeo ?? {}) }));
    setLugarPunto(null);
  }

  /**
   * El punto cambió desde el mapa o la búsqueda: si la dirección está vacía se llena sola; si ya se escribió una,
   * se propone la del punto para no borrar lo escrito.
   */
  function ofrecerDireccion(lugar: LugarEncontrado | null) {
    if (!lugar) {
      setLugarPunto(null);
    } else if (!datosActuales.current.direccion.trim()) {
      usarDireccion(lugar);
    } else {
      setLugarPunto(lugar.direccion === datosActuales.current.direccion.trim() ? null : lugar);
    }
  }

  /** Clic o arrastre en el mapa: guarda el punto y busca su dirección. */
  async function marcarEnMapa(punto: Coordenadas) {
    ultimaUbicada.current = consultaDe(datosActuales.current); // el punto a mano manda hasta que cambie la dirección
    cambiarUbicacion(punto);
    setAvisoMapa(null);
    if (!GOOGLE_MAPS_API_KEY) return;
    try {
      ofrecerDireccion(await direccionDelPunto(GOOGLE_MAPS_API_KEY, punto));
    } catch {
      // Leer la dirección del punto es solo una ayuda: el punto ya quedó marcado, no se avisa nada
    }
  }

  /** Lugar elegido en la barra de búsqueda. */
  function elegirLugar(lugar: LugarEncontrado) {
    ultimaUbicada.current = consultaDe(datosActuales.current);
    setAvisoMapa(null);
    cambiarUbicacion(lugar.coordenadas);
    ofrecerDireccion(lugar);
  }

  /**
   * La dirección escrita se marca sola en el mapa al salir del campo o al elegir el distrito
   * (solo si cambió desde la última vez, para no mover un punto que se ajustó a mano).
   */
  async function ubicarEscrita(partes: PartesDireccion) {
    const consulta = consultaDe(partes);
    if (!GOOGLE_MAPS_API_KEY || !partes.direccion.trim() || consulta === ultimaUbicada.current) return;
    ultimaUbicada.current = consulta;
    const { distrito } = partes;
    setUbicando(true);
    setAvisoMapa(null);
    try {
      const lugar = await ubicarDireccion(GOOGLE_MAPS_API_KEY, consulta);
      if (!lugar) {
        setAvisoMapa("No encontramos esa dirección en el mapa. Búscala en la barra o marca el punto.");
        return;
      }
      cambiarUbicacion(lugar.coordenadas);
      setLugarPunto(null);
      // Si aún no se eligió el distrito, se completa con el que reconoce Google
      const ubigeo = catalogo && !distrito ? reconocerUbigeo(lugar.componentes, catalogo) : null;
      if (ubigeo) setDatos((actuales) => ({ ...actuales, ...ubigeo }));
    } catch (e) {
      ultimaUbicada.current = ""; // falló: al volver a salir del campo se intenta de nuevo
      setAvisoMapa(mensajeMapa(e));
    } finally {
      setUbicando(false);
    }
  }

  /** En la edición solo se envía lo que cambió frente a lo guardado. */
  function cambios(limpios: DatosSede, guardada: Sede): PeticionEditarSede {
    const resultado: PeticionEditarSede = {};
    for (const campo of CAMPOS) {
      if (limpios[campo] !== guardada[campo]) (resultado as Record<string, unknown>)[campo] = limpios[campo];
    }
    // La ubicación va completa: si cambió una coordenada, se envían las dos
    if ("latitud" in resultado || "longitud" in resultado) {
      resultado.latitud = limpios.latitud;
      resultado.longitud = limpios.longitud;
    }
    return resultado;
  }

  async function guardar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (guardando) return;
    setIntentado(true);
    if (Object.keys(validar(datos)).length || errorFoto) return;

    const limpios = limpiar(datos);
    setGuardando(true);
    setError(null);
    let actual = base;
    const confirmar = (nueva: Sede) => {
      actual = nueva;
      setBase(nueva);
      onActualizado(nueva);
    };
    try {
      // 1. Datos
      if (!actual) {
        confirmar(await sedesServicio.crear(limpios));
      } else {
        const datosCambiados = cambios(limpios, actual);
        if (Object.keys(datosCambiados).length) confirmar(await sedesServicio.editar(actual.identificador, datosCambiados));
      }
      if (!actual) return;
      // 2. Foto
      if (fotoNueva) {
        confirmar(await sedesServicio.subirFoto(actual.identificador, fotoNueva.archivo));
        setFotoNueva(null);
      } else if (quitarFoto && actual.foto_url) {
        confirmar(await sedesServicio.quitarFoto(actual.identificador));
        setQuitarFoto(false);
      }
      // 3. Estado y sede principal
      if (activa !== actual.activa) confirmar(await sedesServicio.cambiarEstado(actual.identificador, activa));
      if (principal && !actual.principal) confirmar(await sedesServicio.establecerPrincipal(actual.identificador));
      onGuardado(actual, !editando);
    } catch (e) {
      const errorApi = ErrorApi.desde(e);
      setError(errorApi);
      if (errorApi.errorDe("foto")) setErrorFoto(errorApi.errorDe("foto"));
    } finally {
      setGuardando(false);
    }
  }

  const textoBoton = guardando ? "Guardando…" : editando ? "Guardar cambios" : base ? "Terminar de guardar" : "Registrar sede";

  return (
    <PanelLateral
      titulo={editando ? "Editar sede" : "Nueva sede"}
      bloqueado={guardando}
      onCerrar={onCerrar}
      pie={
        <>
          <Boton variante="discreto" onClick={onCerrar} deshabilitado={guardando}>
            Cancelar
          </Boton>
          <Boton tipo="submit" tamano="compacto" cargando={guardando} formulario="formulario-sede">
            {textoBoton}
          </Boton>
        </>
      }
    >
      <form id="formulario-sede" className={estilos.formulario} onSubmit={guardar} noValidate>
        {mostrarAlerta && <Alerta>{mensajeParaMostrar(error)}</Alerta>}
        {!editando && base && (
          <Alerta tipo="aviso">La sede ya quedó registrada. Guarda de nuevo para terminar lo que faltó.</Alerta>
        )}

        <Seccion numero={1} titulo="Información básica">
          <CampoTexto
            etiqueta="Nombre de la sede"
            valor={datos.nombre}
            onCambiar={cambiar("nombre")}
            autoComplete="off"
            autoFocus={!editando}
            error={errorDe("nombre")}
          />
          <CampoAreaTexto
            etiqueta="Descripción (opcional)"
            valor={datos.descripcion}
            onCambiar={cambiar("descripcion")}
            maximo={300}
            pista="Ej.: Sede con piscina semiolímpica y zona funcional."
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
          {errorCatalogo && (
            <Alerta>
              No se pudo cargar la lista de departamentos, provincias y distritos.{" "}
              <button
                type="button"
                className={estilos.enlace}
                onClick={() => {
                  setErrorCatalogo(false);
                  setIntentoCatalogo((intento) => intento + 1);
                }}
              >
                Reintentar
              </button>
            </Alerta>
          )}
          <div className={estilos.fila3}>
            <CampoSeleccion
              etiqueta="Departamento"
              valor={datos.departamento}
              onCambiar={elegirDepartamento}
              opciones={opcionesDepartamento}
              vacio={catalogo ? "Elige…" : "Cargando…"}
              deshabilitado={!catalogo}
              error={errorDe("departamento")}
            />
            <CampoSeleccion
              etiqueta="Provincia"
              valor={datos.provincia}
              onCambiar={elegirProvincia}
              opciones={opcionesProvincia}
              vacio={catalogo ? "Elige…" : "Cargando…"}
              deshabilitado={!departamentoElegido}
              error={errorDe("provincia")}
            />
            <CampoSeleccion
              etiqueta="Distrito"
              valor={datos.distrito}
              onCambiar={(distrito) => {
                cambiar("distrito")(distrito);
                void ubicarEscrita({ ...datosActuales.current, distrito });
              }}
              opciones={opcionesDistrito}
              vacio={catalogo ? "Elige…" : "Cargando…"}
              deshabilitado={!provinciaElegida}
              error={errorDe("distrito")}
            />
          </div>
          <CampoTexto
            etiqueta="Dirección (calle, número, referencia)"
            valor={datos.direccion}
            onCambiar={cambiar("direccion")}
            onSalir={() => void ubicarEscrita(datosActuales.current)}
            autoComplete="off"
            error={errorDe("direccion")}
          />

          <div className={estilos.mapa}>
            <div className={estilos.cabeceraMapa}>
              <span className={estilos.etiqueta}>
                Ubicación en el mapa
              </span>
              <div className={estilos.accionesMapa}>
                {ubicando && <span className={estilos.aviso}>Ubicando la dirección…</span>}
                {posicion && (
                  <button type="button" className={estilos.enlace} onClick={() => cambiarUbicacion(null)}>
                    Quitar ubicación
                  </button>
                )}
              </div>
            </div>
            {GOOGLE_MAPS_API_KEY && (
              <BuscadorLugares
                cerca={posicion ?? undefined}
                onElegir={elegirLugar}
                onError={(e) => setAvisoMapa(mensajeMapa(e))}
              />
            )}
            <MapaUbicacion
              posicion={posicion}
              onCambiar={(punto) => void marcarEnMapa(punto)}
              titulo="Ubicación de la sede"
            />
            {lugarPunto && (
              <div className={estilos.propuesta} role="status">
                <IconoUbicacion tamano={18} />
                <p>
                  <small>Dirección del punto marcado</small>
                  {lugarPunto.completa}
                </p>
                <button type="button" onClick={() => usarDireccion(lugarPunto)}>
                  Usar esta dirección
                </button>
              </div>
            )}
            {avisoMapa && <p className={estilos.aviso}>{avisoMapa}</p>}
            {errorUbicacion && <p className={estilos.error}>{errorUbicacion}</p>}
          </div>
        </Seccion>

        <Seccion numero={3} titulo="Contacto">
          <div className={estilos.fila2}>
            <CampoTexto
              etiqueta="Teléfono principal"
              valor={datos.telefono}
              onCambiar={cambiar("telefono")}
              icono={<IconoTelefono />}
              autoComplete="off"
              error={errorDe("telefono")}
            />
            <CampoTexto
              etiqueta="Teléfono secundario (opcional)"
              valor={datos.telefono_secundario}
              onCambiar={cambiar("telefono_secundario")}
              icono={<IconoTelefono />}
              autoComplete="off"
              error={errorDe("telefono_secundario")}
            />
          </div>
          <CampoTexto
            etiqueta="Correo de la sede (opcional)"
            tipo="email"
            valor={datos.correo}
            onCambiar={cambiar("correo")}
            icono={<IconoCorreo />}
            autoComplete="off"
            error={errorDe("correo")}
          />
        </Seccion>

        <Seccion numero={4} titulo="Configuración">
          <div className={estilos.fila2}>
            <CampoHora
              etiqueta="Abre a las"
              valor={datos.hora_apertura}
              onCambiar={cambiar("hora_apertura")}
              error={errorDe("hora_apertura")}
            />
            <CampoHora
              etiqueta="Cierra a las"
              valor={datos.hora_cierre}
              onCambiar={cambiar("hora_cierre")}
              error={errorDe("hora_cierre")}
            />
          </div>
          {editando && (
            <Interruptor
              titulo="Sede activa"
              detalle={yaEraPrincipal ? "La sede principal siempre está activa." : "Su historial se conserva al desactivarla."}
              activo={activa}
              onCambiar={(valor) => {
                setActiva(valor);
                if (!valor) setPrincipal(false);
              }}
              deshabilitado={yaEraPrincipal || guardando}
            />
          )}
          <Interruptor
            titulo="Sede principal"
            detalle={
              esPrimera && !editando
                ? "La primera sede siempre es la principal."
                : yaEraPrincipal
                  ? "Para cambiarla, marca otra sede como principal."
                  : "Sus administradores tienen acceso total al panel."
            }
            activo={principal}
            onCambiar={setPrincipal}
            deshabilitado={yaEraPrincipal || !activa || guardando}
          />
        </Seccion>
      </form>
    </PanelLateral>
  );
}
