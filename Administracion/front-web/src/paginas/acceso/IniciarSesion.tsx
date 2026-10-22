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
  const [cargando, setCargando] = useState(false);
  const [error, setError] = useState<ErrorApi | null>(null);
  const [aviso, setAviso] = useState("");
  const [intentosFallidos, setIntentosFallidos] = useState(0);
  const [sacudir, setSacudir] = useState(false);

  async function enviar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (cargando) return;

    if (!correo.trim() || !contrasena) {
      setError(null);
      setAviso("Ingresa tu correo y tu contraseña para continuar.");
      setSacudir(true);
      return;
    }

    setCargando(true);
    setError(null);
    setAviso("");
    try {
      await iniciarSesion({ correo: correo.trim(), contrasena });
      // Al conectarse, RutaPublica lleva al panel por sí sola
    } catch (e) {
      const fallo = ErrorApi.desde(e);
      setError(fallo);
      setContrasena("");
      setSacudir(true);
      if (fallo.codigo === "CREDENCIALES_INVALIDAS") {
        setIntentosFallidos((n) => n + 1);
      }
    } finally {
      setCargando(false);
    }
  }

  function cambiarCorreo(valor: string) {
    setCorreo(valor);
    setAviso("");
  }

  function cambiarContrasena(valor: string) {
    setContrasena(valor);
    setAviso("");
  }

  // Solo la animación del propio formulario apaga el temblor (no las de sus hijos)
  function terminarAnimacion(evento: AnimationEvent<HTMLFormElement>) {
    if (evento.target === evento.currentTarget) setSacudir(false);
  }

  // Los errores de validación se muestran debajo de cada campo, no arriba
  const mostrarAlertaError = error !== null && error.codigo !== "DATOS_INVALIDOS";

  return (
    <form
      className={`${estilos.formulario} ${sacudir ? "anim-sacudir" : ""}`}
      onSubmit={enviar}
      onAnimationEnd={terminarAnimacion}
      noValidate
    >
      <TituloAcceso texto="Inicia" resaltado="sesión" descripcion="Accede a tu cuenta para continuar." />

      {sesionVencida && !error && <Alerta tipo="aviso">Tu sesión venció. Inicia sesión de nuevo.</Alerta>}
      {aviso && <Alerta tipo="aviso">{aviso}</Alerta>}
      {mostrarAlertaError && (
        <Alerta>
          <span>{error.message}</span>
          {intentosFallidos >= INTENTOS_PARA_SUGERIR && (
            <Link className={estilos.enlace} to={RUTAS.recuperar}>
              ¿Varios intentos? Restablece tu contraseña
            </Link>
          )}
        </Alerta>
      )}

      <CampoTexto
        etiqueta="Correo electrónico"
        tipo="email"
        valor={correo}
        onCambiar={cambiarCorreo}
        icono={<IconoCorreo />}
        autoComplete="username"
        error={error?.errorDe("correo")}
      />

      <div className={estilos.grupoContrasena}>
        <CampoContrasena
          etiqueta="Contraseña"
          valor={contrasena}
          onCambiar={cambiarContrasena}
          visible={verContrasena}
          onAlternarVisible={() => setVerContrasena((v) => !v)}
          autoComplete="current-password"
          error={error?.errorDe("contrasena")}
        />
        <Link className={`${estilos.enlace} ${estilos.derecha}`} to={RUTAS.recuperar}>
          ¿Olvidaste tu contraseña?
        </Link>
      </div>

      <Boton tipo="submit" cargando={cargando}>
        {cargando ? "Verificando…" : "Iniciar sesión"}
      </Boton>
    </form>
  );
}