import { useEffect, useMemo, useRef, useState, type CSSProperties, type ReactNode } from "react";
import { FichaClinica } from "@/componentes/clinicas/FichaClinica";
import { FormularioClinica } from "@/componentes/clinicas/FormularioClinica";
import { TarjetaClinica } from "@/componentes/clinicas/TarjetaClinica";
import { TarjetaIndicador } from "@/componentes/inicio/TarjetaIndicador";
import { Boton } from "@/componentes/ui/Boton";
import { Dialogo } from "@/componentes/ui/Dialogo";
import { IconoBuscar, IconoCheck, IconoClinicas, IconoLuna, IconoMas } from "@/componentes/ui/Iconos";
import { MenuFiltros } from "@/componentes/ui/MenuFiltros";
import { Notificacion } from "@/componentes/ui/Notificacion";
import { PanelLateral } from "@/componentes/ui/PanelLateral";
import { PantallaCarga } from "@/componentes/ui/PantallaCarga";
import { useMedia } from "@/hooks/useMedia";
import { useRefresco } from "@/hooks/useRefresco";
import { useSesion } from "@/hooks/useSesion";
import { ErrorDeCarga } from "@/paginas/errores/ErrorPantallaCompleta";
import { clinicasServicio } from "@/servicios/clinicasServicio";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import type { Clinica } from "@/tipos/clinicas";
import { esGeneral } from "@/utils/alcance";
import { codigoDe, normalizarBusqueda } from "@/utils/identificadores";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import { zonaDe } from "@/utils/sedes";
import estilos from "./Clinicas.module.css";

interface Aviso {
  id: number;
  tipo: "exito" | "error";
  titulo: string;
  mensaje: string;
}

type Filtro = "todas" | "activas" | "inactivas";

type Ventana =
  | { tipo: "alta" }
  | { tipo: "edicion"; clinica: Clinica }
  | { tipo: "desactivar"; clinica: Clinica }
  | { tipo: "eliminar"; clinica: Clinica };

const MINUTO_MS = 60_000;

const mismo = (a: Clinica, b: Clinica) => codigoDe(a.identificador) === codigoDe(b.identificador);

/** Reemplaza (o agrega) la clínica y deja la lista ordenada por nombre, como el back. */
function conClinica(lista: Clinica[], clinica: Clinica): Clinica[] {
  return [...lista.filter((otra) => !mismo(otra, clinica)), clinica].sort((a, b) =>
    a.nombre.localeCompare(b.nombre, "es"),
  );
}

/**
 * Clínicas afiliadas (HU-010): lista a la izquierda y el detalle a la derecha (en pantallas angostas, el detalle se
 * abre como panel). La gerencia general las afilia, edita su afiliación, las desactiva y elimina; un jefe de sede
 * solo consulta. El contacto, el horario y la guía los mantiene cada clínica. El back valida cada regla.
 */
export function Clinicas() {
  const { administrador } = useSesion();
  const general = esGeneral(administrador);
  const ancha = useMedia("(min-width: 1180px)");
  const [clinicas, setClinicas] = useState<Clinica[] | null>(null);
  const [errorCarga, setErrorCarga] = useState<ErrorApi | null>(null);
  const [intentoCarga, setIntentoCarga] = useState(0);
  const [busqueda, setBusqueda] = useState("");
  const [filtro, setFiltro] = useState<Filtro>("todas");
  const [elegida, setElegida] = useState<string | null>(null);
  const [ventana, setVentana] = useState<Ventana | null>(null);
  const [procesando, setProcesando] = useState(false);
  const [aviso, setAviso] = useState<Aviso | null>(null);
  // "Activa" o "Sin servicio" depende de la hora: se vuelve a pedir cada minuto y al volver a la pestaña
  const refresco = useRefresco(MINUTO_MS);
  const cargada = useRef(false);

  useEffect(() => {
    const control = new AbortController();
    async function cargar() {
      try {
        setClinicas(await clinicasServicio.listar({ signal: control.signal }));
        setErrorCarga(null);
        cargada.current = true;
      } catch (error) {
        // Si falla un refresco, se queda la lista que ya se ve
        if (esCancelacion(error) || cargada.current) return;
        setErrorCarga(ErrorApi.desde(error));
      }
    }
    void cargar();
    return () => control.abort();
  }, [intentoCarga, refresco]);

  const filtradas = useMemo(() => {
    const texto = normalizarBusqueda(busqueda);
    return (clinicas ?? []).filter((clinica) => {
      if (filtro === "activas" && !clinica.activa) return false;
      if (filtro === "inactivas" && clinica.activa) return false;
      return !texto || normalizarBusqueda(`${clinica.nombre} ${clinica.direccion} ${zonaDe(clinica)}`).includes(texto);
    });
  }, [clinicas, busqueda, filtro]);

  // En pantalla ancha siempre hay una elegida (la primera de la lista si no se eligió otra)
  const seleccion =
    filtradas.find((clinica) => elegida !== null && codigoDe(clinica.identificador) === elegida) ??
    (ancha ? filtradas[0] : undefined);

  function avisar(tipo: Aviso["tipo"], titulo: string, mensaje: string) {
    setAviso((anterior) => ({ id: (anterior?.id ?? 0) + 1, tipo, titulo, mensaje }));
  }

  function actualizar(clinica: Clinica) {
    setClinicas((lista) => conClinica(lista ?? [], clinica));
  }

  async function cambiarEstado(clinica: Clinica, activa: boolean) {
    setProcesando(true);
    try {
      const nueva = await clinicasServicio.cambiarEstado(clinica.identificador, activa);
      actualizar(nueva);
      avisar(
        "exito",
        activa ? "Clínica activada" : "Clínica desactivada",
        activa ? `${nueva.nombre} vuelve a mostrarse a los socios.` : `${nueva.nombre} ya no se muestra a los socios.`,
      );
    } catch (e) {
      avisar("error", "No se pudo cambiar el estado", mensajeParaMostrar(ErrorApi.desde(e)));
    } finally {
      setProcesando(false);
      setVentana(null);
    }
  }

  async function eliminar(clinica: Clinica) {
    setProcesando(true);
    try {
      await clinicasServicio.eliminar(clinica.identificador);
      setClinicas((lista) => (lista ?? []).filter((otra) => !mismo(otra, clinica)));
      setElegida(null);
      avisar("exito", "Clínica eliminada", `${clinica.nombre} ya no está en la lista. El historial se conserva.`);
    } catch (e) {
      avisar("error", "No se pudo eliminar la clínica", mensajeParaMostrar(ErrorApi.desde(e)));
    } finally {
      setProcesando(false);
      setVentana(null);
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

  if (!clinicas) return <PantallaCarga mensaje="Cargando las clínicas…" />;

  const activas = clinicas.filter((clinica) => clinica.activa).length;
  const atendiendo = clinicas.filter((clinica) => clinica.activa && clinica.abierta_ahora).length;
  const ficha = seleccion && (
    <FichaClinica
      key={seleccion.identificador}
      clinica={seleccion}
      puedeGestionar={general}
      onEditar={() => setVentana({ tipo: "edicion", clinica: seleccion })}
      onCambiarEstado={() =>
        seleccion.activa ? setVentana({ tipo: "desactivar", clinica: seleccion }) : void cambiarEstado(seleccion, true)
      }
      onEliminar={() => setVentana({ tipo: "eliminar", clinica: seleccion })}
    />
  );

  return (
    <section className={estilos.pagina}>
      <header className={`${estilos.cabecera} anim-entrar-arriba`}>
        <div className={estilos.encabezado}>
          <h1 className={estilos.titulo}>Clínicas</h1>
          <p className={estilos.subtitulo}>
            {general
              ? "Afilia clínicas y asígnales su jefe en Personal; cada clínica mantiene su horario, contacto y guía."
              : "Las clínicas afiliadas al gimnasio, su horario y la guía del chequeo general."}
          </p>
        </div>
        {general && (
          <Boton tamano="compacto" icono={<IconoMas />} onClick={() => setVentana({ tipo: "alta" })}>
            Nueva clínica
          </Boton>
        )}
      </header>

      <div className={estilos.tarjetas}>
        <TarjetaIndicador titulo="Total de clínicas" Icono={IconoClinicas} valor={clinicas.length} vacio="" retraso={60} />
        <TarjetaIndicador
          titulo="Clínicas activas"
          Icono={IconoCheck}
          valor={activas}
          detalle={`${atendiendo} ${atendiendo === 1 ? "atiende" : "atienden"} ahora`}
          vacio=""
          retraso={120}
        />
        <TarjetaIndicador
          titulo="Clínicas inactivas"
          Icono={IconoLuna}
          valor={clinicas.length - activas}
          vacio=""
          retraso={180}
        />
      </div>

      {clinicas.length > 0 && (
        <div className={`${estilos.filtros} anim-entrar-arriba`} style={{ "--retraso": "240ms" } as CSSProperties}>
          <label className={estilos.buscador}>
            <IconoBuscar />
            <span className="solo-lectores">Buscar clínica</span>
            <input
              type="search"
              value={busqueda}
              onChange={(evento) => setBusqueda(evento.target.value)}
              placeholder="Buscar por nombre, dirección o distrito…"
            />
          </label>
          <MenuFiltros
            etiqueta="Filtros de clínicas"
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

      {clinicas.length === 0 ? (
        <div className={`${estilos.vacio} anim-entrar-arriba`}>
          <span className={estilos.iconoVacio}>
            <IconoClinicas tamano={32} />
          </span>
          <h2>Aún no hay clínicas afiliadas</h2>
          <p>
            {general
              ? "Registra la primera: los socios verán su ubicación, su horario y la guía del chequeo general."
              : "Cuando la gerencia general registre una, aparecerá aquí."}
          </p>
          {general && (
            <Boton tamano="compacto" icono={<IconoMas />} onClick={() => setVentana({ tipo: "alta" })}>
              Registrar la primera clínica
            </Boton>
          )}
        </div>
      ) : (
        <div className={`${estilos.contenido} anim-entrar-arriba`} style={{ "--retraso": "300ms" } as CSSProperties}>
          <div className={estilos.lista}>
            {filtradas.map((clinica) => (
              <TarjetaClinica
                key={clinica.identificador}
                clinica={clinica}
                elegida={seleccion !== undefined && mismo(seleccion, clinica)}
                onElegir={() => setElegida(codigoDe(clinica.identificador))}
              />
            ))}
            {filtradas.length === 0 && <p className={estilos.sinResultados}>Ninguna clínica coincide con los filtros.</p>}
          </div>
          {ancha && <div className={estilos.detalle}>{ficha}</div>}
        </div>
      )}

      {/* Pantalla angosta: el detalle se abre como panel */}
      {!ancha && seleccion && !ventana && (
        <PanelLateral titulo="Detalle de la clínica" onCerrar={() => setElegida(null)}>
          {ficha}
        </PanelLateral>
      )}

      {(ventana?.tipo === "alta" || ventana?.tipo === "edicion") && (
        <FormularioClinica
          clinica={ventana.tipo === "edicion" ? ventana.clinica : undefined}
          onCerrar={() => setVentana(null)}
          onActualizado={actualizar}
          onGuardado={(clinica, creada) => {
            setVentana(null);
            setElegida(codigoDe(clinica.identificador));
            avisar(
              "exito",
              creada ? "Clínica registrada" : "Cambios guardados",
              creada ? `${clinica.nombre} ya se muestra a los socios.` : `Se actualizó la información de ${clinica.nombre}.`,
            );
          }}
        />
      )}

      {ventana?.tipo === "desactivar" && (
        <Confirmacion
          titulo="¿Desactivar esta clínica?"
          boton="Desactivar clínica"
          procesando={procesando}
          onCerrar={() => setVentana(null)}
          onConfirmar={() => void cambiarEstado(ventana.clinica, false)}
        >
          <p>
            <strong>{ventana.clinica.nombre}</strong> dejará de mostrarse a los socios.
          </p>
          <ul>
            <li>Su jefe y sus recepcionistas no podrán entrar al panel; se cierran sus sesiones abiertas.</li>
            <li>Su historial se conserva y puedes volver a activarla cuando quieras.</li>
          </ul>
        </Confirmacion>
      )}

      {ventana?.tipo === "eliminar" && (
        <Confirmacion
          titulo="¿Eliminar esta clínica?"
          boton="Eliminar clínica"
          peligro
          procesando={procesando}
          onCerrar={() => setVentana(null)}
          onConfirmar={() => void eliminar(ventana.clinica)}
        >
          <p>
            <strong>{ventana.clinica.nombre}</strong> desaparecerá de la lista. Esta acción no se puede deshacer desde
            el panel.
          </p>
          <ul>
            <li>Úsalo solo si la registraste por error; si la afiliación termina por un tiempo, mejor desactívala.</li>
            <li>Su historial se conserva en la bitácora.</li>
            <li>Su RUC queda libre para registrarla de nuevo con los datos correctos.</li>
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
