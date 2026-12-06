import { useCallback, useEffect, useState, type FormEvent } from "react";
import { DatosClinica } from "@/componentes/recepcion/DatosClinica";
import { ListaPendientes } from "@/componentes/recepcion/ListaPendientes";
import { PanelHistorialRecepcion } from "@/componentes/recepcion/PanelHistorialRecepcion";
import { TablaAtenciones } from "@/componentes/recepcion/TablaAtenciones";
import { TarjetaAtencion } from "@/componentes/recepcion/TarjetaAtencion";
import { IconoBuscar, IconoClinicas, IconoEscanear, IconoReloj, IconoTendenciaSube } from "@/componentes/ui/Iconos";
import { useSesion } from "@/hooks/useSesion";
import { recepcionServicio } from "@/servicios/recepcionServicio";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import type { Clinica } from "@/tipos/clinicas";
import type { Atencion, PaginaAtenciones } from "@/tipos/recepcion";
import { hoyEnLima } from "@/utils/tiempo";
import estilos from "./Recepcion.module.css";

type Pestana = "qr" | "historial";

const SIN_PENDIENTES: PaginaAtenciones = {
  resultados: [],
  total: 0,
  pagina: 1,
  paginas: 1,
  por_pagina: 3,
  desde: 0,
  hasta: 0,
};

const ACTUALIZAR_MS = 8000; // las solicitudes nuevas aparecen solas
const HORARIO_MS = 60_000; // si la clínica abre o cierra, la recepción cambia sola
const FILAS_ULTIMAS = 5;
const PEDIR_ULTIMAS = 10; // el back pagina de 10, 20 o 50: se muestran las 5 primeras
// Solicitudes: 3 por página con los números de página debajo (el back acepta 3 u 8 por página)
const PENDIENTES_POR_PAGINA = 3;

/**
 * Recepción de la clínica. El socio pide su atención en PikaFit (web o app) y aparece en "Solicitudes pendientes"; al elegirlo se
 * genera su QR en la tarjeta del socio, el socio lo escanea con la app y queda atendido. El back valida todo.
 */
export function Recepcion() {
  const { administrador } = useSesion();
  const esAdministrador = administrador?.rol === "administrador_clinica";
  const [pestana, setPestana] = useState<Pestana>("qr");
  const [clinica, setClinica] = useState<Clinica | null>(null);
  const [pendientes, setPendientes] = useState<PaginaAtenciones | null>(null);
  const [paginaPendientes, setPaginaPendientes] = useState(1);
  const [dni, setDni] = useState("");
  const [filtroDni, setFiltroDni] = useState("");
  const [elegida, setElegida] = useState<Atencion | null>(null);
  const [ultimas, setUltimas] = useState<PaginaAtenciones | null>(null);
  const [version, setVersion] = useState(0);
  // Sube cuando se genera un QR: la lista se actualiza al instante ("En atención" / "Generar nuevo QR")
  const [qrGenerados, setQrGenerados] = useState(0);

  useEffect(() => {
    let control = new AbortController();
    const pedir = () => {
      control.abort();
      control = new AbortController();
      recepcionServicio
        .miClinica({ signal: control.signal })
        .then(setClinica)
        .catch((error: unknown) => {
          if (!esCancelacion(error)) setClinica((actual) => actual);
        });
    };
    pedir();
    const reloj = window.setInterval(() => {
      if (document.visibilityState === "visible") pedir();
    }, HORARIO_MS);
    return () => {
      control.abort();
      window.clearInterval(reloj);
    };
  }, []);

  // Fuera de horario no se generan QR: la tarjeta muestra cuándo abre y la lista no deja elegir
  const cerrada =
    clinica && !clinica.abierta_ahora
      ? { proximaApertura: clinica.proxima_apertura, horario: clinica.horario_resumen }
      : null;
  const enAtencion = cerrada && elegida?.estado !== "atendida" ? null : elegida;

  // Solicitudes pendientes: se piden al entrar, al buscar y cada pocos segundos (si la pestaña está a la vista)
  useEffect(() => {
    if (pestana !== "qr") return;
    let control = new AbortController();
    const pedir = () => {
      control.abort();
      control = new AbortController();
      recepcionServicio
        .pendientes(
          filtroDni,
          paginaPendientes,
          PENDIENTES_POR_PAGINA,
          { signal: control.signal },
        )
        .then((pagina) => {
          setPendientes(pagina);
          // Si se atendieron las de la última página, el back manda la anterior
          setPaginaPendientes(pagina.pagina);
        })
        .catch((error: unknown) => {
          if (!esCancelacion(error)) setPendientes((actual) => actual ?? SIN_PENDIENTES);
        });
    };
    pedir();
    const reloj = window.setInterval(() => {
      if (document.visibilityState === "visible") pedir();
    }, ACTUALIZAR_MS);
    return () => {
      control.abort();
      window.clearInterval(reloj);
    };
  }, [pestana, filtroDni, version, qrGenerados, paginaPendientes]);

  // Últimos registros de hoy
  useEffect(() => {
    if (pestana !== "qr") return;
    const control = new AbortController();
    const hoy = hoyEnLima();
    recepcionServicio
      .historial({ dni: "", desde: hoy, hasta: hoy }, 1, PEDIR_ULTIMAS, { signal: control.signal })
      .then(setUltimas)
      .catch((error: unknown) => {
        if (!esCancelacion(error)) setUltimas(null);
      });
    return () => control.abort();
  }, [pestana, version]);

  const alGenerarQr = useCallback(() => setQrGenerados((valor) => valor + 1), []);

  const alAtender = useCallback((atendida: Atencion) => {
    setElegida(atendida);
    setVersion((valor) => valor + 1);
  }, []);

  function buscar(evento: FormEvent) {
    evento.preventDefault();
    setFiltroDni(dni);
    setPaginaPendientes(1);
  }

  return (
    <section className={estilos.pagina}>
      <header className={`${estilos.cabecera} anim-entrar-arriba`}>
        <div className={estilos.encabezado}>
          <h1 className={estilos.titulo}>
            <IconoTendenciaSube tamano={30} />
            Recepción
          </h1>
          <p className={estilos.subtitulo}>
            Genera el QR de atención de los socios que la pidieron en PikaFit y regístralos al escanearlo.
          </p>
        </div>
        {clinica && (
          <span className={estilos.clinica}>
            <IconoClinicas tamano={18} />
            {clinica.nombre}
          </span>
        )}
      </header>

      <nav className={`${estilos.pestanas} anim-entrar-arriba`} role="tablist" aria-label="Recepción">
        {(
          [
            ["qr", "Generar QR", IconoEscanear],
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
        <PanelHistorialRecepcion conFechas={esAdministrador} version={version} />
      ) : (
        <>
          <div className={estilos.columnas}>
            <TarjetaAtencion
              atencion={enAtencion}
              cerrada={cerrada}
              onQrGenerado={alGenerarQr}
              onAtendida={alAtender}
              onCerrar={() => setElegida(null)}
            />

            <div className={estilos.lateral}>
              <form className={estilos.tarjeta} onSubmit={buscar} role="search">
                <h2 className={estilos.tituloTarjeta}>
                  <IconoBuscar />
                  Buscar por DNI
                </h2>
                <p className={estilos.ayuda}>Pide su DNI al socio para encontrar su solicitud.</p>
                <div className={estilos.busqueda}>
                  <label className={estilos.campoDni}>
                    <span className="solo-lectores">DNI del socio</span>
                    <input
                      type="search"
                      value={dni}
                      onChange={(evento) => {
                        const valor = evento.target.value.replace(/\D/g, "").slice(0, 8);
                        setDni(valor);
                        if (!valor) {
                          setFiltroDni("");
                          setPaginaPendientes(1);
                        }
                      }}
                      placeholder="Ej. 45678912"
                      inputMode="numeric"
                      autoComplete="off"
                    />
                  </label>
                  <button type="submit" className={estilos.buscar} disabled={!dni && !filtroDni}>
                    <IconoBuscar />
                    Buscar
                  </button>
                </div>
              </form>

              <ListaPendientes
                pendientes={pendientes}
                onCambiarPagina={setPaginaPendientes}
                elegida={enAtencion?.codigo ?? null}
                filtrada={Boolean(filtroDni)}
                cerrada={cerrada !== null}
                onElegir={setElegida}
              />
            </div>
          </div>

          <div className={`${estilos.columnas} ${estilos.columnasIguales}`}>
            <section className={`${estilos.tarjeta} ${estilos.ultimos}`}>
              <div className={estilos.cabeceraLista}>
                <h2 className={estilos.tituloTarjeta}>
                  <IconoReloj tamano={22} />
                  Últimos registros
                </h2>
                <span className={estilos.chip}>Hoy · {ultimas?.total ?? 0}</span>
              </div>
              {ultimas?.total === 0 ? (
                <div className={estilos.sinRegistros}>
                  <span className={estilos.sinRegistrosIcono} aria-hidden="true">
                    <IconoEscanear tamano={28} />
                  </span>
                  <strong>Aún no hay atenciones hoy</strong>
                  <p>Cuando un socio escanee su QR aparecerá aquí.</p>
                </div>
              ) : (
                <TablaAtenciones
                  filas={(ultimas?.resultados ?? []).slice(0, FILAS_ULTIMAS)}
                  vacio="Aún no hay atenciones registradas hoy."
                  cargando={ultimas === null}
                />
              )}
              {ultimas && ultimas.total > FILAS_ULTIMAS && (
                <button type="button" className={estilos.verTodo} onClick={() => setPestana("historial")}>
                  Ver las {ultimas.total} atenciones de hoy en el historial →
                </button>
              )}
            </section>

            <DatosClinica clinica={clinica} editable={esAdministrador} />
          </div>
        </>
      )}
    </section>
  );
}
