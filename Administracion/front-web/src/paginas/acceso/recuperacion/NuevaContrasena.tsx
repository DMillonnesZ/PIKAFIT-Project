import { useState, type AnimationEvent, type FormEvent } from "react";
import { Navigate, useNavigate } from "react-router-dom";
import { EnlaceVolver } from "@/componentes/acceso/EnlaceVolver";
import { TituloAcceso } from "@/componentes/acceso/TituloAcceso";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { CampoContrasena } from "@/componentes/ui/CampoContrasena";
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
    inicio: RUTAS.recuperar,
    fin: RUTAS.contrasenaActualizada,
  },
  activacion: {
    titulo: "Crea tu",
    descripcion: "Es la contraseña con la que entrarás al panel. Elige una segura y no la compartas.",
    boton: "Activar cuenta",
    inicio: RUTAS.activar,
    fin: RUTAS.cuentaActivada,
  },
} as const;

/** Paso 3: define la nueva contraseña (o la primera, al activar la cuenta) con la autorización del paso anterior. */
export function NuevaContrasena() {
  const { token, modo } = useRecuperacion();
  const textos = TEXTOS[modo];
  const navegar = useNavigate();
  const [nueva, setNueva] = useState("");
  const [confirmacion, setConfirmacion] = useState("");
  const [verNueva, setVerNueva] = useState(false);
  const [verConfirmacion, setVerConfirmacion] = useState(false);
  const [intentado, setIntentado] = useState(false);
  const [cargando, setCargando] = useState(false);
  const [error, setError] = useState<ErrorApi | null>(null);
  const [sacudir, setSacudir] = useState(false);

  // Sin autorización (recargó la página o entró directo): vuelve al paso 1
  if (!token) return <Navigate to={textos.inicio} replace />;

  // Mensajes rojos bajo cada campo. El back puede rechazar además una contraseña muy común
  // o parecida al correo: ese motivo aparece en el mismo lugar
  const erroresDelBack = error?.errores.nueva_contrasena?.join(" ");
  const errorNueva = (intentado ? validarNuevaContrasena(nueva) : undefined) ?? erroresDelBack;
  const errorConfirmacion = intentado ? validarConfirmacion(confirmacion, nueva) : undefined;
  const mostrarAlertaError = error !== null && !erroresDelBack;

  async function guardar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (cargando || !token) return;

    setIntentado(true);
    if (validarNuevaContrasena(nueva) || validarConfirmacion(confirmacion, nueva)) {
      setError(null);
      setSacudir(true);
      return;
    }

    setCargando(true);
    setError(null);
    try {
      await autenticacionServicio.restablecerContrasena({
        token_restablecimiento: token,
        nueva_contrasena: nueva,
      });
      navegar(textos.fin, { replace: true });
    } catch (e) {
      const fallo = ErrorApi.desde(e);
      if (fallo.codigo === "RESTABLECIMIENTO_INVALIDO_O_VENCIDO") {
        navegar(RUTAS.autorizacionVencida, { replace: true });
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
      <TituloAcceso
        texto={textos.titulo}
        resaltado="contraseña"
        descripcion={textos.descripcion}
      />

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

      <Boton tipo="submit" cargando={cargando}>
        {cargando ? "Guardando…" : textos.boton}
      </Boton>

      <EnlaceVolver />
    </form>
  );
}
