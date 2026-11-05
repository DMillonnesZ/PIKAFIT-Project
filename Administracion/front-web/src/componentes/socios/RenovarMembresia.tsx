import { useEffect, useState, type FormEvent } from "react";
import { CampoFecha, CampoSeleccion } from "@/componentes/sedes/CamposSede";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { Dialogo } from "@/componentes/ui/Dialogo";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { sociosServicio } from "@/servicios/sociosServicio";
import type { Plan } from "@/tipos/planes";
import type { DetalleSocio } from "@/tipos/socios";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import { formatearDia } from "@/utils/tiempo";
import { InsigniaEstado } from "./InsigniaEstado";
import type { PropuestaRenovacion } from "./FormularioSocio";
import estilos from "./RenovarMembresia.module.css";

interface Props {
  identificador: string;
  planes: readonly Plan[];
  /** Plan y fin ya elegidos en el alta (cuando se llega desde "Renovar su membresía"). */
  propuesta?: PropuestaRenovacion;
  onRenovado: (socio: DetalleSocio) => void;
  onCerrar: () => void;
}

/** Ventana para renovar: elige el plan; las fechas vacías las calcula el back (sin cortes si sigue vigente). */
export function RenovarMembresia({ identificador, planes, propuesta, onRenovado, onCerrar }: Props) {
  const [socio, setSocio] = useState<DetalleSocio | null>(null);
  const [plan, setPlan] = useState(() =>
    propuesta?.plan && planes.some((otro) => otro.identificador === propuesta.plan) ? propuesta.plan : "",
  );
  const [inicio, setInicio] = useState("");
  const [fin, setFin] = useState(propuesta?.fecha_fin ?? "");
  const [intentado, setIntentado] = useState(false);
  const [guardando, setGuardando] = useState(false);
  const [error, setError] = useState<ErrorApi | null>(null);

  useEffect(() => {
    const control = new AbortController();
    sociosServicio
      .obtener(identificador, { signal: control.signal })
      .then(setSocio)
      .catch((e: unknown) => {
        if (!esCancelacion(e)) setError(ErrorApi.desde(e));
      });
    return () => control.abort();
  }, [identificador]);

  const errorPlan = intentado && !plan ? "Elige el plan." : error?.errorDe("plan");
  const mostrarAlerta = error !== null && error.codigo !== "DATOS_INVALIDOS";

  async function renovar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (guardando || !socio) return;
    setIntentado(true);
    if (!plan) return;
    setGuardando(true);
    setError(null);
    try {
      const peticion = { plan, fecha_inicio: inicio || null, fecha_fin: fin || null };
      onRenovado(await sociosServicio.renovar(identificador, peticion));
    } catch (e) {
      setError(ErrorApi.desde(e));
    } finally {
      setGuardando(false);
    }
  }

  return (
    <Dialogo titulo="Renovar membresía" bloqueado={guardando} onCerrar={onCerrar}>
      <form className={estilos.formulario} onSubmit={renovar} noValidate>
        {mostrarAlerta && <Alerta>{mensajeParaMostrar(error)}</Alerta>}
        {socio ? (
          <div className={estilos.resumen}>
            <div>
              <strong>{socio.nombre_completo}</strong>
              <span>
                {socio.membresia.plan.nombre} · {formatearDia(socio.membresia.fecha_inicio)} –{" "}
                {formatearDia(socio.membresia.fecha_fin)}
              </span>
            </div>
            <InsigniaEstado estado={socio.estado} detalle={socio.estado_detalle} />
          </div>
        ) : (
          !error && <p className={estilos.cargando}>Cargando la membresía actual…</p>
        )}

        <CampoSeleccion
          etiqueta="Nuevo plan"
          valor={plan}
          onCambiar={(valor) => {
            setPlan(valor);
            setError(null);
          }}
          opciones={planes.map((otro) => ({
            valor: otro.identificador,
            texto: `${otro.nombre} · ${otro.precio_texto} / ${otro.periodo_texto}`,
          }))}
          vacio={planes.length ? "Elige…" : "Aún no hay planes activos"}
          deshabilitado={planes.length === 0}
          error={errorPlan}
        />
        <div className={estilos.fila2}>
          <CampoFecha
            etiqueta="Inicio (opcional)"
            valor={inicio}
            onCambiar={(valor) => {
              setInicio(valor);
              setError(null);
            }}
            ayuda={socio ? `Vacía: desde el ${formatearDia(socio.renovacion_inicio)}.` : undefined}
            error={error?.errorDe("fecha_inicio")}
          />
          <CampoFecha
            etiqueta="Fin (opcional)"
            valor={fin}
            minimo={inicio || undefined}
            onCambiar={(valor) => {
              setFin(valor);
              setError(null);
            }}
            ayuda="Vacía: según la duración del plan."
            error={error?.errorDe("fecha_fin")}
          />
        </div>

        <div className={estilos.acciones}>
          <Boton variante="discreto" onClick={onCerrar} deshabilitado={guardando}>
            Cancelar
          </Boton>
          <Boton tipo="submit" tamano="compacto" cargando={guardando} deshabilitado={!socio}>
            Renovar
          </Boton>
        </div>
      </form>
    </Dialogo>
  );
}
