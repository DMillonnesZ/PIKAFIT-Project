import { IconoCheck, IconoInfo, IconoLista, IconoProhibido, IconoReloj } from "@/componentes/ui/Iconos";
import type { Lectura } from "@/tipos/asistencias";
import { iniciales } from "@/utils/nombres";
import { formatearDiaDe, horaDe } from "@/utils/tiempo";
import estilos from "./ResultadoLectura.module.css";

interface Props {
  lectura: Lectura | null;
  /** Abre el historial filtrado por el DNI del socio. */
  onVerHistorial: (dni: string) => void;
}

const momento = (iso: string) => `${formatearDiaDe(iso)} – ${horaDe(iso)}`;

/** Tarjeta "Resultado de lectura": el socio y lo que quedó registrado (o por qué no). */
export function ResultadoLectura({ lectura, onVerHistorial }: Props) {
  return (
    <section className={estilos.tarjeta} aria-live="polite">
      <h2 className={estilos.titulo}>Resultado de lectura</h2>
      {!lectura && <p className={estilos.vacio}>Aquí verás al socio apenas se lea su pase o su DNI.</p>}
      {lectura?.tipo === "error" && <Rechazo titulo={lectura.titulo} mensaje={lectura.mensaje} />}
      {lectura?.tipo === "exito" && <Registro lectura={lectura} onVerHistorial={onVerHistorial} />}
    </section>
  );
}

function Rechazo({ titulo, mensaje }: { titulo: string; mensaje: string }) {
  return (
    <div className={`${estilos.cuerpo} anim-entrar-arriba`} role="alert">
      <p className={`${estilos.estado} ${estilos.error}`}>
        <span className={estilos.marca}>
          <IconoProhibido tamano={18} />
        </span>
        {titulo}
      </p>
      <p className={estilos.mensajeError}>{mensaje}</p>
    </div>
  );
}

function Registro({ lectura, onVerHistorial }: { lectura: Extract<Lectura, { tipo: "exito" }>; onVerHistorial: (dni: string) => void }) {
  const { registro } = lectura;
  const { socio } = registro;
  const repetida = registro.estado === "ya_registrada";
  const salida = registro.estado === "salida_registrada";
  const titulo = repetida ? "Ya registrado" : salida ? "Salida registrada" : "Socio registrado";
  const exito = repetida ? registro.mensaje : salida ? "¡Salida registrada con éxito!" : "¡Asistencia registrada con éxito!";

  return (
    <div className={`${estilos.cuerpo} anim-entrar-arriba`} key={`${registro.fecha}-${registro.estado}`}>
      <p className={`${estilos.estado} ${repetida ? estilos.aviso : estilos.ok}`}>
        <span className={estilos.marca}>{repetida ? <IconoInfo tamano={18} /> : <IconoCheck tamano={18} />}</span>
        {titulo}
      </p>

      <div className={estilos.socio}>
        <span className={estilos.avatar} aria-hidden="true">
          {iniciales(socio.nombre_completo)}
        </span>
        <div className={estilos.datos}>
          <p className={estilos.nombre}>{socio.nombre_completo}</p>
          <p className={estilos.dni}>DNI {socio.dni}</p>
          <span className={estilos.plan}>{socio.plan || "Sin plan"}</span>
        </div>
      </div>

      <dl className={estilos.horas}>
        <div>
          <IconoReloj tamano={18} />
          <dt>Ingreso registrado</dt>
          <dd>{momento(registro.ingreso)}</dd>
        </div>
        {registro.salida && (
          <div>
            <IconoReloj tamano={18} />
            <dt>Salida registrada</dt>
            <dd>{momento(registro.salida)}</dd>
          </div>
        )}
      </dl>

      <p className={`${estilos.exito} ${repetida ? estilos.exitoAviso : ""}`}>
        <span className={estilos.marcaGrande}>{repetida ? <IconoInfo tamano={22} /> : <IconoCheck tamano={22} />}</span>
        {exito}
      </p>
      <p className={estilos.membresia}>
        Membresía: {socio.estado_detalle}
        {registro.otra_sede && socio.sede ? ` · Es socio de ${socio.sede.nombre}` : ""}
      </p>

      <button type="button" className={estilos.historial} onClick={() => onVerHistorial(socio.dni)}>
        <IconoLista tamano={18} />
        Ver historial
      </button>
    </div>
  );
}
