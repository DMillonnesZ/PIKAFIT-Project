import { useEffect, useRef, useState, type FormEvent, type RefObject } from "react";
import { EscanerCamara } from "@/componentes/asistencias/EscanerCamara";
import { PanelHistorial } from "@/componentes/asistencias/PanelHistorial";
import { ResultadoLectura } from "@/componentes/asistencias/ResultadoLectura";
import { TablaMovimientos } from "@/componentes/asistencias/TablaMovimientos";
import { SelectorRango } from "@/componentes/reportes/SelectorRango";
import {
  IconoEscanear,
  IconoFlechaDerecha,
  IconoQr,
  IconoReloj,
  IconoTeclado,
  IconoTendenciaSube,
} from "@/componentes/ui/Iconos";
import { FILAS_ULTIMAS, FILTROS_HISTORIAL_VACIOS, RANGOS_HISTORIAL, RANGOS_ULTIMAS } from "@/constantes/asistencias";
import { useSesion } from "@/hooks/useSesion";
import { asistenciasServicio } from "@/servicios/asistenciasServicio";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { sedesServicio } from "@/servicios/sedesServicio";
import type { FiltrosMovimientos, Lectura, PaginaMovimientos, RegistroAsistencia } from "@/tipos/asistencias";
import type { ClaveRango } from "@/tipos/reportes";
import type { Sede } from "@/tipos/sedes";
import { esGeneral, sedeDe } from "@/utils/alcance";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import estilos from "./Asistencias.module.css";

type Pestana = "escanear" | "historial";
/** camara: la del equipo lee el pase · lector: un lector QR USB que escribe el pase como un teclado. */
type Modo = "camara" | "lector";

const CLAVE_SEDE = "pikafit.escaner.sede"; // la sede y el modo se recuerdan en esta computadora
const CLAVE_MODO = "pikafit.escaner.modo";
const TITULOS_ERROR: Partial<Record<string, string>> = {
  PASE_INVALIDO: "Código no reconocido",
  PASE_VENCIDO: "Pase vencido",
  ACCESO_NO_PERMITIDO: "Acceso no permitido",
  NO_ENCONTRADO: "Socio no encontrado",
};

function leerGuardado(clave: string): string {
  try {
    return localStorage.getItem(clave) ?? "";
  } catch {
    return "";
  }
}

function guardar(clave: string, valor: string) {
  try {
    localStorage.setItem(clave, valor);
  } catch {
    // sin almacenamiento: se vuelve a elegir al entrar
  }
}

/**
 * Asistencias del gimnasio. "Escanear QR": la cámara del equipo (o un lector QR USB) lee el pase del socio y registra
 * su ingreso o su salida; sin pase, se registra por DNI. "Historial": todos los ingresos y salidas del rango.
 * El back valida el pase, el estado del socio, la sede y si toca ingreso o salida.
 */
export function Asistencias() {
  const { administrador } = useSesion();
  const general = esGeneral(administrador);
  const sedePropia = sedeDe(administrador);
  const campoLector = useRef<HTMLInputElement>(null);
  const [pestana, setPestana] = useState<Pestana>("escanear");
  const [modo, setModo] = useState<Modo>(() => (leerGuardado(CLAVE_MODO) === "lector" ? "lector" : "camara"));
  const lectorActivo = useLectorActivo(campoLector, modo);
  const [qr, setQr] = useState("");
  const [dni, setDni] = useState("");
  const [enviando, setEnviando] = useState(false);
  const [lectura, setLectura] = useState<Lectura | null>(null);
  const [sedes, setSedes] = useState<Sede[]>([]);
  const [sedeEscaner, setSedeEscaner] = useState(() => leerGuardado(CLAVE_SEDE) || sedePropia?.identificador || "");
  const [rangoUltimas, setRangoUltimas] = useState<ClaveRango>("hoy");
  const [ultimas, setUltimas] = useState<PaginaMovimientos | null>(null);
  const [version, setVersion] = useState(0);
  const [historial, setHistorial] = useState<FiltrosMovimientos>(FILTROS_HISTORIAL_VACIOS);

  // La general elige la sede del escáner entre las activas; la de sede usa siempre la suya
  useEffect(() => {
    if (!general) return;
    const control = new AbortController();
    sedesServicio
      .listar({ signal: control.signal })
      .then((todas) => {
        const activas = todas.filter((sede) => sede.activa);
        setSedes(activas);
        setSedeEscaner((actual) =>
          activas.some((sede) => sede.identificador === actual) ? actual : (activas[0]?.identificador ?? ""),
        );
      })
      .catch(() => setSedes([]));
    return () => control.abort();
  }, [general]);

  const sedeConsulta = general ? sedeEscaner : "";

  // Últimas asistencias bajo el escáner (de la sede del escáner)
  useEffect(() => {
    if (pestana !== "escanear") return;
    const control = new AbortController();
    const filtros: FiltrosMovimientos = {
      ...FILTROS_HISTORIAL_VACIOS,
      rango: { rango: rangoUltimas, desde: "", hasta: "" },
      sede: sedeConsulta,
    };
    asistenciasServicio
      .movimientos(filtros, 1, FILAS_ULTIMAS, { signal: control.signal })
      .then(setUltimas)
      .catch((error: unknown) => {
        if (!esCancelacion(error)) setUltimas(null);
      });
    return () => control.abort();
  }, [pestana, rangoUltimas, sedeConsulta, version]);

  useEffect(() => {
    if (pestana === "escanear") campoLector.current?.focus();
  }, [pestana, modo]);

  function enfocarLector() {
    window.setTimeout(() => campoLector.current?.focus(), 0);
  }

  function cambiarModo(nuevo: Modo) {
    setModo(nuevo);
    guardar(CLAVE_MODO, nuevo);
    enfocarLector();
  }

  /** Manda la lectura al back y muestra el resultado; true si quedó registrada. */
  async function registrar(enviar: () => Promise<RegistroAsistencia>): Promise<boolean> {
    if (enviando) return false;
    if (general && !sedeEscaner) {
      setLectura({ tipo: "error", titulo: "Elige la sede", mensaje: "Elige arriba la sede donde está este escáner." });
      return false;
    }
    setEnviando(true);
    try {
      const registro = await enviar();
      setLectura({ tipo: "exito", registro });
      setVersion((valor) => valor + 1);
      return true;
    } catch (error) {
      const fallo = ErrorApi.desde(error);
      setLectura({
        tipo: "error",
        titulo: TITULOS_ERROR[fallo.codigo] ?? "No se pudo registrar",
        mensaje: fallo.errorDe("sede") ?? fallo.errorDe("dni") ?? mensajeParaMostrar(fallo),
      });
      return false;
    } finally {
      setEnviando(false);
    }
  }

  function leerPase(texto: string) {
    if (texto) void registrar(() => asistenciasServicio.registrar(texto, sedeConsulta));
  }

  function leerDelLector(evento: FormEvent) {
    evento.preventDefault();
    const texto = qr.trim();
    setQr("");
    leerPase(texto);
  }

  async function registrarManual(evento: FormEvent) {
    evento.preventDefault();
    const valor = dni.trim();
    if (!/^\d{8}$/.test(valor)) {
      setLectura({ tipo: "error", titulo: "DNI incompleto", mensaje: "El DNI tiene 8 dígitos." });
      return;
    }
    if (await registrar(() => asistenciasServicio.registrarPorDni(valor, sedeConsulta))) setDni("");
  }

  function verHistorial(dniSocio: string) {
    setHistorial({ ...FILTROS_HISTORIAL_VACIOS, rango: { rango: "30_dias", desde: "", hasta: "" }, busqueda: dniSocio });
    setPestana("historial");
  }

  const nombreSede = general
    ? (sedes.find((sede) => sede.identificador === sedeEscaner)?.nombre ?? "")
    : (sedePropia?.nombre ?? "");

  return (
    <section className={estilos.pagina}>
      <header className={`${estilos.cabecera} anim-entrar-arriba`}>
        <div className={estilos.encabezado}>
          <h1 className={estilos.titulo}>
            <IconoTendenciaSube tamano={30} />
            Asistencias
          </h1>
          <p className={estilos.subtitulo}>
            Escanea el código QR del socio para registrar su ingreso o salida al gimnasio.
          </p>
        </div>
        {pestana === "escanear" && general && (
          <label className={estilos.selectorSede}>
            <span className="solo-lectores">Sede del escáner</span>
            <select
              value={sedeEscaner}
              onChange={(evento) => {
                setSedeEscaner(evento.target.value);
                guardar(CLAVE_SEDE, evento.target.value);
                setLectura(null);
                enfocarLector();
              }}
            >
              {sedes.length === 0 && <option value="">Sin sedes activas</option>}
              {sedes.map((sede) => (
                <option key={sede.identificador} value={sede.identificador}>
                  {sede.nombre}
                </option>
              ))}
            </select>
          </label>
        )}
        {pestana === "historial" && (
          <SelectorRango
            opciones={RANGOS_HISTORIAL}
            valor={historial.rango}
            onCambiar={(rango) => setHistorial((actual) => ({ ...actual, rango }))}
          />
        )}
      </header>

      <nav className={`${estilos.pestanas} anim-entrar-arriba`} role="tablist" aria-label="Asistencias">
        {(
          [
            ["escanear", "Escanear QR", IconoEscanear],
            ["historial", "Historial", IconoReloj],
          ] as const
        ).map(([valor, texto, Icono]) => (
          <button
            key={valor}
            type="button"
            role="tab"
            aria-selected={pestana === valor}
            className={`${estilos.pestana} ${pestana === valor ? estilos.pestanaActiva : ""}`}
            onClick={() => setPestana(valor)}
          >
            <Icono tamano={20} />
            {texto}
          </button>
        ))}
      </nav>

      {pestana === "historial" ? (
        <PanelHistorial
          key={historial.busqueda}
          filtros={historial}
          sedes={general ? sedes : null}
          onCambiar={setHistorial}
        />
      ) : (
        <>
          <div className={estilos.columnas}>
            <form className={estilos.escaner} onSubmit={leerDelLector}>
              <div className={estilos.cabeceraEscaner}>
                <h2 className={estilos.tituloEscaner}>
                  <span className={estilos.iconoTitulo}>
                    <IconoEscanear tamano={28} />
                  </span>
                  Escanear QR del socio
                </h2>
                <p className={estilos.ayuda}>
                  {enviando
                    ? "Registrando…"
                    : modo === "camara"
                      ? "Coloca el código QR del socio frente a la cámara"
                      : "Acerca el código QR del socio al lector"}
                  {nombreSede && !enviando ? ` · ${nombreSede}` : ""}
                </p>
              </div>

              {modo === "camara" ? (
                <EscanerCamara
                  leyendo={!enviando}
                  onLeer={leerPase}
                  acciones={
                    <button type="button" className={estilos.accion} onClick={() => cambiarModo("lector")}>
                      <IconoQr tamano={16} />
                      Usar lector QR
                    </button>
                  }
                />
              ) : (
                <div className={estilos.lectorUsb}>
                  <button
                    type="button"
                    className={`${estilos.zonaLector} ${lectorActivo ? "" : estilos.zonaInactiva}`}
                    aria-label={lectorActivo ? "Lector QR activo" : "Activar el lector QR"}
                    onClick={() => campoLector.current?.focus()}
                  >
                    <span className={`${estilos.marcoLector} ${enviando ? estilos.marcoLeyendo : ""}`} aria-hidden="true">
                      <span className={estilos.qrGuia}>
                        <IconoQr tamano={44} />
                      </span>
                      <span className={estilos.lineaLector} />
                    </span>
                  </button>
                  <div className={estilos.acciones}>
                    <button type="button" className={estilos.accion} onClick={() => cambiarModo("camara")}>
                      <IconoEscanear tamano={16} />
                      Usar cámara
                    </button>
                  </div>
                </div>
              )}

              {/* El lector QR USB escribe aquí (oculto) y termina con Enter; funciona en los dos modos */}
              <input
                ref={campoLector}
                className={estilos.entradaOculta}
                value={qr}
                onChange={(evento) => setQr(evento.target.value)}
                onBlur={(evento) => {
                  // Si el clic no fue en otro control, el lector recupera el foco
                  if (!evento.relatedTarget) enfocarLector();
                }}
                aria-label="Código del pase (lector QR)"
                autoComplete="off"
                spellCheck={false}
                maxLength={200}
                readOnly={enviando}
              />
            </form>

            <div className={estilos.lateral}>
              <form className={estilos.tarjeta} onSubmit={(evento) => void registrarManual(evento)}>
                <h2 className={estilos.tituloTarjeta}>
                  <IconoTeclado tamano={24} />
                  Ingreso manual
                </h2>
                <p className={estilos.ayuda}>Ingresa el DNI del socio para registrar su ingreso o salida.</p>
                <div className={estilos.manual}>
                  <label className={estilos.campoDni}>
                    <span className="solo-lectores">DNI del socio</span>
                    <input
                      value={dni}
                      onChange={(evento) => setDni(evento.target.value.replace(/\D/g, "").slice(0, 8))}
                      placeholder="Ej. 45678912"
                      inputMode="numeric"
                      autoComplete="off"
                    />
                  </label>
                  <button type="submit" className={estilos.registrar} disabled={enviando || !dni}>
                    <IconoFlechaDerecha tamano={18} />
                    Registrar
                  </button>
                </div>
              </form>

              <ResultadoLectura lectura={lectura} onVerHistorial={verHistorial} />
            </div>
          </div>

          <section className={estilos.tarjeta}>
            <div className={estilos.cabeceraLista}>
              <h2 className={estilos.tituloTarjeta}>
                <IconoReloj tamano={22} />
                Últimas asistencias
              </h2>
              <label className={estilos.selectorPequeno}>
                <span className="solo-lectores">Periodo</span>
                <select value={rangoUltimas} onChange={(evento) => setRangoUltimas(evento.target.value as ClaveRango)}>
                  {RANGOS_ULTIMAS.map((opcion) => (
                    <option key={opcion.valor} value={opcion.valor}>
                      {opcion.texto}
                    </option>
                  ))}
                </select>
              </label>
            </div>
            <TablaMovimientos
              filas={ultimas?.resultados ?? []}
              vacio={rangoUltimas === "hoy" ? "Aún no hay ingresos hoy." : "No hubo ingresos en este periodo."}
            />
            {ultimas && ultimas.total > FILAS_ULTIMAS && (
              <button
                type="button"
                className={estilos.verTodo}
                onClick={() => {
                  setHistorial({
                    ...FILTROS_HISTORIAL_VACIOS,
                    rango: { rango: rangoUltimas, desde: "", hasta: "" },
                    sede: sedeConsulta,
                  });
                  setPestana("historial");
                }}
              >
                Ver los {ultimas.total} registros en el historial →
              </button>
            )}
          </section>
        </>
      )}
    </section>
  );
}

/**
 * True mientras el campo oculto del lector USB tiene el foco (el lector puede escribir en él). Sin texto en pantalla: si
 * lo pierde, el recuadro se apaga y un clic en la zona lo vuelve a activar.
 */
function useLectorActivo(campo: RefObject<HTMLInputElement | null>, modo: string): boolean {
  const [activo, setActivo] = useState(false); // el foco llega después (efecto de la página) y lo avisa el evento
  useEffect(() => {
    const elemento = campo.current;
    if (!elemento) return;
    const actualizar = () => setActivo(document.activeElement === elemento);
    elemento.addEventListener("focus", actualizar);
    elemento.addEventListener("blur", actualizar);
    return () => {
      elemento.removeEventListener("focus", actualizar);
      elemento.removeEventListener("blur", actualizar);
    };
  }, [campo, modo]);
  return activo;
}
