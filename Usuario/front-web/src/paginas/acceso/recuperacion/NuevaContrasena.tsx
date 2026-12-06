import { useState, type AnimationEvent, type FormEvent } from "react";
import { Navigate, useNavigate } from "react-router-dom";
import { EnlaceVolver } from "@/componentes/acceso/EnlaceVolver";
import { TituloAcceso } from "@/componentes/acceso/TituloAcceso";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { CampoContrasena } from "@/componentes/ui/CampoContrasena";
import { Casilla } from "@/componentes/ui/Casilla";
import { useSesion } from "@/hooks/useSesion";
import { RUTAS } from "@/rutas/rutas";
import { autenticacionServicio } from "@/servicios/autenticacionServicio";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import { validarConfirmacion, validarNuevaContrasena } from "@/utils/validaciones";
import estilos from "../Acceso.module.css";
import { useRecuperacion } from "./contextoRecuperacion";

const TEXTOS = {
  recuperacion: {
    titulo: "Ingresa tu nueva",
    descripcion: "Elige una contraseña segura. Al guardarla se cerrarán las sesiones abiertas en otros dispositivos.",
    boton: "Actualizar contraseña",
    cargando: "Guardando…",
    inicio: RUTAS.recuperar,
    vencida: RUTAS.autorizacionVencida,
  },
  activacion: {
    titulo: "Crea tu",
    descripcion: "Es la contraseña con la que entrarás a tu espacio en PikaFit. Elige una segura y no la compartas.",
    boton: "Activar y entrar",
    cargando: "Activando…",
    inicio: RUTAS.activar,
    vencida: RUTAS.activacionVencida,
  },
} as const;

/**
 * Último paso: la nueva contraseña (recuperación) o la primera, con los términos (activación). La activación abre
 * la sesión al terminar; la recuperación lleva a "¡Listo!" para iniciar sesión.
 */
export function NuevaContrasena() {
  const { autorizacion, modo } = useRecuperacion();
  const { sesionAbierta } = useSesion();
  const textos = TEXTOS[modo];
  const activacion = modo === "activacion";
  const navegar = useNavigate();
  const [nueva, setNueva] = useState("");
  const [confirmacion, setConfirmacion] = useState("");
  const [verNueva, setVerNueva] = useState(false);
  const [verConfirmacion, setVerConfirmacion] = useState(false);
  const [aceptaTerminos, setAceptaTerminos] = useState(false);
  const [intentado, setIntentado] = useState(false);
  const [cargando, setCargando] = useState(false);
  const [error, setError] = useState<ErrorApi | null>(null);
  const [sacudir, setSacudir] = useState(false);

  // Sin autorización (recargó la página o entró directo): vuelve al primer paso
  if (!autorizacion) return <Navigate to={textos.inicio} replace />;

  // Mensajes rojos bajo cada campo. El back puede rechazar además una contraseña muy común
  // o parecida a tus datos: ese motivo aparece en el mismo lugar
  const erroresDelBack = error?.errores.contrasena?.join(" ");
  const errorNueva = (intentado ? validarNuevaContrasena(nueva) : undefined) ?? erroresDelBack;
  const errorConfirmacion = intentado ? validarConfirmacion(confirmacion, nueva) : undefined;
  const errorTerminos =
    (intentado && activacion && !aceptaTerminos ? "Debes aceptar los términos y condiciones para continuar." : undefined) ??
    error?.errorDe("acepta_terminos");
  const mostrarAlertaError = error !== null && error.codigo !== "DATOS_INVALIDOS";

  async function guardar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (cargando || !autorizacion) return;

    setIntentado(true);
    if (validarNuevaContrasena(nueva) || validarConfirmacion(confirmacion, nueva) || (activacion && !aceptaTerminos)) {
      setError(null);
      setSacudir(true);
      return;
    }

    setCargando(true);
    setError(null);
    try {
      if (activacion) {
        // La activación abre la sesión: al conectarse, RutaPublica lleva al espacio del socio
        sesionAbierta(
          await autenticacionServicio.activar({ autorizacion, contrasena: nueva, acepta_terminos: aceptaTerminos }),
        );
      } else {
        await autenticacionServicio.cambiarContrasena({ autorizacion, contrasena: nueva });
        navegar(RUTAS.contrasenaActualizada, { replace: true });
      }
    } catch (e) {
      const fallo = ErrorApi.desde(e);
      // La autorización venció, ya se usó o el código cambió: hay que volver a ingresar el código
      if (fallo.errorDe("autorizacion") || fallo.codigo === "CODIGO_VENCIDO") {
        navegar(textos.vencida, { replace: true });
        return;
      }
      setError(fallo);
      setSacudir(true);
    } finally {
      setCargando(false);
    }
  }

  function terminarAnimacion(evento: AnimationEvent<HTMLFormElement>) {
    if (evento.target === evento.currentTarget) setSacudir(false);
  }

  return (
    <form
      className={`${estilos.formulario} ${sacudir ? "anim-sacudir" : ""}`}
      onSubmit={guardar}
      onAnimationEnd={terminarAnimacion}
      noValidate
    >
      <TituloAcceso texto={textos.titulo} resaltado="contraseña" descripcion={textos.descripcion} />

      {mostrarAlertaError && <Alerta>{mensajeParaMostrar(error)}</Alerta>}

      <CampoContrasena
        etiqueta="Nueva contraseña"
        pista="Mínimo 8 caracteres, no solo números"
        valor={nueva}
        onCambiar={(valor) => {
          setNueva(valor);
          if (erroresDelBack) setError(null);
        }}
        visible={verNueva}
        onAlternarVisible={() => setVerNueva((v) => !v)}
        autoComplete="new-password"
        autoFocus
        error={errorNueva}
      />

      <CampoContrasena
        etiqueta="Confirmar contraseña"
        pista="Vuelve a escribir la contraseña"
        valor={confirmacion}
        onCambiar={setConfirmacion}
        visible={verConfirmacion}
        onAlternarVisible={() => setVerConfirmacion((v) => !v)}
        autoComplete="new-password"
        error={errorConfirmacion}
      />

      {activacion && (
        <Casilla
          marcada={aceptaTerminos}
          onCambiar={(marcada) => {
            setAceptaTerminos(marcada);
            if (error?.errorDe("acepta_terminos")) setError(null);
          }}
          error={errorTerminos}
        >
          Acepto los términos y condiciones y autorizo el uso de mis datos de salud para mi atención en las clínicas
          afiliadas.
        </Casilla>
      )}

      <Boton tipo="submit" cargando={cargando}>
        {cargando ? textos.cargando : textos.boton}
      </Boton>

      <EnlaceVolver />
    </form>
  );
}
