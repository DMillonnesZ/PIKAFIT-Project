import { useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { Bloque, EnlaceBloque } from "@/componentes/inicio/Bloque";
import { GraficaBarras } from "@/componentes/inicio/GraficaBarras";
import { GraficaDona } from "@/componentes/inicio/GraficaDona";
import { GraficaLineas } from "@/componentes/inicio/GraficaLineas";
import { SelectorPeriodo, type OpcionPeriodo } from "@/componentes/inicio/SelectorPeriodo";
import { TarjetaIndicador } from "@/componentes/inicio/TarjetaIndicador";
import { TablaAtenciones } from "@/componentes/recepcion/TablaAtenciones";
import { GrupoAvatares } from "@/componentes/ui/GrupoAvatares";
import { IconoCalendarioCheck, IconoCheck, IconoPase, IconoUsuarios } from "@/componentes/ui/Iconos";
import { PantallaCarga } from "@/componentes/ui/PantallaCarga";
import { TEXTO_ESTADO } from "@/constantes/personal";
import { ErrorDeCarga } from "@/paginas/errores/ErrorPantallaCompleta";
import { RUTAS } from "@/rutas/rutas";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { recepcionServicio } from "@/servicios/recepcionServicio";
import { recepcionistasServicio } from "@/servicios/recepcionistasServicio";
import type { DiasPanel, PanelClinica } from "@/tipos/panelClinica";
import type { MiembroPersonal } from "@/tipos/personal";
import estilos from "./Inicio.module.css";

const PERIODOS: readonly OpcionPeriodo<DiasPanel>[] = [
  { valor: 7, texto: "Últimos 7 días" },
  { valor: 30, texto: "Últimos 30 días" },
  { valor: 90, texto: "Últimos 90 días" },
];

// Una por porción de la dona (el back manda como máximo 5)
const COLORES = [
  "var(--color-primario)",
  "var(--color-exito)",
  "var(--color-grafica-azul)",
  "var(--color-grafica-morado)",
  "var(--color-texto-secundario)",
];

/**
 * Inicio del jefe de la clínica: su equipo de recepcionistas, pendientes y atendidas de hoy, y del periodo elegido
 * las atenciones, los socios distintos, las atenciones por día, por hora y por recepcionista, y los últimos atendidos.
 */
export function InicioClinica() {
  const [dias, setDias] = useState<DiasPanel>(7);
  // Hasta que el jefe elija un periodo, si los últimos 7 días salen vacíos se abre el que llega a la última atención
  const periodoElegido = useRef(false);
  const [panel, setPanel] = useState<PanelClinica | null>(null);
  const [errorCarga, setErrorCarga] = useState<ErrorApi | null>(null);
  const [intentoCarga, setIntentoCarga] = useState(0);
  // Su equipo: si no carga, el Inicio sigue sin esa parte
  const [equipo, setEquipo] = useState<MiembroPersonal[] | null>(null);

  useEffect(() => {
    const control = new AbortController();
    recepcionistasServicio
      .listar({ signal: control.signal })
      .then(setEquipo)
      .catch(() => undefined);
    return () => control.abort();
  }, []);

  useEffect(() => {
    const control = new AbortController();
    recepcionServicio
      .panel(dias, { signal: control.signal })
      .then((respuesta) => {
        setPanel(respuesta);
        setErrorCarga(null);
        const sugerido = respuesta.periodo_con_atenciones;
        if (!periodoElegido.current && respuesta.atenciones.total === 0 && sugerido && sugerido > respuesta.dias) {
          periodoElegido.current = true;
          setDias(sugerido);
        }
      })
      .catch((fallo: unknown) => {
        if (!esCancelacion(fallo)) setErrorCarga(ErrorApi.desde(fallo));
      });
    return () => control.abort();
  }, [dias, intentoCarga]);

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
  if (!panel) return <PantallaCarga mensaje="Cargando el resumen de tu clínica…" />;

  const cargando = panel.dias !== dias;
  const periodo = `en ${panel.dias} días`;
  const serieDias = panel.por_dia.map((punto) => punto.total);
  const principal = panel.por_recepcionista[0];

  return (
    <div className={`${estilos.cuadricula} ${cargando ? estilos.actualizando : ""}`}>
      <div className={`${estilos.barraPeriodo} ${equipo ? estilos.conEquipo : ""}`}>
        {equipo && <Equipo equipo={equipo} />}
        <SelectorPeriodo
          opciones={PERIODOS}
          valor={dias}
          deshabilitado={cargando}
          onCambiar={(elegido) => {
            periodoElegido.current = true;
            setDias(elegido);
          }}
        />
      </div>

      <div className={estilos.indicador}>
        <TarjetaIndicador
          titulo="Solicitudes pendientes"
          Icono={IconoPase}
          valor={panel.pendientes}
          detalle="Socios esperando su QR"
          personas={{ ...panel.personas.pendientes, etiqueta: "Esperando su QR" }}
          vacio=""
          retraso={60}
        />
      </div>
      <div className={estilos.indicador}>
        <TarjetaIndicador
          titulo="Atendidas hoy"
          Icono={IconoCheck}
          valor={panel.atendidas_hoy}
          personas={{ ...panel.personas.atendidas_hoy, etiqueta: "Atendidos hoy" }}
          vacio=""
          retraso={120}
        />
      </div>
      <div className={estilos.indicador}>
        <TarjetaIndicador
          titulo={`Atenciones ${periodo}`}
          Icono={IconoCalendarioCheck}
          valor={panel.atenciones.total}
          variacion={panel.atenciones.variacion}
          serie={serieDias}
          comparacion="vs. periodo anterior"
          vacio=""
          retraso={180}
        />
      </div>
      <div className={estilos.indicador}>
        <TarjetaIndicador
          titulo={`Socios atendidos ${periodo}`}
          Icono={IconoUsuarios}
          valor={panel.socios.total}
          variacion={panel.socios.variacion}
          personas={{ ...panel.personas.periodo, etiqueta: `Atendidos ${periodo}` }}
          comparacion="vs. periodo anterior"
          vacio=""
          retraso={240}
        />
      </div>

      <Bloque className={estilos.grafica} titulo="Atenciones por día" retraso={300}>
        <GraficaLineas
          etiquetas={panel.por_dia.map((punto) => punto.etiqueta)}
          series={[{ nombre: "Atenciones", tono: "primario", valores: serieDias }]}
          vacio={`Sin atenciones en los últimos ${panel.dias} días.`}
        />
      </Bloque>

      <Bloque className={estilos.accesos} titulo="Atenciones por recepcionista" retraso={360}>
        <GraficaDona
          etiquetaCentro={principal ? principal.nombre.split(" ")[0] : "Atenciones"}
          vacio={principal ? undefined : `Sin atenciones en los últimos ${panel.dias} días.`}
          segmentos={panel.por_recepcionista.map((fila, i) => ({
            etiqueta: fila.nombre,
            valor: fila.total,
            color: COLORES[i % COLORES.length],
          }))}
        />
      </Bloque>

      <Bloque className={estilos.estadisticas} titulo="Horas con más atenciones" retraso={420}>
        <GraficaBarras
          etiquetas={panel.por_hora.map((punto) => punto.etiqueta)}
          series={[{ nombre: "Atenciones", color: "var(--color-primario)", valores: panel.por_hora.map((punto) => punto.total) }]}
          vacio={`Sin atenciones en los últimos ${panel.dias} días.`}
        />
      </Bloque>

      <Bloque
        className={estilos.actividad}
        titulo="Últimos socios atendidos"
        retraso={480}
        accion={<EnlaceBloque texto="Ver todos" ruta={RUTAS.sociosAtendidos} />}
      >
        <TablaAtenciones filas={panel.ultimas} vacio="Aún no hay atenciones registradas en tu clínica." />
      </Bloque>
    </div>
  );
}

/** Sus recepcionistas en avatares, con un acceso a gestionarlos. */
function Equipo({ equipo }: { equipo: MiembroPersonal[] }) {
  const activos = equipo.filter((miembro) => miembro.estado === "activo").length;
  return (
    <div className={estilos.equipo}>
      <span className={estilos.equipoTitulo}>Tu equipo</span>
      <GrupoAvatares
        personas={equipo.map((miembro) => ({
          clave: miembro.identificador,
          nombre: `${miembro.nombres} ${miembro.apellidos}`,
          detalle: TEXTO_ESTADO[miembro.estado],
          activa: miembro.estado === "activo",
        }))}
        etiqueta="Recepcionistas de tu clínica"
        vacio=""
      />
      <span className={estilos.equipoTexto}>
        {equipo.length === 0
          ? "Aún no registras recepcionistas."
          : `${equipo.length} ${equipo.length === 1 ? "recepcionista" : "recepcionistas"} · ${activos} ${activos === 1 ? "activo" : "activos"}`}
      </span>
      <Link className={estilos.equipoEnlace} to={RUTAS.recepcionistas}>
        {equipo.length === 0 ? "Agregar" : "Gestionar"}
      </Link>
    </div>
  );
}
