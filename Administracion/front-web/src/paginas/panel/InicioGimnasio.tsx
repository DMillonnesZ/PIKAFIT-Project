import { useEffect, useState } from "react";
import { AccesosRapidos, type Acceso } from "@/componentes/inicio/AccesosRapidos";
import { Bloque, EnlaceBloque } from "@/componentes/inicio/Bloque";
import { EstadisticasClave } from "@/componentes/inicio/EstadisticasClave";
import { GraficaDona } from "@/componentes/inicio/GraficaDona";
import { GraficaLineas, LeyendaSeries, type Serie } from "@/componentes/inicio/GraficaLineas";
import { ListaComunicados } from "@/componentes/inicio/ListaComunicados";
import { ListaVencimientos } from "@/componentes/inicio/ListaVencimientos";
import { SelectorPeriodo, type OpcionPeriodo } from "@/componentes/inicio/SelectorPeriodo";
import { TablaActividad } from "@/componentes/inicio/TablaActividad";
import { TarjetaAccionRapida } from "@/componentes/inicio/TarjetaAccionRapida";
import { TarjetaIndicador } from "@/componentes/inicio/TarjetaIndicador";
import {
  IconoCalendarioCheck,
  IconoClinicas,
  IconoConfiguracion,
  IconoHerramienta,
  IconoPesa,
  IconoPlanes,
  IconoSedes,
  IconoUsuarios,
} from "@/componentes/ui/Iconos";
import { PantallaCarga } from "@/componentes/ui/PantallaCarga";
import { useSesion } from "@/hooks/useSesion";
import { ErrorDeCarga } from "@/paginas/errores/ErrorPantallaCompleta";
import { RUTAS } from "@/rutas/rutas";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { panelServicio } from "@/servicios/panelServicio";
import type { Periodo, ResumenGimnasio } from "@/tipos/panel";
import { esGeneral } from "@/utils/alcance";
import estilos from "./Inicio.module.css";

// Al terminar cada módulo se le agrega su ruta y deja de verse como "Próximamente"
const ACCESOS: readonly Acceso[] = [
  { etiqueta: "Gestionar socios", Icono: IconoUsuarios, ruta: RUTAS.socios },
  { etiqueta: "Crear plan", Icono: IconoPlanes, ruta: `${RUTAS.planes}?nuevo` },
  { etiqueta: "Registrar máquina", Icono: IconoPesa, ruta: `${RUTAS.maquinas}?nuevo` },
  { etiqueta: "Configuración", Icono: IconoConfiguracion, ruta: RUTAS.configuracion },
];
// El administrador de sede no crea planes ni entra a Configuración: ve el catálogo y su sede
const ACCESOS_SEDE: readonly Acceso[] = [
  ACCESOS[0],
  { etiqueta: "Ver planes", Icono: IconoPlanes, ruta: RUTAS.planes },
  ACCESOS[2],
  { etiqueta: "Mi sede", Icono: IconoSedes, ruta: RUTAS.sedes },
];

const PERIODOS: readonly OpcionPeriodo<Periodo>[] = [
  { valor: "30_dias", texto: "Últimos 30 días" },
  { valor: "3_meses", texto: "Últimos 3 meses" },
  { valor: "1_anio", texto: "Último año" },
];

const SERIES: readonly Pick<Serie, "nombre" | "tono">[] = [
  { nombre: "Nuevas membresías", tono: "primario" },
  { nombre: "Membresías vencidas", tono: "gris" },
];

/** Inicio del administrador del gimnasio (mismo orden que el diseño): carga el resumen y lo muestra. */
export function InicioGimnasio() {
  const { administrador } = useSesion();
  const general = esGeneral(administrador);
  const [resumen, setResumen] = useState<ResumenGimnasio | null>(null);
  const [errorCarga, setErrorCarga] = useState<ErrorApi | null>(null);
  const [intentoCarga, setIntentoCarga] = useState(0);

  useEffect(() => {
    const control = new AbortController();
    async function cargar() {
      try {
        setResumen(await panelServicio.resumen({ signal: control.signal }));
        setErrorCarga(null);
      } catch (error) {
        if (esCancelacion(error)) return;
        setErrorCarga(ErrorApi.desde(error));
      }
    }
    void cargar();
    return () => control.abort();
  }, [intentoCarga]);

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

  if (!resumen) return <PantallaCarga mensaje="Cargando el resumen…" />;
  return <Resumen resumen={resumen} general={general} />;
}

/** Los bloques del resumen ya cargado. */
function Resumen({ resumen, general }: { resumen: ResumenGimnasio; general: boolean }) {
  const [periodo, setPeriodo] = useState<Periodo>("30_dias");
  const evolucion = resumen.evolucion_membresias?.[periodo] ?? null;
  const { estadisticas, estado_membresias: estado } = resumen;

  return (
    <div className={estilos.cuadricula}>
      <div className={estilos.indicador}>
        <TarjetaIndicador
          titulo="Socios"
          Icono={IconoUsuarios}
          valor={resumen.socios?.total ?? null}
          variacion={resumen.socios?.variacion}
          serie={resumen.socios?.serie}
          vacio="Disponible cuando se active Socios."
          retraso={60}
        />
      </div>
      <div className={estilos.indicador}>
        <TarjetaIndicador
          titulo="Membresías activas"
          Icono={IconoCalendarioCheck}
          valor={resumen.membresias_activas?.total ?? null}
          variacion={resumen.membresias_activas?.variacion}
          serie={resumen.membresias_activas?.serie}
          vacio="Disponible cuando se active Planes."
          retraso={120}
        />
      </div>
      <div className={estilos.indicador}>
        <TarjetaIndicador
          titulo="Máquinas"
          Icono={IconoPesa}
          valor={resumen.maquinas?.total ?? null}
          variacion={resumen.maquinas?.variacion}
          serie={resumen.maquinas?.serie}
          vacio="Disponible cuando se active Máquinas."
          retraso={180}
        />
      </div>
      <div className={estilos.indicador}>
        <TarjetaAccionRapida
          titulo="Acción rápida"
          texto="Registra un nuevo socio y asígnale su plan."
          ruta={`${RUTAS.socios}?nuevo`}
          retraso={240}
        />
      </div>

      <Bloque
        className={estilos.grafica}
        titulo="Resumen de membresías"
        retraso={300}
        accion={<SelectorPeriodo opciones={PERIODOS} valor={periodo} deshabilitado={!resumen.evolucion_membresias} onCambiar={setPeriodo} />}
      >
        <LeyendaSeries series={SERIES} />
        <GraficaLineas
          etiquetas={evolucion?.etiquetas ?? []}
          series={[
            { ...SERIES[0], valores: evolucion?.nuevas ?? [] },
            { ...SERIES[1], valores: evolucion?.vencidas ?? [] },
          ]}
          vacio="Aquí verás las membresías nuevas y vencidas cuando se active Planes."
        />
      </Bloque>

      <Bloque className={estilos.accesos} titulo="Accesos rápidos" retraso={360}>
        <AccesosRapidos accesos={general ? ACCESOS : ACCESOS_SEDE} />
      </Bloque>

      <Bloque
        className={estilos.actividad}
        titulo="Actividad reciente"
        retraso={420}
        accion={<EnlaceBloque texto="Ver todo" ruta={`${RUTAS.reportes}?pestana=actividad`} />}
      >
        <TablaActividad
          eventos={resumen.actividad_reciente}
          vacio={
            general
              ? "Aún no hay actividad. Aquí verás los cambios que se hagan en el panel."
              : "La actividad del panel la revisa la administración general."
          }
        />
      </Bloque>

      <Bloque className={estilos.estadisticas} titulo="Estadísticas clave" retraso={480}>
        <EstadisticasClave
          estadisticas={[
            { etiqueta: "Sedes activas", Icono: IconoSedes, valor: estadisticas?.sedes_activas ?? null },
            { etiqueta: "Clínicas afiliadas", Icono: IconoClinicas, valor: estadisticas?.clinicas_afiliadas ?? null },
            {
              etiqueta: "Máquinas en mantenimiento",
              Icono: IconoHerramienta,
              valor: estadisticas?.maquinas_mantenimiento ?? null,
            },
            { etiqueta: "Planes activos", Icono: IconoPlanes, valor: estadisticas?.planes_activos ?? null },
          ]}
          vacio={estadisticas ? undefined : "No se pudieron cargar las estadísticas."}
        />
      </Bloque>

      <Bloque className={estilos.tercio} titulo="Estado de membresías" retraso={540}>
        <GraficaDona
          etiquetaCentro="Activas"
          vacio={estado ? undefined : "Disponible cuando se active Planes."}
          segmentos={[
            { etiqueta: "Activas", valor: estado?.activas ?? 0, color: "var(--color-exito)" },
            { etiqueta: "Por vencer", valor: estado?.por_vencer ?? 0, color: "var(--color-primario)" },
            { etiqueta: "Vencidas", valor: estado?.vencidas ?? 0, color: "var(--color-texto-secundario)" },
          ]}
        />
      </Bloque>

      <Bloque
        className={estilos.tercio}
        titulo="Próximos vencimientos"
        retraso={600}
        accion={<EnlaceBloque texto="Ver todos" ruta={`${RUTAS.socios}?estado=por_vencer`} />}
      >
        <ListaVencimientos
          vencimientos={resumen.proximos_vencimientos}
          vacio="Aquí verás los socios cuyo plan vence pronto."
        />
      </Bloque>

      <Bloque
        className={estilos.tercio}
        titulo="Comunicados recientes"
        retraso={660}
        accion={<EnlaceBloque texto="Ver todos" ruta={RUTAS.comunicados} />}
      >
        <ListaComunicados
          comunicados={resumen.comunicados}
          vacio="Aquí verás los últimos comunicados enviados a los socios."
        />
      </Bloque>
    </div>
  );
}
