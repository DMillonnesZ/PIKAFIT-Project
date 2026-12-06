import { useState, type AnimationEvent, type FormEvent } from "react";
import { Link } from "react-router-dom";
import { TituloAcceso } from "@/componentes/acceso/TituloAcceso";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { CampoContrasena } from "@/componentes/ui/CampoContrasena";
import { CampoTexto } from "@/componentes/ui/CampoTexto";
import { IconoCorreo } from "@/componentes/ui/Iconos";
import { useSesion } from "@/hooks/useSesion";
import { RUTAS } from "@/rutas/rutas";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import { validarContrasena, validarCorreo } from "@/utils/validaciones";
import estilos from "./Acceso.module.css";

/** A partir de este número de intentos fallidos se sugiere restablecer la contraseña. */
const INTENTOS_PARA_SUGERIR = 3;

/**
 * Contenedor (padre) del login: guarda los datos, la carga y el error,
 * llama a la sesión y pasa todo por props a los componentes hijos.
 */
export function IniciarSesion() {
  const { iniciarSesion, sesionVencida } = useSesion();
  const [correo, setCorreo] = useState("");
  const [contrasena, setContrasena] = useState("");
  const [verContrasena, setVerContrasena] = useState(false);
  const [intentado, setIntentado] = useState(false);
  const [cargando, setCargando] = useState(false);
  const [error, setError] = useState<ErrorApi | null>(null);
  const [intentosFallidos, setIntentosFallidos] = useState(0);
  const [sacudir, setSacudir] = useState(false);

  // Mensajes rojos bajo cada campo: aparecen al pulsar el botón y desaparecen cuando el campo es válido
  const errorCorreo = (intentado ? validarCorreo(correo) : undefined) ?? error?.errorDe("correo");
  const errorContrasena = (intentado ? validarContrasena(contrasena) : undefined) ?? error?.errorDe("contrasena");

  async function enviar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (cargando) return;

    setIntentado(true);
    if (validarCorreo(correo) || validarContrasena(contrasena)) {
      setError(null);
      setSacudir(true);
      return;
    }

    setCargando(true);
    setError(null);
    try {
      await iniciarSesion({ correo: correo.trim(), contrasena });
      // Al conectarse, RutaPublica lleva al panel por sí sola
    } catch (e) {
      const fallo = ErrorApi.desde(e);
      setError(fallo);
      setContrasena("");
      setIntentado(false); // La contraseña se vació a propósito: no se marca como faltante
      setSacudir(true);
      if (fallo.codigo === "CREDENCIALES_INVALIDAS") {
        setIntentosFallidos((n) => n + 1);
      }
    } finally {
      setCargando(false);
    }
  }

  // Al corregir un campo, el error del back sobre ese campo deja de tener sentido
  function limpiarErrorDeCampo() {
    if (error?.codigo === "DATOS_INVALIDOS") setError(null);
  }

  // Solo la animación del propio formulario apaga el temblor (no las de sus hijos)
  function terminarAnimacion(evento: AnimationEvent<HTMLFormElement>) {
    if (evento.target === evento.currentTarget) setSacudir(false);
  }

  // Los errores de validación van bajo cada campo; los demás (credenciales, cuenta inactiva…) en la alerta
  const mostrarAlertaError = error !== null && error.codigo !== "DATOS_INVALIDOS";
  // Tras varios fallos (o con el correo bloqueado) se ofrece restablecer la contraseña
  const sugerirRestablecer =
    intentosFallidos >= INTENTOS_PARA_SUGERIR || error?.codigo === "INTENTOS_AGOTADOS";

  return (
    <form
      className={`${estilos.formulario} ${sacudir ? "anim-sacudir" : ""}`}
      onSubmit={enviar}
      onAnimationEnd={terminarAnimacion}
      noValidate
    >
      <TituloAcceso texto="Inicia" resaltado="sesión" descripcion="Accede a tu cuenta para continuar." />

      {sesionVencida && !error && <Alerta tipo="aviso">Tu sesión venció. Inicia sesión de nuevo.</Alerta>}
      {mostrarAlertaError && (
        <Alerta>
          <span>{mensajeParaMostrar(error)}</span>
          {sugerirRestablecer && (
            <Link className={estilos.enlace} to={RUTAS.recuperar}>
              ¿Varios intentos? Restablece tu contraseña
            </Link>
          )}
        </Alerta>
      )}

      <CampoTexto
        etiqueta="Correo electrónico"
        tipo="email"
        maxLength={254}
        valor={correo}
        onCambiar={(valor) => {
          setCorreo(valor);
          limpiarErrorDeCampo();
        }}
        icono={<IconoCorreo />}
        autoComplete="username"
        error={errorCorreo}
      />

      <div className={estilos.grupoContrasena}>
        <CampoContrasena
          etiqueta="Contraseña"
          valor={contrasena}
          onCambiar={(valor) => {
            setContrasena(valor);
            limpiarErrorDeCampo();
          }}
          visible={verContrasena}
          onAlternarVisible={() => setVerContrasena((v) => !v)}
          autoComplete="current-password"
          error={errorContrasena}
        />
        <Link className={`${estilos.enlace} ${estilos.derecha}`} to={RUTAS.recuperar}>
          ¿Olvidaste tu contraseña?
        </Link>
      </div>

      <Boton tipo="submit" cargando={cargando}>
        {cargando ? "Verificando…" : "Iniciar sesión"}
      </Boton>

      <p className={estilos.pie}>
        ¿Primera vez en el panel?{" "}
        <Link className={estilos.enlace} to={RUTAS.activar}>
          Activar mi cuenta
        </Link>
      </p>
    </form>
  );
}
