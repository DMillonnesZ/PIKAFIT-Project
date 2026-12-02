import { useEffect, useMemo, useState } from "react";
import { TarjetaIndicador } from "@/componentes/inicio/TarjetaIndicador";
import { FilaPersonal } from "@/componentes/personal/FilaPersonal";
import { FormularioPersonal } from "@/componentes/personal/FormularioPersonal";
import { GrupoPersonal } from "@/componentes/personal/GrupoPersonal";
import { Boton } from "@/componentes/ui/Boton";
import { Dialogo } from "@/componentes/ui/Dialogo";
import { IconoBuscar, IconoMas, IconoUsuarios } from "@/componentes/ui/Iconos";
import { Notificacion } from "@/componentes/ui/Notificacion";
import { Paginacion } from "@/componentes/ui/Paginacion";
import { PantallaCarga } from "@/componentes/ui/PantallaCarga";
import { GRUPOS_JEFES, GRUPOS_PERSONAL, TEXTO_ESTADO, type GrupoPersonal as Grupo } from "@/constantes/personal";
import { useSesion } from "@/hooks/useSesion";
import { ErrorDeCarga } from "@/paginas/errores/ErrorPantallaCompleta";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { personalServicio, type GestorPersonal } from "@/servicios/personalServicio";
import { clinicasServicio } from "@/servicios/clinicasServicio";
import { sedesServicio } from "@/servicios/sedesServicio";
import type { Cargo, MiembroPersonal } from "@/tipos/personal";
import type { Clinica } from "@/tipos/clinicas";
import type { Sede } from "@/tipos/sedes";
import { esGeneral } from "@/utils/alcance";
import { codigoDe, normalizarBusqueda } from "@/utils/identificadores";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import estilos from "./Personal.module.css";

/** Al registrar una cuenta ya se envió su código: el back pide un minuto antes del siguiente. */
const ESPERA_REENVIO_SEGUNDOS = 60;
const POR_PAGINA = 6; // cuentas por rol antes de pasar a la página 2, 3…

interface Aviso {
  /** Cambia en cada aviso para que la notificación vuelva a entrar aunque ya estuviera visible. */
  id: number;
  tipo: "exito" | "error";
  titulo: string;
  mensaje: string;
}

/** Ventana abierta: alta, edición o advertencia antes de eliminar. */
type Ventana =
  | { tipo: "alta" }
  | { tipo: "edicion"; miembro: MiembroPersonal }
  | { tipo: "eliminar"; miembro: MiembroPersonal };

function nombreDe(miembro: MiembroPersonal): string {
  return `${miembro.nombres} ${miembro.apellidos}`;
}

/** Las cuentas de una tarjeta en círculos (en la lista del "+N", con su estado). */
function enCirculos(miembros: MiembroPersonal[], etiqueta: string) {
  return {
    total: miembros.length,
    etiqueta,
    lista: miembros.map((miembro) => ({
      identificador: miembro.identificador,
      nombre: nombreDe(miembro),
      detalle: TEXTO_ESTADO[miembro.estado],
    })),
  };
}

/** Reemplaza (o agrega) la cuenta en la lista sin volver a pedirla al back. */
function conMiembro(lista: MiembroPersonal[], miembro: MiembroPersonal): MiembroPersonal[] {
  const codigo = codigoDe(miembro.identificador);
  const existe = lista.some((otro) => codigoDe(otro.identificador) === codigo);
  const nueva = existe
    ? lista.map((otro) => (codigoDe(otro.identificador) === codigo ? miembro : otro))
    : [...lista, miembro];
  return nueva.sort((a, b) => `${a.apellidos} ${a.nombres}`.localeCompare(`${b.apellidos} ${b.nombres}`, "es"));
}

/** Qué personal gestiona la pantalla y con qué servicio. */
export interface ConfigPersonal {
  titulo: string;
  subtitulo: string;
  buscador: string;
  /** Texto del botón para registrar una cuenta (no lo hay si solo se consulta). */
  agregar?: string;
  cargando: string;
  grupos: readonly Grupo[];
  servicio: GestorPersonal;
  /** Clínica: todas las cuentas tienen este cargo y su clínica (no se eligen cargo, sede ni clínica). */
  cargoFijo?: Cargo;
  /** Solo consulta: sin alta, edición ni acciones (y el back no envía el DNI). */
  soloLectura?: boolean;
}

const PERSONAL_GERENCIA: ConfigPersonal = {
  titulo: "Personal",
  subtitulo: "Cuentas de la gerencia, de los jefes de sede y de los jefes de clínica.",
  buscador: "Buscar por nombre, correo, DNI, sede o clínica…",
  agregar: "Agregar personal",
  cargando: "Cargando el personal…",
  grupos: GRUPOS_PERSONAL,
  servicio: personalServicio,
};

const PERSONAL_CONSULTA: ConfigPersonal = {
  titulo: "Personal",
  subtitulo: "Los jefes de cada sede y de cada clínica. Solo la gerencia general los registra o modifica.",
  buscador: "Buscar por nombre, correo, sede o clínica…",
  cargando: "Cargando el personal…",
  grupos: GRUPOS_JEFES,
  servicio: personalServicio,
  soloLectura: true,
};

/**
 * Personal del gimnasio (HU-005 asignación de cargos y HU-007 alta): la gerencia general gestiona a la gerencia y a
 * los jefes de sede y de clínica; un jefe de sede los consulta. Los recepcionistas los gestiona cada clínica.
 * El back vuelve a validar cada acción y la registra en la bitácora.
 */
export function Personal() {
  const { administrador } = useSesion();
  return <PaginaPersonal config={esGeneral(administrador) ? PERSONAL_GERENCIA : PERSONAL_CONSULTA} />;
}

/** Lista por grupos, alta, edición, activación, reenvío del código y eliminación de las cuentas. */
export function PaginaPersonal({ config }: { config: ConfigPersonal }) {
  const { titulo, subtitulo, buscador, agregar, cargando, grupos, servicio, cargoFijo, soloLectura = false } = config;
  // Las sedes y clínicas solo hacen falta para elegirlas en el formulario de la gerencia
  const eligeAsignacion = !cargoFijo && !soloLectura;
  const { administrador } = useSesion();
  const [personal, setPersonal] = useState<MiembroPersonal[] | null>(null);
  // Sedes activas: para elegir la sede de un jefe de sede (HU-006)
  const [sedes, setSedes] = useState<Sede[]>([]);
  // Clínicas activas: para elegir la clínica de un jefe de clínica (HU-010)
  const [clinicas, setClinicas] = useState<Clinica[]>([]);
  const [errorCarga, setErrorCarga] = useState<ErrorApi | null>(null);
  const [intentoCarga, setIntentoCarga] = useState(0);
  const [busqueda, setBusqueda] = useState("");
  // Página de cada rol; con otra búsqueda todos vuelven a la primera
  const [paginas, setPaginas] = useState<{ busqueda: string; porCargo: Partial<Record<Cargo, number>> }>({
    busqueda: "",
    porCargo: {},
  });
  const [ventana, setVentana] = useState<Ventana | null>(null);
  const [procesando, setProcesando] = useState<string | null>(null); // código de la cuenta en curso
  // Segundos que faltan por cuenta para pedir otro código: al registrarla o reenviar ya se mandó uno
  const [esperas, setEsperas] = useState<Record<string, number>>({});
  const hayEsperas = Object.keys(esperas).length > 0;

  useEffect(() => {
    if (!hayEsperas) return;
    const reloj = window.setInterval(() => {
      setEsperas((actuales) =>
        Object.fromEntries(
          Object.entries(actuales)
            .map(([cuenta, segundos]) => [cuenta, segundos - 1] as const)
            .filter(([, segundos]) => segundos > 0),
        ),
      );
    }, 1000);
    return () => window.clearInterval(reloj);
  }, [hayEsperas]);

  function esperar(identificador: string, segundos: number) {
    setEsperas((actuales) => ({ ...actuales, [identificador]: Math.ceil(segundos) }));
  }
  const [aviso, setAviso] = useState<Aviso | null>(null);

  useEffect(() => {
    const control = new AbortController();
    async function cargar() {
      try {
        const [lista, todas, afiliadas] = await Promise.all([
          servicio.listar({ signal: control.signal }),
          eligeAsignacion ? sedesServicio.listar({ signal: control.signal }) : [],
          eligeAsignacion ? clinicasServicio.listar({ signal: control.signal }) : [],
        ]);
        setSedes(todas.filter((sede) => sede.activa));
        setClinicas(afiliadas.filter((clinica) => clinica.activa));
        setPersonal(lista);
        setErrorCarga(null);
      } catch (error) {
        if (esCancelacion(error)) return;
        setErrorCarga(ErrorApi.desde(error));
      }
    }
    void cargar();
    return () => control.abort();
  }, [intentoCarga, servicio, eligeAsignacion]);

  const miCodigo = administrador ? codigoDe(administrador.identificador) : "";
  const filtrados = useMemo(() => {
    const texto = normalizarBusqueda(busqueda);
    if (!personal || !texto) return personal ?? [];
    return personal.filter((miembro) =>
      normalizarBusqueda(
        `${miembro.nombres} ${miembro.apellidos} ${miembro.correo} ${miembro.dni ?? ""} ${miembro.sede?.nombre ?? ""} ${miembro.clinica?.nombre ?? ""}`,
      ).includes(texto),
    );
  }, [personal, busqueda]);

  function avisar(tipo: Aviso["tipo"], titulo: string, mensaje: string) {
    setAviso((anterior) => ({ id: (anterior?.id ?? 0) + 1, tipo, titulo, mensaje }));
  }

  async function eliminar(miembro: MiembroPersonal) {
    const codigo = codigoDe(miembro.identificador);
    setProcesando(codigo);
    try {
      await servicio.eliminar(miembro.identificador);
      setPersonal((lista) => (lista ?? []).filter((otro) => codigoDe(otro.identificador) !== codigo));
      setVentana(null);
      avisar("exito", "Cuenta eliminada", `${nombreDe(miembro)} ya no está en la lista. El historial se conserva.`);
    } catch (error) {
      setVentana(null);
      avisar("error", "No se pudo eliminar la cuenta", mensajeParaMostrar(ErrorApi.desde(error)));
    } finally {
      setProcesando(null);
    }
  }

  async function reenviar(miembro: MiembroPersonal) {
    setProcesando(codigoDe(miembro.identificador));
    try {
      const respuesta = await servicio.reenviarActivacion(miembro.identificador);
      esperar(miembro.identificador, respuesta.reenvio_segundos);
      avisar("exito", "Código reenviado", `Enviamos un nuevo código de activación a ${miembro.correo}.`);
    } catch (error) {
      const fallo = ErrorApi.desde(error);
      if (fallo.codigo === "DEMASIADAS_SOLICITUDES" && fallo.reintentarEn) {
        esperar(miembro.identificador, fallo.reintentarEn); // el botón muestra cuánto falta
      }
      avisar("error", "No se pudo reenviar el código", mensajeParaMostrar(fallo));
    } finally {
      setProcesando(null);
    }
  }

  if (errorCarga) {
    return (
      <ErrorDeCarga
        error={errorCarga}
        onReintentar={() => {
          setErrorCarga(null);
          setIntentoCarga((intento) => intento + 1);
        }}
      />
    );
  }

  if (!personal) return <PantallaCarga mensaje={cargando} />;

  const activos = personal.filter((miembro) => miembro.estado === "activo").length;
  const pendientes = personal.filter((miembro) => miembro.estado === "pendiente").length;

  return (
    <section className={estilos.pagina}>
      <header className={`${estilos.cabecera} anim-entrar-arriba`}>
        <div className={estilos.encabezado}>
          <h1 className={estilos.titulo}>{titulo}</h1>
          <p className={estilos.subtitulo}>{subtitulo}</p>
        </div>
        <div className={estilos.herramientas}>
          <label className={estilos.buscador}>
            <IconoBuscar />
            <span className="solo-lectores">Buscar</span>
            <input
              type="search"
              value={busqueda}
              onChange={(evento) => setBusqueda(evento.target.value)}
              placeholder={buscador}
            />
          </label>
          {agregar && !soloLectura && (
            <Boton tamano="compacto" icono={<IconoMas />} onClick={() => setVentana({ tipo: "alta" })}>
              {agregar}
            </Boton>
          )}
        </div>
      </header>

      <div className={estilos.tarjetas}>
        <TarjetaIndicador
          titulo={grupos.length > 1 ? "Total de personal" : grupos[0].corto}
          Icono={IconoUsuarios}
          valor={personal.length}
          detalle={`${activos} ${activos === 1 ? "activo" : "activos"} · ${pendientes} por activar`}
          // Con varios cargos, los círculos van en la tarjeta de cada uno; con uno solo, aquí
          personas={grupos.length > 1 ? null : enCirculos(personal, grupos[0].corto)}
          vacio=""
          retraso={60}
        />
        {grupos.length > 1 &&
          grupos.map((grupo, i) => (
            <TarjetaIndicador
              key={grupo.cargo}
              titulo={grupo.corto}
              Icono={grupo.Icono}
              valor={personal.filter((miembro) => miembro.cargo === grupo.cargo).length}
              personas={enCirculos(
                personal.filter((miembro) => miembro.cargo === grupo.cargo),
                grupo.corto,
              )}
              vacio=""
              retraso={120 + i * 60}
            />
          ))}
      </div>

      <div className={estilos.grupos}>
        {grupos.map((grupo, i) => {
          const miembros = filtrados.filter((miembro) => miembro.cargo === grupo.cargo);
          const totalPaginas = Math.max(1, Math.ceil(miembros.length / POR_PAGINA));
          const guardada = paginas.busqueda === busqueda ? (paginas.porCargo[grupo.cargo] ?? 1) : 1;
          const pagina = Math.min(guardada, totalPaginas);
          const visibles = miembros.slice((pagina - 1) * POR_PAGINA, pagina * POR_PAGINA);
          return (
            <GrupoPersonal
              key={grupo.cargo}
              titulo={grupo.titulo}
              Icono={grupo.Icono}
              cantidad={miembros.length}
              vacio={busqueda.trim() ? `Nadie coincide con «${busqueda.trim()}».` : grupo.vacio}
              retraso={300 + i * 80}
              pie={
                totalPaginas > 1 && (
                  <Paginacion
                    pagina={pagina}
                    paginas={totalPaginas}
                    onCambiar={(nueva) =>
                      setPaginas((actual) => ({
                        busqueda,
                        porCargo: { ...(actual.busqueda === busqueda ? actual.porCargo : {}), [grupo.cargo]: nueva },
                      }))
                    }
                  />
                )
              }
            >
              {visibles.map((miembro) => (
                <FilaPersonal
                  key={miembro.identificador}
                  miembro={miembro}
                  esUsted={codigoDe(miembro.identificador) === miCodigo}
                  conClinica={!cargoFijo}
                  soloLectura={soloLectura}
                  reenviando={procesando === codigoDe(miembro.identificador)}
                  esperaSegundos={esperas[miembro.identificador] ?? 0}
                  onEditar={() => setVentana({ tipo: "edicion", miembro })}
                  onEliminar={() => setVentana({ tipo: "eliminar", miembro })}
                  onReenviar={() => void reenviar(miembro)}
                />
              ))}
            </GrupoPersonal>
          );
        })}
      </div>

      {(ventana?.tipo === "alta" || ventana?.tipo === "edicion") && (
        <FormularioPersonal
          miembro={ventana.tipo === "edicion" ? ventana.miembro : undefined}
          esUsted={ventana.tipo === "edicion" && codigoDe(ventana.miembro.identificador) === miCodigo}
          hayGerente={(personal ?? []).some(
            (otro) =>
              otro.cargo === "gerente_general" &&
              (ventana.tipo !== "edicion" || codigoDe(otro.identificador) !== codigoDe(ventana.miembro.identificador)),
          )}
          sedes={sedes}
          clinicas={clinicas}
          servicio={servicio}
          cargoFijo={cargoFijo}
          onCerrar={() => setVentana(null)}
          onActualizado={(miembro) => setPersonal((lista) => conMiembro(lista ?? [], miembro))}
          onGuardado={(miembro) => {
            setPersonal((lista) => conMiembro(lista ?? [], miembro));
            setVentana(null);
            if (ventana.tipo === "alta") {
              esperar(miembro.identificador, ESPERA_REENVIO_SEGUNDOS);
              avisar("exito", "Personal registrado", `Enviamos el código de activación a ${miembro.correo}.`);
            } else {
              avisar("exito", "Cambios guardados", `Se actualizaron los datos de ${nombreDe(miembro)}.`);
            }
          }}
        />
      )}

      {ventana?.tipo === "eliminar" && (
        <ConfirmarEliminar
          miembro={ventana.miembro}
          procesando={procesando !== null}
          onConfirmar={() => void eliminar(ventana.miembro)}
          onCerrar={() => setVentana(null)}
        />
      )}

      {aviso && (
        <Notificacion
          key={aviso.id}
          tipo={aviso.tipo}
          titulo={aviso.titulo}
          mensaje={aviso.mensaje}
          duracion={aviso.tipo === "error" ? 6000 : 4000}
          onCerrar={() => setAviso(null)}
        />
      )}
    </section>
  );
}

interface PropsConfirmar {
  miembro: MiembroPersonal;
  procesando: boolean;
  onConfirmar: () => void;
  onCerrar: () => void;
}

/** Advertencia antes de eliminar: la cuenta sale de la lista, pero su historial queda registrado. */
function ConfirmarEliminar({ miembro, procesando, onConfirmar, onCerrar }: PropsConfirmar) {
  return (
    <Dialogo titulo="¿Eliminar esta cuenta?" bloqueado={procesando} onCerrar={onCerrar}>
      <div className={estilos.advertencia}>
        <p>
          <strong>{nombreDe(miembro)}</strong> ({miembro.correo}) desaparecerá de la lista y no podrá iniciar sesión.
          Esta acción no se puede deshacer desde el panel.
        </p>
        <ul>
          <li>Su historial se conserva: lo que hizo y esta eliminación quedan en la bitácora.</li>
          <li>Su correo y su DNI quedan libres, por si necesitas registrarla de nuevo con los datos correctos.</li>
          <li>Si solo es por un tiempo, mejor desactívala desde Editar.</li>
        </ul>
      </div>
      <div className={estilos.accionesDialogo}>
        <Boton variante="discreto" onClick={onCerrar} deshabilitado={procesando}>
          Cancelar
        </Boton>
        <Boton variante="peligro" tamano="compacto" cargando={procesando} onClick={onConfirmar}>
          Eliminar cuenta
        </Boton>
      </div>
    </Dialogo>
  );
}
