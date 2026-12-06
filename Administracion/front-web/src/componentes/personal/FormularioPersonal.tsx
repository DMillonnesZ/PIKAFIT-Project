import { useState, type FormEvent } from "react";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { CampoTexto } from "@/componentes/ui/CampoTexto";
import { Dialogo } from "@/componentes/ui/Dialogo";
import { IconoCorreo } from "@/componentes/ui/Iconos";
import { CampoSeleccion } from "@/componentes/sedes/CamposSede";
import { DESCRIPCION_CARGO } from "@/constantes/personal";
import { CARGOS_DEL_GIMNASIO, NOMBRES_CARGO } from "@/constantes/roles";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import type { GestorPersonal } from "@/servicios/personalServicio";
import type { Cargo, MiembroPersonal, PeticionEditarPersonal } from "@/tipos/personal";
import type { Clinica } from "@/tipos/clinicas";
import type { Sede } from "@/tipos/sedes";
import { codigoDe } from "@/utils/identificadores";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import { soloNombre, validarCorreo, validarDni, validarNombre } from "@/utils/validaciones";
import estilos from "./FormularioPersonal.module.css";

interface Props {
  /** Sin miembro: alta (HU-007). Con miembro: edición de datos, cargo (HU-005) y si la cuenta está activa. */
  miembro?: MiembroPersonal;
  /** La cuenta con la sesión abierta: no puede cambiar su propio cargo ni su sede, ni desactivarse. */
  esUsted?: boolean;
  /** Ya hay un gerente general (otra cuenta): ese cargo queda bloqueado. El back también lo rechaza. */
  hayGerente?: boolean;
  /** Sedes activas (HU-006): cualquiera, también la principal, se asigna a un jefe de sede. */
  sedes: readonly Sede[];
  /** Clínicas activas para asignar a un jefe de clínica. Vacío: aún no hay (ese cargo queda bloqueado). */
  clinicas: readonly Clinica[];
  /** A qué API van los cambios (personal del gimnasio o recepcionistas de la clínica). */
  servicio: GestorPersonal;
  /** Todas las cuentas tienen este cargo y su clínica la pone el back: no se eligen cargo, sede ni clínica. */
  cargoFijo?: Cargo;
  /** Cada vez que el back confirma un cambio (para actualizar la lista aunque el siguiente falle). */
  onActualizado: (miembro: MiembroPersonal) => void;
  /** Todo se guardó: se cierra la ventana. */
  onGuardado: (miembro: MiembroPersonal) => void;
  onCerrar: () => void;
}

/** Mismo formato que en el acceso, con el texto en tercera persona (el correo es de otra persona). */
function validarCorreoEmpresa(correo: string): string | undefined {
  return correo.trim() ? validarCorreo(correo) : "Ingresa el correo.";
}

/** Errores del back que van bajo un campo y no en la alerta. */
const ERRORES_DE_CAMPO = new Set(["DATOS_INVALIDOS", "DATO_DUPLICADO"]);

/** Mismo registro aunque el slug haya cambiado (se compara el código del final). */
function mismoCodigo(a: string | undefined, b: string | undefined): boolean {
  return (a ? codigoDe(a) : "") === (b ? codigoDe(b) : "");
}

/**
 * Ventana para registrar o editar una cuenta del personal.
 * Al registrar, la cuenta queda pendiente y el back envía el código de activación al correo.
 * El correo no se edita: es con lo que la persona inicia sesión.
 */
export function FormularioPersonal({
  miembro,
  esUsted = false,
  hayGerente = false,
  sedes,
  clinicas,
  servicio,
  cargoFijo,
  onActualizado,
  onGuardado,
  onCerrar,
}: Props) {
  const editando = miembro !== undefined;
  const [nombres, setNombres] = useState(miembro?.nombres ?? "");
  const [apellidos, setApellidos] = useState(miembro?.apellidos ?? "");
  const [dni, setDni] = useState(miembro?.dni ?? "");
  const [correo, setCorreo] = useState("");
  const [cargo, setCargo] = useState<Cargo>(
    miembro?.cargo ?? cargoFijo ?? (!hayGerente ? "gerente_general" : sedes.length || !clinicas.length ? "jefe_sede" : "jefe_clinica"),
  );
  const [activa, setActiva] = useState(miembro?.estado !== "inactivo");
  // Identificador de la sede del jefe de sede (el gerente general no la elige: la suya es la principal)
  const [sede, setSede] = useState(miembro?.cargo === "jefe_sede" ? (miembro.sede?.identificador ?? "") : "");
  // Identificador de la clínica del jefe de clínica
  const [clinica, setClinica] = useState(miembro?.clinica?.identificador ?? "");
  const [intentado, setIntentado] = useState(false);
  const [guardando, setGuardando] = useState(false);
  const [error, setError] = useState<ErrorApi | null>(null);

  const asignable = cargoFijo === undefined;
  const deClinica = asignable && cargo === "jefe_clinica";
  const conSede = asignable && cargo === "jefe_sede";

  // Primero la validación del front; si pasa, el mensaje que haya devuelto el back para ese campo
  const errores = {
    nombres: (intentado ? validarNombre(nombres, "nombres") : undefined) ?? error?.errorDe("nombres"),
    apellidos: (intentado ? validarNombre(apellidos, "apellidos") : undefined) ?? error?.errorDe("apellidos"),
    dni: (intentado && (!editando || dni) ? validarDni(dni) : undefined) ?? error?.errorDe("dni"),
    correo: (intentado && !editando ? validarCorreoEmpresa(correo) : undefined) ?? error?.errorDe("correo"),
    cargo: error?.errorDe("cargo"),
    sede: (intentado ? validarSede() : undefined) ?? error?.errorDe("sede"),
    clinica: (intentado ? validarClinica() : undefined) ?? error?.errorDe("clinica"),
  };
  const opcionesClinica = clinicas.map((opcion) => ({ valor: opcion.identificador, texto: opcion.nombre }));
  // Si su clínica actual ya no está activa, igual se muestra para no perderla al editar
  if (miembro?.clinica && !clinicas.some((opcion) => mismoCodigo(opcion.identificador, miembro.clinica?.identificador))) {
    opcionesClinica.unshift({ valor: miembro.clinica.identificador, texto: `${miembro.clinica.nombre} (inactiva)` });
  }

  /** El jefe de clínica necesita su clínica. */
  function validarClinica(): string | undefined {
    if (!deClinica || clinica) return undefined;
    return "Elige la clínica.";
  }
  const opcionesSede = sedes.map((opcion) => ({
    valor: opcion.identificador,
    texto: opcion.principal ? `${opcion.nombre} (principal)` : opcion.nombre,
  }));
  // Si su sede actual ya no está activa, igual se muestra para no perderla al editar
  if (
    miembro?.cargo === "jefe_sede" &&
    miembro.sede &&
    !sedes.some((opcion) => mismoCodigo(opcion.identificador, miembro.sede?.identificador))
  ) {
    opcionesSede.unshift({ valor: miembro.sede.identificador, texto: `${miembro.sede.nombre} (inactiva)` });
  }

  /** El jefe de sede necesita su sede (puede ser la principal). */
  function validarSede(): string | undefined {
    if (!conSede || sede) return undefined;
    return "Elige la sede de este jefe.";
  }
  const mostrarAlerta = error !== null && !ERRORES_DE_CAMPO.has(error.codigo);

  /** Al escribir en un campo se borra el error del back de ese campo. */
  function cambiar(setter: (valor: string) => void) {
    return (valor: string) => {
      setter(valor);
      if (error && ERRORES_DE_CAMPO.has(error.codigo)) setError(null);
    };
  }

  /** En la edición solo se envía lo que cambió; al cambiar de cargo va también su sede o su clínica. */
  function cambios(): PeticionEditarPersonal {
    if (!miembro) return {};
    const datos: PeticionEditarPersonal = {};
    const cambiaCargo = cargo !== miembro.cargo;
    if (nombres.trim() !== miembro.nombres) datos.nombres = nombres.trim();
    if (apellidos.trim() !== miembro.apellidos) datos.apellidos = apellidos.trim();
    if (dni.trim() !== (miembro.dni ?? "")) datos.dni = dni.trim();
    if (cambiaCargo) datos.cargo = cargo;
    if (conSede && (cambiaCargo || !mismoCodigo(sede, miembro.sede?.identificador))) datos.sede = sede;
    if (deClinica && (cambiaCargo || !mismoCodigo(clinica, miembro.clinica?.identificador))) datos.clinica = clinica;
    return datos;
  }

  async function guardar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (guardando) return;
    setIntentado(true);
    const invalido =
      validarNombre(nombres, "nombres") ||
      validarNombre(apellidos, "apellidos") ||
      ((!editando || dni) && validarDni(dni)) ||
      (!editando && validarCorreoEmpresa(correo)) ||
      validarSede() ||
      validarClinica();
    if (invalido) return;

    setGuardando(true);
    setError(null);
    try {
      if (miembro) {
        // Datos y cargo primero; luego, si cambió, el estado. Sin cambios no hay nada que guardar.
        let actual = miembro;
        const datos = cambios();
        if (Object.keys(datos).length) {
          actual = await servicio.editar(miembro.identificador, datos);
          onActualizado(actual);
        }
        if (activa !== (miembro.estado !== "inactivo")) {
          actual = await servicio.cambiarEstado(miembro.identificador, activa);
          onActualizado(actual);
        }
        onGuardado(actual);
      } else {
        onGuardado(
          await servicio.crear({
            nombres: nombres.trim(),
            apellidos: apellidos.trim(),
            dni: dni.trim(),
            correo: correo.trim(),
            cargo,
            ...(conSede ? { sede } : {}),
            ...(deClinica ? { clinica } : {}),
          }),
        );
      }
    } catch (e) {
      setError(ErrorApi.desde(e));
    } finally {
      setGuardando(false);
    }
  }

  return (
    <Dialogo
      titulo={editando ? "Editar cuenta" : asignable ? "Agregar personal" : `Agregar ${NOMBRES_CARGO[cargo].toLowerCase()}`}
      descripcion={
        !editando
          ? "Le enviaremos un código a su correo para que active su cuenta y cree su contraseña."
          : asignable
            ? "El nuevo cargo rige desde su siguiente acción en el panel, sin que tenga que volver a iniciar sesión."
            : "Cambia sus datos o desactiva su cuenta por un tiempo."
      }
      bloqueado={guardando}
      onCerrar={onCerrar}
    >
      <form className={estilos.formulario} onSubmit={guardar} noValidate>
        {mostrarAlerta && <Alerta>{mensajeParaMostrar(error)}</Alerta>}

        <div className={estilos.fila}>
          <CampoTexto
            etiqueta="Nombres"
            valor={nombres}
            onCambiar={cambiar((valor) => setNombres(soloNombre(valor)))}
            autoComplete="off"
            autoFocus
            error={errores.nombres}
          />
          <CampoTexto
            etiqueta="Apellidos"
            valor={apellidos}
            onCambiar={cambiar((valor) => setApellidos(soloNombre(valor)))}
            autoComplete="off"
            error={errores.apellidos}
          />
        </div>

        <CampoTexto
          etiqueta="DNI"
          valor={dni}
          // Solo dígitos y como máximo 8
          onCambiar={cambiar((valor) => setDni(valor.replace(/\D/g, "").slice(0, 8)))}
          autoComplete="off"
          error={errores.dni}
        />

        {editando ? (
          // El correo no se edita: es con lo que inicia sesión
          <p className={estilos.correoFijo} title="El correo no se puede editar" aria-disabled="true">
            <IconoCorreo />
            <span>{miembro.correo}</span>
          </p>
        ) : (
          <CampoTexto
            etiqueta="Correo de la empresa"
            tipo="email"
            maxLength={254}
            valor={correo}
            onCambiar={cambiar(setCorreo)}
            icono={<IconoCorreo />}
            autoComplete="off"
            error={errores.correo}
          />
        )}

        {asignable && (
          <fieldset className={estilos.roles} disabled={esUsted || guardando}>
            <legend className={estilos.leyenda}>Cargo</legend>
            {CARGOS_DEL_GIMNASIO.map((opcion) => {
              // Con gerente general ya registrado, sin sedes o sin clínicas activas, ese cargo queda bloqueado (salvo el suyo)
              const falta =
                miembro?.cargo === opcion
                  ? undefined
                  : opcion === "gerente_general" && hayGerente
                    ? "Ya hay un gerente general registrado."
                    : opcion === "jefe_sede" && sedes.length === 0
                      ? "Primero registra una sede en Sedes"
                      : opcion === "jefe_clinica" && clinicas.length === 0
                        ? "Primero registra una clínica en Clínicas"
                        : undefined;
              return (
                <label
                  key={opcion}
                  className={`${estilos.rol} ${cargo === opcion ? estilos.elegido : ""} ${falta ? estilos.bloqueado : ""}`}
                >
                  <input
                    type="radio"
                    name="cargo"
                    value={opcion}
                    checked={cargo === opcion}
                    disabled={falta !== undefined}
                    onChange={() => {
                      setCargo(opcion);
                      if (error?.errorDe("cargo") || error?.errorDe("sede") || error?.errorDe("clinica")) setError(null);
                    }}
                  />
                  <span className={estilos.textoRol}>
                    {NOMBRES_CARGO[opcion]}
                    <small>{falta ?? DESCRIPCION_CARGO[opcion]}</small>
                  </span>
                </label>
              );
            })}
            {esUsted && <p className={estilos.nota}>No puedes cambiar tu propio cargo.</p>}
            {errores.cargo && <p className={estilos.error}>{errores.cargo}</p>}
          </fieldset>
        )}

        {conSede && (
          <CampoSeleccion
            etiqueta="Sede"
            valor={sede}
            onCambiar={(valor) => {
              setSede(valor);
              if (error?.errorDe("sede")) setError(null);
            }}
            opciones={opcionesSede}
            vacio="Elige la sede…"
            deshabilitado={esUsted || guardando}
            error={errores.sede}
            ayuda={
              esUsted
                ? "No puedes cambiar tu propia sede."
                : "Puede haber varios jefes en una misma sede. Cada jefe solo ve la información de su sede."
            }
          />
        )}

        {deClinica && opcionesClinica.length > 0 && (
          <CampoSeleccion
            etiqueta="Clínica"
            valor={clinica}
            onCambiar={(valor) => {
              setClinica(valor);
              if (error?.errorDe("clinica")) setError(null);
            }}
            opciones={opcionesClinica}
            vacio="Elige la clínica…"
            deshabilitado={guardando}
            error={errores.clinica}
          />
        )}

        {/* Desactivar es temporal (vacaciones, licencia): la cuenta sigue en la lista y se puede volver a activar */}
        {editando && !esUsted && (
          <label className={estilos.interruptor}>
            <span className={estilos.textoInterruptor}>
              Cuenta activa
              <small>
                {activa ? "Puede iniciar sesión en el panel." : "No podrá iniciar sesión hasta que la vuelvas a activar."}
              </small>
            </span>
            <input
              type="checkbox"
              role="switch"
              checked={activa}
              disabled={guardando}
              onChange={(evento) => setActiva(evento.target.checked)}
            />
          </label>
        )}

        <div className={estilos.acciones}>
          <Boton variante="discreto" onClick={onCerrar} deshabilitado={guardando}>
            Cancelar
          </Boton>
          <Boton tipo="submit" tamano="compacto" cargando={guardando}>
            {guardando ? "Guardando…" : editando ? "Guardar cambios" : "Registrar y enviar código"}
          </Boton>
        </div>
      </form>
    </Dialogo>
  );
}
