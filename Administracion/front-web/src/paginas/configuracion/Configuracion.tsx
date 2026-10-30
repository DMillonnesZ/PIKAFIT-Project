import { useEffect, useMemo, useState } from "react";
import { useBlocker } from "react-router-dom";
import { BarraCambiosPendientes } from "@/componentes/configuracion/BarraCambiosPendientes";
import { BarraRpe } from "@/componentes/configuracion/BarraRpe";
import { SeccionParametros, type AvisoSeccion } from "@/componentes/configuracion/SeccionParametros";
import { TarjetaParametro } from "@/componentes/configuracion/TarjetaParametro";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { Notificacion } from "@/componentes/ui/Notificacion";
import { PantallaCarga } from "@/componentes/ui/PantallaCarga";
import { iconoDeParametro } from "@/constantes/iconosParametros";
import { RUTAS } from "@/rutas/rutas";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { parametrosServicio } from "@/servicios/parametrosServicio";
import type { Parametro } from "@/tipos/parametros";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import estilos from "./Configuracion.module.css";

interface Grupo {
  clave: string;
  nombre: string;
  parametros: Parametro[];
}

const CLAVE_RPE_SOBRECARGA = "rpe_sobrecarga";
const CLAVE_RPE_DESCARGA = "rpe_descarga";

/** Agrupa los parámetros en el orden en que llegan del back (el catálogo ya viene ordenado por grupo). */
function agrupar(parametros: Parametro[]): Grupo[] {
  const grupos = new Map<string, Grupo>();
  for (const parametro of parametros) {
    const grupo = grupos.get(parametro.grupo) ?? { clave: parametro.grupo, nombre: parametro.grupo_nombre, parametros: [] };
    grupo.parametros.push(parametro);
    grupos.set(parametro.grupo, grupo);
  }
  return [...grupos.values()];
}

/** Copia del objeto sin esa clave (para quitar un cambio, un error o un aviso ya resuelto). */
function sinClave<T>(objeto: Record<string, T>, clave: string): Record<string, T> {
  const copia = { ...objeto };
  delete copia[clave];
  return copia;
}

/**
 * Configuración del sistema (HU-060): los parámetros en tarjetas, agrupados por sección.
 * Cada valor se cambia con su barra deslizable. Mientras quede algo sin guardar aparece una barra abajo para
 * guardar todo o descartarlo, y se pregunta antes de salir.
 * El back vuelve a validar todo antes de guardar.
 */
export function Configuracion() {
  const [parametros, setParametros] = useState<Parametro[] | null>(null);
  const [errorCarga, setErrorCarga] = useState<ErrorApi | null>(null);
  const [intentoCarga, setIntentoCarga] = useState(0);
  /** Valores deslizados y aún no guardados, por clave. Si una clave no está, rige el valor vigente. */
  const [borradores, setBorradores] = useState<Record<string, number>>({});
  const [erroresCampo, setErroresCampo] = useState<Record<string, string>>({});
  const [guardando, setGuardando] = useState(false);
  /** Errores al guardar, por sección (el éxito se muestra con la notificación flotante). */
  const [avisos, setAvisos] = useState<Record<string, AvisoSeccion>>({});
  /** Cambia en cada guardado: así la notificación vuelve a entrar aunque ya estuviera visible. */
  const [notificacion, setNotificacion] = useState<number | null>(null);

  const hayCambios = Object.keys(borradores).length > 0;

  // Ir a otro apartado del menú con cambios sin guardar: se detiene y la barra pregunta qué hacer.
  // Cerrar sesión no se detiene (la sesión ya se cerró).
  const bloqueo = useBlocker(
    ({ currentLocation, nextLocation }) =>
      hayCambios &&
      currentLocation.pathname !== nextLocation.pathname &&
      !nextLocation.pathname.startsWith(RUTAS.acceso),
  );

  // Recargar o cerrar la pestaña con cambios sin guardar: el navegador muestra su propio aviso
  useEffect(() => {
    if (!hayCambios) return;
    const alSalir = (evento: BeforeUnloadEvent) => evento.preventDefault();
    window.addEventListener("beforeunload", alSalir);
    return () => window.removeEventListener("beforeunload", alSalir);
  }, [hayCambios]);

  useEffect(() => {
    const control = new AbortController();
    async function cargar() {
      try {
        setParametros(await parametrosServicio.listar({ signal: control.signal }));
        setErrorCarga(null);
      } catch (error) {
        if (esCancelacion(error)) return;
        setErrorCarga(ErrorApi.desde(error));
      }
    }
    void cargar();
    return () => control.abort();
  }, [intentoCarga]);

  const grupos = useMemo(() => (parametros ? agrupar(parametros) : []), [parametros]);

  function valorDe(parametro: Parametro): number {
    return borradores[parametro.clave] ?? parametro.valor;
  }

  function cambiar(parametro: Parametro, valor: number) {
    // Si vuelve al valor guardado deja de ser un cambio pendiente
    setBorradores((actuales) =>
      valor === parametro.valor ? sinClave(actuales, parametro.clave) : { ...actuales, [parametro.clave]: valor },
    );
    setErroresCampo((actuales) => sinClave(actuales, parametro.clave));
    setAvisos((actuales) => sinClave(actuales, parametro.grupo));
  }

  function descartar() {
    setBorradores({});
    setErroresCampo({});
    setAvisos({});
  }

  /**
   * Guarda todos los cambios en una sola petición, todo o nada.
   * Devuelve true si se guardó, para que "Guardar y salir" solo salga si todo salió bien.
   */
  async function guardar(): Promise<boolean> {
    const cambiados = (parametros ?? []).filter((parametro) => parametro.clave in borradores);
    const valores = Object.fromEntries(cambiados.map((parametro) => [parametro.clave, borradores[parametro.clave]]));

    setGuardando(true);
    try {
      setParametros(await parametrosServicio.guardar(valores));
      setBorradores((actuales) => cambiados.reduce((resto, parametro) => sinClave(resto, parametro.clave), actuales));
      setNotificacion((anterior) => (anterior ?? 0) + 1);
      return true;
    } catch (error) {
      const fallo = ErrorApi.desde(error);
      // Si el back rechazó algún valor (por ejemplo, los dos RPE cruzados), el mensaje va bajo esa tarjeta
      const delBack = Object.fromEntries(
        cambiados.flatMap((parametro) => {
          const mensaje = fallo.errorDe(parametro.clave);
          return mensaje ? [[parametro.clave, mensaje]] : [];
        }),
      );
      if (Object.keys(delBack).length > 0) {
        setErroresCampo((actuales) => ({ ...actuales, ...delBack }));
      } else {
        // Error general: se muestra en cada sección afectada
        const texto = mensajeParaMostrar(fallo);
        const afectadas = new Set(cambiados.map((parametro) => parametro.grupo));
        setAvisos((actuales) => ({
          ...actuales,
          ...Object.fromEntries([...afectadas].map((grupo) => [grupo, { tipo: "error", texto } as AvisoSeccion])),
        }));
      }
      return false;
    } finally {
      setGuardando(false);
    }
  }

  if (errorCarga) {
    return (
      <section className={estilos.pagina}>
        <h1 className={estilos.titulo}>Configuración</h1>
        <Alerta tipo="error">{mensajeParaMostrar(errorCarga)}</Alerta>
        <div>
          <Boton tamano="compacto" onClick={() => setIntentoCarga((intento) => intento + 1)}>
            Reintentar
          </Boton>
        </div>
      </section>
    );
  }

  if (!parametros) return <PantallaCarga mensaje="Cargando la configuración…" />;

  const valorPorClave = (clave: string) => {
    const parametro = parametros.find((p) => p.clave === clave);
    return parametro ? valorDe(parametro) : null;
  };
  const quiereSalir = bloqueo.state === "blocked";

  return (
    <section className={estilos.pagina}>
      <h1 className={estilos.titulo}>Configuración</h1>

      {notificacion !== null && (
        <Notificacion
          key={notificacion}
          titulo="¡Cambios guardados!"
          mensaje="Los ajustes se aplicarán desde ahora."
          onCerrar={() => setNotificacion(null)}
        />
      )}

      {grupos.map((grupo) => {
        const conRpe = grupo.parametros.some((parametro) => parametro.clave === CLAVE_RPE_SOBRECARGA);
        return (
          <SeccionParametros key={grupo.clave} titulo={grupo.nombre} aviso={avisos[grupo.clave]}>
            {grupo.parametros.map((parametro) => (
              <TarjetaParametro
                key={parametro.clave}
                parametro={parametro}
                Icono={iconoDeParametro(parametro.clave)}
                valor={valorDe(parametro)}
                error={erroresCampo[parametro.clave]}
                deshabilitado={guardando}
                onCambiar={(valor) => cambiar(parametro, valor)}
              />
            ))}
            {conRpe && (
              <BarraRpe
                sobrecarga={valorPorClave(CLAVE_RPE_SOBRECARGA)}
                descarga={valorPorClave(CLAVE_RPE_DESCARGA)}
              />
            )}
          </SeccionParametros>
        );
      })}

      {(hayCambios || quiereSalir) && (
        <BarraCambiosPendientes
          quiereSalir={quiereSalir}
          guardando={guardando}
          onGuardar={async () => {
            const guardado = await guardar();
            if (guardado && bloqueo.state === "blocked") bloqueo.proceed();
          }}
          onDescartar={() => {
            descartar();
            if (bloqueo.state === "blocked") bloqueo.proceed();
          }}
          onSeguirEditando={() => {
            if (bloqueo.state === "blocked") bloqueo.reset();
          }}
        />
      )}
    </section>
  );
}
