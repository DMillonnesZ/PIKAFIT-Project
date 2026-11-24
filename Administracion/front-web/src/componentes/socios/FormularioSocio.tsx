import { useState, type FormEvent } from "react";
import { CampoFecha, CampoSeleccion } from "@/componentes/sedes/CamposSede";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { CampoTexto } from "@/componentes/ui/CampoTexto";
import { IconoCorreo, IconoTelefono } from "@/componentes/ui/Iconos";
import { PanelLateral } from "@/componentes/ui/PanelLateral";
import { Seccion } from "@/componentes/ui/SeccionFormulario";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { sociosServicio } from "@/servicios/sociosServicio";
import type { Plan } from "@/tipos/planes";
import type { Sede } from "@/tipos/sedes";
import type { DetalleSocio, PeticionCrearSocio, PeticionEditarSocio, Socio } from "@/tipos/socios";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import { hoyEnLima, sumarDias } from "@/utils/tiempo";
import { FinSegunPlan } from "./FinSegunPlan";
import { validarCorreo, validarDni, validarNombre, validarTelefono } from "@/utils/validaciones";
import estilos from "./FormularioSocio.module.css";

/** Lo que ya se eligió en el alta, para no volver a escribirlo si se pasa a renovar. */
export interface PropuestaRenovacion {
  plan: string;
}

interface Props {
  /** Sin socio: alta con su membresía. Con socio: edición de sus datos (la membresía se renueva aparte). */
  socio?: Socio;
  /** Planes activos (el back vuelve a validar que lo estén). */
  planes: readonly Plan[];
  /** Sedes activas para elegir; null: administrador de sede (el back usa la suya). */
  sedes: readonly Sede[] | null;
  /** Nombre de la sede del administrador de sede, solo para mostrarla. */
  sedePropia?: string;
  onGuardado: (socio: DetalleSocio, creado: boolean) => void;
  /** El DNI o el correo es de un socio vencido: el back ofrece renovar su membresía en vez de crear otra cuenta. */
  onRenovar: (identificador: string, propuesta: PropuestaRenovacion) => void;
  onCerrar: () => void;
}

const ERRORES_DE_CAMPO = new Set(["DATOS_INVALIDOS", "DATO_DUPLICADO", "SOCIO_RENOVABLE"]);

type Campos = PeticionCrearSocio;
/** El back acepta el inicio de hoy a 90 días más. */
const DIAS_ADELANTE_INICIO = 90;
type Errores = Partial<Record<keyof Campos, string>>;

function textoPlan(plan: Plan): string {
  return `${plan.nombre} · ${plan.precio_texto} / ${plan.periodo_texto}`;
}

/**
 * Panel para registrar a un socio con su membresía (HU-057) o editar sus datos. El back valida los duplicados
 * (DNI y correo), las fechas y el plan, y al guardar la cuenta queda activa para entrar a la app.
 */
export function FormularioSocio({ socio, planes, sedes, sedePropia, onGuardado, onRenovar, onCerrar }: Props) {
  const editando = socio !== undefined;
  const [datos, setDatos] = useState<Campos>({
    nombres: socio?.nombres ?? "",
    apellidos: socio?.apellidos ?? "",
    dni: socio?.dni ?? "",
    correo: socio?.correo ?? "",
    telefono: socio?.telefono ?? "",
    sede: socio?.sede?.identificador ?? (sedes?.length === 1 ? sedes[0].identificador : ""),
    plan: "",
    fecha_inicio: hoyEnLima(),
  });
  const [intentado, setIntentado] = useState(false);
  const [guardando, setGuardando] = useState(false);
  const [error, setError] = useState<ErrorApi | null>(null);

  function validar(): Errores {
    const errores: Errores = {
      nombres: validarNombre(datos.nombres, "nombres"),
      apellidos: validarNombre(datos.apellidos, "apellidos"),
      dni: validarDni(datos.dni),
      correo: validarCorreo(datos.correo),
      telefono: validarTelefono(datos.telefono, false),
      sede: sedes && !datos.sede ? "Elige la sede." : undefined,
      plan: !editando && !datos.plan ? "Elige el plan." : undefined,
      fecha_inicio:
        editando
          ? undefined
          : !datos.fecha_inicio
            ? "Indica la fecha de inicio."
            : datos.fecha_inicio < hoyEnLima()
              ? "La fecha de inicio no puede ser anterior a hoy."
              : undefined,
    };
    return Object.fromEntries(Object.entries(errores).filter(([, mensaje]) => mensaje)) as Errores;
  }

  const erroresFront = intentado ? validar() : {};
  const errorDe = (campo: keyof Campos) => erroresFront[campo] ?? error?.errorDe(campo);
  const mostrarAlerta = error !== null && !ERRORES_DE_CAMPO.has(error.codigo);
  const renovable = error?.codigo === "SOCIO_RENOVABLE" ? error.errorDe("socio") : undefined;

  function cambiar(nuevos: Partial<Campos>) {
    setDatos((actuales) => ({ ...actuales, ...nuevos }));
    if (error && ERRORES_DE_CAMPO.has(error.codigo)) setError(null);
  }

  async function guardar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (guardando) return;
    setIntentado(true);
    if (Object.keys(validar()).length) return;
    setGuardando(true);
    setError(null);
    try {
      if (!socio) {
        onGuardado(await sociosServicio.crear(datos), true);
        return;
      }
      const cambios: PeticionEditarSocio = {};
      for (const campo of ["nombres", "apellidos", "dni", "correo", "telefono"] as const) {
        if (datos[campo].trim() !== socio[campo]) cambios[campo] = datos[campo];
      }
      if (sedes && datos.sede !== socio.sede?.identificador) cambios.sede = datos.sede;
      if (!Object.keys(cambios).length) {
        onCerrar(); // nada que guardar
        return;
      }
      onGuardado(await sociosServicio.editar(socio.identificador, cambios), false);
    } catch (e) {
      setError(ErrorApi.desde(e));
    } finally {
      setGuardando(false);
    }
  }

  return (
    <PanelLateral
      titulo={editando ? "Editar socio" : "Nuevo socio"}
      descripcion={editando ? socio.nombre_completo : "Al guardar, su cuenta queda activa para entrar a la app."}
      bloqueado={guardando}
      onCerrar={onCerrar}
      pie={
        <>
          <Boton variante="discreto" onClick={onCerrar} deshabilitado={guardando}>
            Cancelar
          </Boton>
          <Boton tipo="submit" tamano="compacto" cargando={guardando} formulario="formulario-socio">
            {guardando ? "Guardando…" : editando ? "Guardar cambios" : "Registrar socio"}
          </Boton>
        </>
      }
    >
      <form id="formulario-socio" className={estilos.formulario} onSubmit={guardar} noValidate>
        {mostrarAlerta && <Alerta>{mensajeParaMostrar(error)}</Alerta>}
        {renovable && (
          <div className={estilos.renovable} role="status">
            <p>{error?.errorDe("dni") ?? error?.errorDe("correo")}</p>
            <Boton
              tamano="compacto"
              onClick={() => onRenovar(renovable, { plan: datos.plan })}
            >
              Renovar su membresía
            </Boton>
          </div>
        )}

        <Seccion numero={1} titulo="Datos personales">
          <div className={estilos.fila2}>
            <CampoTexto
              etiqueta="Nombres"
              valor={datos.nombres}
              onCambiar={(nombres) => cambiar({ nombres })}
              autoComplete="off"
              autoFocus={!editando}
              error={errorDe("nombres")}
            />
            <CampoTexto
              etiqueta="Apellidos"
              valor={datos.apellidos}
              onCambiar={(apellidos) => cambiar({ apellidos })}
              autoComplete="off"
              error={errorDe("apellidos")}
            />
          </div>
          <div className={estilos.fila2}>
            <CampoTexto
              etiqueta="DNI"
              valor={datos.dni}
              onCambiar={(dni) => cambiar({ dni: dni.replace(/\D/g, "").slice(0, 8) })}
              autoComplete="off"
              error={renovable ? undefined : errorDe("dni")}
            />
            <CampoTexto
              etiqueta="Teléfono (opcional)"
              valor={datos.telefono}
              onCambiar={(telefono) => cambiar({ telefono })}
              icono={<IconoTelefono />}
              autoComplete="off"
              error={errorDe("telefono")}
            />
          </div>
        </Seccion>

        <Seccion numero={2} titulo="Acceso a la app">
          <CampoTexto
            etiqueta="Correo de Google"
            tipo="email"
            valor={datos.correo}
            onCambiar={(correo) => cambiar({ correo })}
            icono={<IconoCorreo />}
            autoComplete="off"
            error={renovable ? undefined : errorDe("correo")}
          />
          <p className={estilos.nota}>El socio entra a PikaFit con su DNI y esta cuenta de Google.</p>
        </Seccion>

        <Seccion numero={3} titulo={editando ? "Sede" : "Membresía"}>
          {sedes ? (
            <CampoSeleccion
              etiqueta="Sede"
              valor={datos.sede}
              onCambiar={(sede) => cambiar({ sede })}
              opciones={sedes.map((sede) => ({ valor: sede.identificador, texto: sede.nombre }))}
              vacio="Elige…"
              ayuda={sedes.length === 0 ? "Aún no hay sedes activas." : undefined}
              error={errorDe("sede")}
            />
          ) : (
            <p className={estilos.nota}>
              Sede: <strong>{socio?.sede?.nombre ?? sedePropia ?? "tu sede"}</strong>
            </p>
          )}
          {!editando && (
            <>
              <CampoSeleccion
                etiqueta="Plan"
                valor={datos.plan}
                onCambiar={(plan) => cambiar({ plan })}
                opciones={planes.map((plan) => ({ valor: plan.identificador, texto: textoPlan(plan) }))}
                vacio={planes.length ? "Elige…" : "Aún no hay planes activos"}
                deshabilitado={planes.length === 0}
                error={errorDe("plan")}
              />
              <div className={estilos.fila2}>
                <CampoFecha
                  etiqueta="Fecha de inicio"
                  valor={datos.fecha_inicio}
                  minimo={hoyEnLima()}
                  maximo={sumarDias(hoyEnLima(), DIAS_ADELANTE_INICIO)}
                  onCambiar={(fecha_inicio) => cambiar({ fecha_inicio })}
                  error={errorDe("fecha_inicio")}
                />
                <FinSegunPlan
                  plan={planes.find((plan) => plan.identificador === datos.plan)}
                  inicio={datos.fecha_inicio}
                />
              </div>
            </>
          )}
          {editando && <p className={estilos.nota}>El plan y las fechas cambian al renovar la membresía.</p>}
        </Seccion>
      </form>
    </PanelLateral>
  );
}
