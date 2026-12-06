import { useState, type AnimationEvent, type FormEvent } from "react";
import { Link, useNavigate } from "react-router-dom";
import { CasillasCodigo } from "@/componentes/acceso/CasillasCodigo";
import { EnlaceVolver } from "@/componentes/acceso/EnlaceVolver";
import { TituloAcceso } from "@/componentes/acceso/TituloAcceso";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { CampoTexto } from "@/componentes/ui/CampoTexto";
import { IconoCorreo, IconoInfo } from "@/componentes/ui/Iconos";
import { RUTAS } from "@/rutas/rutas";
import { autenticacionServicio } from "@/servicios/autenticacionServicio";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import { validarCodigo, validarCorreo } from "@/utils/validaciones";
import estilos from "../Acceso.module.css";
import { useRecuperacion } from "./contextoRecuperacion";

/** Errores del back que se muestran bajo los campos y no en la alerta. */
const ERRORES_DE_CAMPO = new Set(["CODIGO_INVALIDO_O_VENCIDO", "DATOS_INVALIDOS"]);

/**
 * Activación, paso 1: correo y el código del correo de bienvenida que llegó cuando el gimnasio lo inscribió.
 * Luego crea su contraseña y acepta los términos en NuevaContrasena.
 */
export function ActivarCuenta() {
  const { correo: correoAnterior, codigoVerificado } = useRecuperacion();
  const navegar = useNavigate();
  const [correo, setCorreo] = useState(correoAnterior);
  const [codigo, setCodigo] = useState("");
  const [intentado, setIntentado] = useState(false);
  const [cargando, setCargando] = useState(false);
  const [error, setError] = useState<ErrorApi | null>(null);
  const [sacudir, setSacudir] = useState(false);

  const errorCorreo = (intentado ? validarCorreo(correo) : undefined) ?? error?.errorDe("correo");
  const errorDelCodigo = error?.codigo === "CODIGO_INVALIDO_O_VENCIDO" ? error.message : error?.errorDe("codigo");
  const errorCodigo = (intentado ? validarCodigo(codigo) : undefined) ?? errorDelCodigo;
  const mostrarAlertaError = error !== null && !ERRORES_DE_CAMPO.has(error.codigo);

  async function verificar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (cargando) return;

    setIntentado(true);
    if (validarCorreo(correo) || validarCodigo(codigo)) {
      setError(null);
      setSacudir(true);
      return;
    }

    setCargando(true);
    setError(null);
    try {
      const limpio = correo.trim();
      const respuesta = await autenticacionServicio.verificarActivacion({ correo: limpio, codigo });
      codigoVerificado(limpio, respuesta.autorizacion);
      navegar(RUTAS.activarContrasena);
    } catch (e) {
      setError(ErrorApi.desde(e));
      setCodigo("");
      setIntentado(false); // Las casillas se vaciaron a propósito: se muestra el mensaje del back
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
      onSubmit={verificar}
      onAnimationEnd={terminarAnimacion}
      noValidate
    >
      <TituloAcceso
        texto="Activa tu"
        resaltado="cuenta"
        descripcion="Ingresa tu correo y el código de 6 dígitos que te enviamos cuando te inscribiste en el gimnasio. Luego crearás tu contraseña."
      />

      {mostrarAlertaError && <Alerta>{mensajeParaMostrar(error)}</Alerta>}

      <CampoTexto
        etiqueta="Correo electrónico"
        tipo="email"
        valor={correo}
        onCambiar={(valor) => {
          setCorreo(valor);
          if (error?.codigo === "DATOS_INVALIDOS") setError(null);
        }}
        icono={<IconoCorreo />}
        autoComplete="username"
        autoFocus={!correoAnterior}
        error={errorCorreo}
      />

      <CasillasCodigo
        valor={codigo}
        onCambiar={(valor) => {
          setCodigo(valor);
          if (error && ERRORES_DE_CAMPO.has(error.codigo)) setError(null);
        }}
        error={errorCodigo}
        deshabilitado={cargando}
        autoFocus={Boolean(correoAnterior)}
      />

      <Boton tipo="submit" cargando={cargando}>
        {cargando ? "Verificando…" : "Verificar código"}
      </Boton>

      <div className={estilos.ayuda}>
        <IconoInfo />
        <p>
          ¿No te llegó o ya venció? Revisa tu carpeta de spam o pide un código nuevo en la recepción de tu sede.
          Si ya activaste tu cuenta,{" "}
          <Link className={estilos.enlace} to={RUTAS.acceso}>
            inicia sesión
          </Link>
          .
        </p>
      </div>

      <EnlaceVolver />
    </form>
  );
}
