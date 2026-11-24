import { useEffect, useState } from "react";
import { Bloque, EnlaceBloque } from "@/componentes/inicio/Bloque";
import { GraficaBarras } from "@/componentes/inicio/GraficaBarras";
import { GraficaDona } from "@/componentes/inicio/GraficaDona";
import { GraficaLineas } from "@/componentes/inicio/GraficaLineas";
import { SelectorPeriodo, type OpcionPeriodo } from "@/componentes/inicio/SelectorPeriodo";
import { TarjetaIndicador } from "@/componentes/inicio/TarjetaIndicador";
import { TablaAtenciones } from "@/componentes/recepcion/TablaAtenciones";
import { IconoCalendarioCheck, IconoCheck, IconoPase, IconoUsuarios } from "@/componentes/ui/Iconos";
import { PantallaCarga } from "@/componentes/ui/PantallaCarga";
import { ErrorDeCarga } from "@/paginas/errores/ErrorPantallaCompleta";
import { RUTAS } from "@/rutas/rutas";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { recepcionServicio } from "@/servicios/recepcionServicio";
import type { DiasPanel, PanelClinica } from "@/tipos/panelClinica";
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
 * Inicio del administrador de la clínica: pendientes y atendidas de hoy, y del periodo elegido las atenciones, los
 * socios distintos, las atenciones por día, por hora y por recepcionista, y los últimos socios atendidos.
 */
export function InicioClinica() {
  const [dias, setDias] = useState<DiasPanel>(7);
  const [panel, setPanel] = useState<PanelClinica | null>(null);
  const [errorCarga, setErrorCarga] = useState<ErrorApi | null>(null);
  const [intentoCarga, setIntentoCarga] = useState(0);

  useEffect(() => {
    const control = new AbortController();
    recepcionServicio
      .panel(dias, { signal: control.signal })
      .then((respuesta) => {
        setPanel(respuesta);
        setErrorCarga(null);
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
      <div className={estilos.barraPeriodo}>
        <SelectorPeriodo opciones={PERIODOS} valor={dias} deshabilitado={cargando} onCambiar={setDias} />
      </div>

      <div className={estilos.indicador}>
        <TarjetaIndicador
          titulo="Solicitudes pendientes"
          Icono={IconoPase}
          valor={panel.pendientes}
          detalle="Socios esperando su QR"
          vacio=""
          retraso={60}
        />
      </div>
      <div className={estilos.indicador}>
        <TarjetaIndicador titulo="Atendidas hoy" Icono={IconoCheck} valor={panel.atendidas_hoy} vacio="" retraso={120} />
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
          comparacion="vs. periodo anterior"
          vacio=""
          retraso={240}
        />
      </div>

      <Bloque className={estilos.grafica} titulo="Atenciones por día" retraso={300}>
        <GraficaLineas
          etiquetas={panel.por_dia.map((punto) => punto.etiqueta)}
          series={[{ nombre: "Atenciones", tono: "primario", valores: serieDias }]}
          vacio="Aquí verás las atenciones de cada día."
        />
      </Bloque>

      <Bloque className={estilos.accesos} titulo="Atenciones por recepcionista" retraso={360}>
        <GraficaDona
          etiquetaCentro={principal ? principal.nombre.split(" ")[0] : "Atenciones"}
          vacio={principal ? undefined : "Aún no hay atenciones en este periodo."}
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
          vacio="Aquí verás a qué horas llegan más socios."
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
