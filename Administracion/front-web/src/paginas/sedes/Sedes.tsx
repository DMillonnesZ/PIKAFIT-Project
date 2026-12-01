import { useEffect, useMemo, useState, type CSSProperties, type ReactNode } from "react";
import { TarjetaIndicador } from "@/componentes/inicio/TarjetaIndicador";
import { DetalleSede } from "@/componentes/sedes/DetalleSede";
import { FilaSede } from "@/componentes/sedes/FilaSede";
import { FormularioSede } from "@/componentes/sedes/FormularioSede";
import { Boton } from "@/componentes/ui/Boton";
import { Dialogo } from "@/componentes/ui/Dialogo";
import { IconoBuscar, IconoCheck, IconoLuna, IconoMas, IconoSedes } from "@/componentes/ui/Iconos";
import { MenuFiltros } from "@/componentes/ui/MenuFiltros";
import { Notificacion } from "@/componentes/ui/Notificacion";
import { PantallaCarga } from "@/componentes/ui/PantallaCarga";
import { useSesion } from "@/hooks/useSesion";
import { ErrorDeCarga } from "@/paginas/errores/ErrorPantallaCompleta";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { sedesServicio } from "@/servicios/sedesServicio";
import type { Sede } from "@/tipos/sedes";
import { esGeneral, sedeDe } from "@/utils/alcance";
import { codigoDe, normalizarBusqueda } from "@/utils/identificadores";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import { zonaDe } from "@/utils/sedes";
import estilos from "./Sedes.module.css";

interface Aviso {
  /** Cambia en cada aviso para que la notificación vuelva a entrar aunque ya estuviera visible. */
  id: number;
  tipo: "exito" | "error";
  titulo: string;
  mensaje: string;
}

type Filtro = "todas" | "activas" | "inactivas";

/** Ventana abierta: alta, edición, detalle o una confirmación. */
type Ventana =
  | { tipo: "alta" }
  | { tipo: "edicion"; sede: Sede }
  | { tipo: "detalle"; sede: Sede }
  | { tipo: "principal"; sede: Sede }
  | { tipo: "desactivar"; sede: Sede }
  | { tipo: "eliminar"; sede: Sede };

/** La principal primero y luego por nombre (el mismo orden que el back). */
function ordenar(sedes: Sede[]): Sede[] {
  return [...sedes].sort(
    (a, b) => Number(b.principal) - Number(a.principal) || a.nombre.localeCompare(b.nombre, "es"),
  );
}

/** Reemplaza (o agrega) la sede. Si pasó a ser la principal, las demás dejan de serlo. */
function conSede(lista: Sede[], sede: Sede): Sede[] {
  const codigo = codigoDe(sede.identificador);
  const otras = lista
    .filter((otra) => codigoDe(otra.identificador) !== codigo)
    .map((otra) => (sede.principal && otra.principal ? { ...otra, principal: false } : otra));
  return ordenar([...otras, sede]);
}

/**
 * Sedes del gimnasio (HU-010). La administración general registra, edita, activa o desactiva, cambia la principal
 * y elimina las registradas por error. Un administrador de sede solo ve la suya (HU-006). El back valida cada regla.
 */
export function Sedes() {
  const { administrador } = useSesion();
  const general = esGeneral(administrador);
  const miSede = sedeDe(administrador);
  const [sedes, setSedes] = useState<Sede[] | null>(null);
  const [errorCarga, setErrorCarga] = useState<ErrorApi | null>(null);
  const [intentoCarga, setIntentoCarga] = useState(0);
  const [busqueda, setBusqueda] = useState("");
  const [filtro, setFiltro] = useState<Filtro>("todas");
  const [ventana, setVentana] = useState<Ventana | null>(null);
  const [procesando, setProcesando] = useState(false);
  const [aviso, setAviso] = useState<Aviso | null>(null);

  useEffect(() => {
    const control = new AbortController();
    async function cargar() {
      try {
        setSedes(await sedesServicio.listar({ signal: control.signal }));
        setErrorCarga(null);
      } catch (error) {
        if (esCancelacion(error)) return;
        setErrorCarga(ErrorApi.desde(error));
      }
    }
    void cargar();
    return () => control.abort();
  }, [intentoCarga]);

  const filtradas = useMemo(() => {
    const texto = normalizarBusqueda(busqueda);
    return (sedes ?? []).filter((sede) => {
      if (filtro === "activas" && !sede.activa) return false;
      if (filtro === "inactivas" && sede.activa) return false;
      return !texto || normalizarBusqueda(`${sede.nombre} ${sede.direccion} ${zonaDe(sede)}`).includes(texto);
    });
  }, [sedes, busqueda, filtro]);

  function avisar(tipo: Aviso["tipo"], titulo: string, mensaje: string) {
    setAviso((anterior) => ({ id: (anterior?.id ?? 0) + 1, tipo, titulo, mensaje }));
  }

  const esTuya = (sede: Sede) => miSede !== null && codigoDe(miSede.identificador) === codigoDe(sede.identificador);

  /** Acción rápida desde el menú o una confirmación; deja la lista al día con lo que devuelve el back. */
  async function ejecutar(accion: () => Promise<Sede>, exito: (sede: Sede) => [string, string], error: string) {
    setProcesando(true);
    try {
      const sede = await accion();
      setSedes((lista) => conSede(lista ?? [], sede));
      avisar("exito", ...exito(sede));
    } catch (e) {
      avisar("error", error, mensajeParaMostrar(ErrorApi.desde(e)));
    } finally {
      setProcesando(false);
      setVentana(null);
    }
  }

  async function eliminar(sede: Sede) {
    setProcesando(true);
    try {
      await sedesServicio.eliminar(sede.identificador);
      setSedes((lista) => (lista ?? []).filter((otra) => codigoDe(otra.identificador) !== codigoDe(sede.identificador)));
      avisar("exito", "Sede eliminada", `${sede.nombre} ya no está en la lista. El historial se conserva.`);
    } catch (e) {
      avisar("error", "No se pudo eliminar la sede", mensajeParaMostrar(ErrorApi.desde(e)));
    } finally {
      setProcesando(false);
      setVentana(null);
    }
  }

  function cambiarEstado(sede: Sede) {
    if (sede.activa) {
      setVentana({ tipo: "desactivar", sede });
      return;
    }
    void ejecutar(
      () => sedesServicio.cambiarEstado(sede.identificador, true),
      (nueva) => ["Sede activada", `${nueva.nombre} vuelve a estar activa.`],
      "No se pudo activar la sede",
    );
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

  if (!sedes) return <PantallaCarga mensaje="Cargando las sedes…" />;

  const activas = sedes.filter((sede) => sede.activa).length;

  return (
    <section className={estilos.pagina}>
      <header className={`${estilos.cabecera} anim-entrar-arriba`}>
        <div className={estilos.encabezado}>
          <h1 className={estilos.titulo}>{general ? "Sedes" : "Mi sede"}</h1>
          <p className={estilos.subtitulo}>
            {general
              ? "Gestiona los locales del gimnasio, su ubicación y su información de contacto."
              : "La información de la sede donde trabajas. Los cambios los hace la gerencia general."}
          </p>
        </div>
        {general && (
          <Boton tamano="compacto" icono={<IconoMas />} onClick={() => setVentana({ tipo: "alta" })}>
            Nueva sede
          </Boton>
        )}
      </header>

      {general && (
        <div className={estilos.tarjetas}>
          <TarjetaIndicador titulo="Sedes totales" Icono={IconoSedes} valor={sedes.length} vacio="" retraso={60} />
          <TarjetaIndicador titulo="Sedes activas" Icono={IconoCheck} valor={activas} vacio="" retraso={120} />
          <TarjetaIndicador
            titulo="Sedes inactivas"
            Icono={IconoLuna}
            valor={sedes.length - activas}
            vacio=""
            retraso={180}
          />
        </div>
      )}

      {general && sedes.length > 0 && (
        <div className={`${estilos.filtros} anim-entrar-arriba`} style={{ "--retraso": "240ms" } as CSSProperties}>
          <label className={estilos.buscador}>
            <IconoBuscar />
            <span className="solo-lectores">Buscar sede</span>
            <input
              type="search"
              value={busqueda}
              onChange={(evento) => setBusqueda(evento.target.value)}
              placeholder="Buscar por nombre, dirección o distrito…"
            />
          </label>
          <MenuFiltros
            etiqueta="Filtros de sedes"
            valores={{ estado: filtro }}
            onCambiar={(cambios) => cambios.estado && setFiltro(cambios.estado)}
            categorias={[
              {
                clave: "estado",
                etiqueta: "Estado",
                Icono: IconoCheck,
                porDefecto: "todas",
                opciones: [
                  { valor: "todas", texto: "Todas" },
                  { valor: "activas", texto: "Activas" },
                  { valor: "inactivas", texto: "Inactivas" },
                ],
              },
            ]}
            hayOtros={busqueda.trim() !== ""}
            onLimpiar={() => {
              setBusqueda("");
              setFiltro("todas");
            }}
          />
        </div>
      )}

      {sedes.length === 0 ? (
        <div className={`${estilos.vacio} anim-entrar-arriba`}>
          <span className={estilos.iconoVacio}>
            <IconoSedes tamano={32} />
          </span>
          <h2>{general ? "Aún no hay sedes" : "Aún no tienes una sede asignada"}</h2>
          <p>
            {general
              ? "Registra el primer local del gimnasio: quedará como sede principal, la de la gerencia general."
              : "Pide a la gerencia general que te asigne una sede."}
          </p>
          {general && (
            <Boton tamano="compacto" icono={<IconoMas />} onClick={() => setVentana({ tipo: "alta" })}>
              Registrar la primera sede
            </Boton>
          )}
        </div>
      ) : (
        <div className={`${estilos.tablaCaja} anim-entrar-arriba`} style={{ "--retraso": "300ms" } as CSSProperties}>
          <table className={estilos.tabla}>
            <thead>
              <tr>
                <th scope="col">Sede</th>
                <th scope="col">Dirección</th>
                <th scope="col">Teléfono</th>
                <th scope="col">Horario</th>
                <th scope="col">Personal</th>
                <th scope="col">Estado</th>
                <th scope="col">
                  <span className="solo-lectores">Acciones</span>
                </th>
              </tr>
            </thead>
            <tbody>
              {filtradas.map((sede) => (
                <FilaSede
                  key={sede.identificador}
                  sede={sede}
                  esTuya={esTuya(sede)}
                  puedeGestionar={general}
                  onVer={() => setVentana({ tipo: "detalle", sede })}
                  onEditar={() => setVentana({ tipo: "edicion", sede })}
                  onPrincipal={() => setVentana({ tipo: "principal", sede })}
                  onCambiarEstado={() => cambiarEstado(sede)}
                  onEliminar={() => setVentana({ tipo: "eliminar", sede })}
                />
              ))}
            </tbody>
          </table>
          {filtradas.length === 0 && (
            <p className={estilos.sinResultados}>Ninguna sede coincide con los filtros.</p>
          )}
          <p className={estilos.pie}>
            {filtradas.length === sedes.length
              ? `${sedes.length} ${sedes.length === 1 ? "sede" : "sedes"}`
              : `Mostrando ${filtradas.length} de ${sedes.length} sedes`}
          </p>
        </div>
      )}

      {(ventana?.tipo === "alta" || ventana?.tipo === "edicion") && (
        <FormularioSede
          sede={ventana.tipo === "edicion" ? ventana.sede : undefined}
          esPrimera={sedes.length === 0}
          onCerrar={() => setVentana(null)}
          onActualizado={(sede) => setSedes((lista) => conSede(lista ?? [], sede))}
          onGuardado={(sede, creada) => {
            setVentana(null);
            avisar(
              "exito",
              creada ? "Sede registrada" : "Cambios guardados",
              creada
                ? `${sede.nombre} ya está disponible${sede.principal ? " como sede principal" : ""}.`
                : `Se actualizó la información de ${sede.nombre}.`,
            );
          }}
        />
      )}

      {ventana?.tipo === "detalle" && (
        <DetalleSede
          sede={ventana.sede}
          esTuya={esTuya(ventana.sede)}
          puedeGestionar={general}
          onEditar={() => setVentana({ tipo: "edicion", sede: ventana.sede })}
          onCerrar={() => setVentana(null)}
        />
      )}

      {ventana?.tipo === "principal" && (
        <Confirmacion
          titulo="¿Marcar como sede principal?"
          boton="Marcar como principal"
          procesando={procesando}
          onCerrar={() => setVentana(null)}
          onConfirmar={() =>
            void ejecutar(
              () => sedesServicio.establecerPrincipal(ventana.sede.identificador),
              (sede) => ["Sede principal actualizada", `${sede.nombre} es ahora la sede principal.`],
              "No se pudo cambiar la sede principal",
            )
          }
        >
          <p>
            <strong>{ventana.sede.nombre}</strong> pasará a ser la sede principal.
          </p>
          <ul>
            <li>Quienes trabajan en ella pasan a la gerencia general (acceso total) desde su siguiente acción.</li>
            <li>Los de la sede principal actual pasan a jefes de su sede y solo verán su información.</li>
          </ul>
        </Confirmacion>
      )}

      {ventana?.tipo === "desactivar" && (
        <Confirmacion
          titulo="¿Desactivar esta sede?"
          boton="Desactivar sede"
          procesando={procesando}
          onCerrar={() => setVentana(null)}
          onConfirmar={() =>
            void ejecutar(
              () => sedesServicio.cambiarEstado(ventana.sede.identificador, false),
              (sede) => ["Sede desactivada", `${sede.nombre} quedó inactiva.`],
              "No se pudo desactivar la sede",
            )
          }
        >
          <p>
            <strong>{ventana.sede.nombre}</strong> quedará inactiva.
          </p>
          <ul>
            <li>Su historial se conserva y puedes volver a activarla cuando quieras.</li>
          </ul>
        </Confirmacion>
      )}

      {ventana?.tipo === "eliminar" && (
        <Confirmacion
          titulo="¿Eliminar esta sede?"
          boton="Eliminar sede"
          peligro
          procesando={procesando}
          onCerrar={() => setVentana(null)}
          onConfirmar={() => void eliminar(ventana.sede)}
        >
          <p>
            <strong>{ventana.sede.nombre}</strong> desaparecerá de la lista. Esta acción no se puede deshacer desde el
            panel.
          </p>
          <ul>
            <li>Úsalo solo si la registraste por error; si el local cierra por un tiempo, mejor desactívala.</li>
            <li>Su historial se conserva: el registro y esta eliminación quedan en la bitácora.</li>
            <li>Su nombre queda libre para registrarla de nuevo con los datos correctos.</li>
          </ul>
        </Confirmacion>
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

interface PropsConfirmacion {
  titulo: string;
  boton: string;
  /** Rojo: acción que no se deshace. */
  peligro?: boolean;
  procesando: boolean;
  onConfirmar: () => void;
  onCerrar: () => void;
  children: ReactNode;
}

function Confirmacion({ titulo, boton, peligro = false, procesando, onConfirmar, onCerrar, children }: PropsConfirmacion) {
  return (
    <Dialogo titulo={titulo} bloqueado={procesando} onCerrar={onCerrar}>
      <div className={`${estilos.advertencia} ${peligro ? estilos.advertenciaPeligro : ""}`}>{children}</div>
      <div className={estilos.accionesDialogo}>
        <Boton variante="discreto" onClick={onCerrar} deshabilitado={procesando}>
          Cancelar
        </Boton>
        <Boton variante={peligro ? "peligro" : "primario"} tamano="compacto" cargando={procesando} onClick={onConfirmar}>
          {boton}
        </Boton>
      </div>
    </Dialogo>
  );
}
