import { useState, type FormEvent } from "react";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { CampoTexto } from "@/componentes/ui/CampoTexto";
import { Dialogo } from "@/componentes/ui/Dialogo";
import { IconoCorreo } from "@/componentes/ui/Iconos";
import { CampoSeleccion } from "@/componentes/sedes/CamposSede";
import { CLINICAS_DISPONIBLES } from "@/constantes/personal";
import { NOMBRES_ROL, ROLES_CLINICA, TODOS_LOS_ROLES } from "@/constantes/roles";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { personalServicio } from "@/servicios/personalServicio";
import type { Rol } from "@/tipos/autenticacion";
import type { MiembroPersonal, PeticionEditarPersonal } from "@/tipos/personal";
import type { Sede } from "@/tipos/sedes";
import { codigoDe } from "@/utils/identificadores";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import { validarCorreo, validarDni, validarNombre } from "@/utils/validaciones";
import estilos from "./FormularioPersonal.module.css";

interface Props {
  /** Sin miembro: alta (HU-007). Con miembro: edición de datos, rol (HU-005) y si la cuenta está activa. */
  miembro?: MiembroPersonal;
  /** La cuenta con la sesión abierta: no puede cambiar su propio rol ni su sede, ni desactivarse. */
  esUsted?: boolean;
  /** Sedes activas para asignar a un administrador del gimnasio (HU-006). Vacío: aún no hay sedes. */
  sedes: readonly Sede[];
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

/**
 * Ventana para registrar o editar una cuenta del personal.
 * Al registrar, la cuenta queda pendiente y el back envía el código de activación al correo.
 * El correo no se edita: es con lo que la persona inicia sesión.
 */
export function FormularioPersonal({ miembro, esUsted = false, sedes, onActualizado, onGuardado, onCerrar }: Props) {
  const editando = miembro !== undefined;
  const [nombres, setNombres] = useState(miembro?.nombres ?? "");
  const [apellidos, setApellidos] = useState(miembro?.apellidos ?? "");
  const [dni, setDni] = useState(miembro?.dni ?? "");
  const [correo, setCorreo] = useState("");
  const [rol, setRol] = useState<Rol>(miembro?.rol ?? "administrador_gimnasio");
  const [activa, setActiva] = useState(miembro?.estado !== "inactivo");
  // Identificador de la sede elegida; vacío = sin elegir (o sin sede en una cuenta anterior a las sedes)
  const [sede, setSede] = useState(miembro?.sede?.identificador ?? "");
  const [intentado, setIntentado] = useState(false);
  const [guardando, setGuardando] = useState(false);
  const [error, setError] = useState<ErrorApi | null>(null);

  // Primero la validación del front; si pasa, el mensaje que haya devuelto el back para ese campo
  const errores = {
    nombres: (intentado ? validarNombre(nombres, "nombres") : undefined) ?? error?.errorDe("nombres"),
    apellidos: (intentado ? validarNombre(apellidos, "apellidos") : undefined) ?? error?.errorDe("apellidos"),
    dni: (intentado && (!editando || dni) ? validarDni(dni) : undefined) ?? error?.errorDe("dni"),
    correo: (intentado && !editando ? validarCorreoEmpresa(correo) : undefined) ?? error?.errorDe("correo"),
    rol: error?.errorDe("rol") ?? error?.errorDe("clinica_id"),
    sede: (intentado ? validarSede() : undefined) ?? error?.errorDe("sede"),
  };
  const conSede = rol === "administrador_gimnasio" && sedes.length > 0;
  const opcionesSede = sedes.map((opcion) => ({
    valor: opcion.identificador,
    texto: opcion.principal ? `${opcion.nombre} (principal · acceso total)` : opcion.nombre,
  }));

  /** La sede es obligatoria para un administrador del gimnasio cuando ya hay sedes (salvo que no la cambie). */
  function validarSede(): string | undefined {
    if (rol !== "administrador_gimnasio" || sedes.length === 0 || sede) return undefined;
    if (miembro && !miembro.sede && miembro.rol === rol) return undefined;
    return "Elige la sede de este administrador.";
  }

  function mismaSede(a: string, b: string | undefined): boolean {
    return (a ? codigoDe(a) : "") === (b ? codigoDe(b) : "");
  }
  const mostrarAlerta = error !== null && !ERRORES_DE_CAMPO.has(error.codigo);

  /** Al escribir en un campo se borra el error del back de ese campo. */
  function cambiar(setter: (valor: string) => void) {
    return (valor: string) => {
      setter(valor);
      if (error && ERRORES_DE_CAMPO.has(error.codigo)) setError(null);
    };
  }

  /** En la edición solo se envía lo que cambió. */
  function cambios(): PeticionEditarPersonal {
    if (!miembro) return {};
    const datos: PeticionEditarPersonal = {};
    if (nombres.trim() !== miembro.nombres) datos.nombres = nombres.trim();
    if (apellidos.trim() !== miembro.apellidos) datos.apellidos = apellidos.trim();
    if (dni.trim() !== miembro.dni) datos.dni = dni.trim();
    if (rol !== miembro.rol) datos.rol = rol;
    if (conSede && sede && !mismaSede(sede, miembro.sede?.identificador)) datos.sede = sede;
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
      validarSede();
    if (invalido) return;

    setGuardando(true);
    setError(null);
    try {
      if (miembro) {
        // Datos y rol primero; luego, si cambió, el estado. Sin cambios no hay nada que guardar.
        let actual = miembro;
        const datos = cambios();
        if (Object.keys(datos).length) {
          actual = await personalServicio.editar(miembro.identificador, datos);
          onActualizado(actual);
        }
        if (activa !== (miembro.estado !== "inactivo")) {
          actual = await personalServicio.cambiarEstado(miembro.identificador, activa);
          onActualizado(actual);
        }
        onGuardado(actual);
      } else {
        onGuardado(
          await personalServicio.crear({
            nombres: nombres.trim(),
            apellidos: apellidos.trim(),
            dni: dni.trim(),
            correo: correo.trim(),
            rol,
            ...(conSede ? { sede } : {}),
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
      titulo={editando ? "Editar personal" : "Agregar personal"}
      descripcion={
        editando
          ? "El nuevo rol rige desde su siguiente acción en el panel, sin que tenga que volver a iniciar sesión."
          : "Le enviaremos un código a su correo para que active su cuenta y cree su contraseña."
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
            onCambiar={cambiar(setNombres)}
            autoComplete="off"
            autoFocus
            error={errores.nombres}
          />
          <CampoTexto
            etiqueta="Apellidos"
            valor={apellidos}
            onCambiar={cambiar(setApellidos)}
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
            valor={correo}
            onCambiar={cambiar(setCorreo)}
            icono={<IconoCorreo />}
            autoComplete="off"
            error={errores.correo}
          />
        )}

        <fieldset className={estilos.roles} disabled={esUsted || guardando}>
          <legend className={estilos.leyenda}>Rol</legend>
          {TODOS_LOS_ROLES.map((opcion) => {
            const deClinica = ROLES_CLINICA.includes(opcion);
            const sinClinicas = deClinica && !CLINICAS_DISPONIBLES;
            return (
              <label
                key={opcion}
                className={`${estilos.rol} ${rol === opcion ? estilos.elegido : ""} ${sinClinicas ? estilos.bloqueado : ""}`}
              >
                <input
                  type="radio"
                  name="rol"
                  value={opcion}
                  checked={rol === opcion}
                  disabled={sinClinicas}
                  onChange={() => {
                    setRol(opcion);
                    if (error?.errorDe("rol") || error?.errorDe("clinica_id")) setError(null);
                  }}
                />
                <span className={estilos.textoRol}>
                  {NOMBRES_ROL[opcion]}
                  {sinClinicas && <small>Disponible cuando se active Clínicas</small>}
                </span>
              </label>
            );
          })}
          {esUsted && <p className={estilos.nota}>No puedes cambiar tu propio rol.</p>}
          {errores.rol && <p className={estilos.error}>{errores.rol}</p>}
        </fieldset>

        {conSede && (
          <CampoSeleccion
            etiqueta="Sede"
            valor={sede}
            onCambiar={(valor) => {
              setSede(valor);
              if (error?.errorDe("sede")) setError(null);
            }}
            opciones={opcionesSede}
            vacio={miembro && !miembro.sede ? "Sin sede (acceso total)" : "Elige la sede…"}
            deshabilitado={esUsted || guardando}
            error={errores.sede}
            ayuda={
              esUsted
                ? "No puedes cambiar tu propia sede."
                : "En la sede principal ve todo el panel; en otra sede, solo la información de esa sede."
            }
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
