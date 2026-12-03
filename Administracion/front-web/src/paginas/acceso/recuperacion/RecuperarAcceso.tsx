import { useState, type AnimationEvent, type FormEvent } from "react";
import { useNavigate } from "react-router-dom";
import { EnlaceVolver } from "@/componentes/acceso/EnlaceVolver";
import { TituloAcceso } from "@/componentes/acceso/TituloAcceso";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { CampoTexto } from "@/componentes/ui/CampoTexto";
import { IconoCorreo } from "@/componentes/ui/Iconos";
import { RUTAS } from "@/rutas/rutas";
import { autenticacionServicio } from "@/servicios/autenticacionServicio";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import { validarCorreo } from "@/utils/validaciones";
import estilos from "../Acceso.module.css";
import { useRecuperacion } from "./contextoRecuperacion";

/** Paso 1: pide el correo y solicita el código de 6 dígitos. */
export function RecuperarAcceso() {
  const { correo: correoAnterior, codigoEnviado } = useRecuperacion();
  const navegar = useNavigate();
  const [correo, setCorreo] = useState(correoAnterior);
  const [intentado, setIntentado] = useState(false);
  const [cargando, setCargando] = useState(false);
  const [error, setError] = useState<ErrorApi | null>(null);
  const [sacudir, setSacudir] = useState(false);

  // Mensaje rojo bajo el campo: aparece al pulsar el botón y desaparece cuando el correo es válido
  const errorCorreo = (intentado ? validarCorreo(correo) : undefined) ?? error?.errorDe("correo");

  async function enviar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (cargando) return;

    setIntentado(true);
    if (validarCorreo(correo)) {
      setError(null);
      setSacudir(true);
      return;
    }

    setCargando(true);
    setError(null);
    try {
      const limpio = correo.trim();
      const respuesta = await autenticacionServicio.solicitarCodigo({ correo: limpio });
      codigoEnviado(limpio, respuesta);
      navegar(RUTAS.verificarCodigo);
    } catch (e) {
      setError(ErrorApi.desde(e));
      setSacudir(true);
    } finally {
      setCargando(false);
    }
  }

  function terminarAnimacion(evento: AnimationEvent<HTMLFormElement>) {
    if (evento.target === evento.currentTarget) setSacudir(false);
  }

  const mostrarAlertaError = error !== null && error.codigo !== "DATOS_INVALIDOS";

  return (
    <form
      className={`${estilos.formulario} ${sacudir ? "anim-sacudir" : ""}`}
      onSubmit={enviar}
      onAnimationEnd={terminarAnimacion}
      noValidate
    >
      <TituloAcceso
        texto="Recuperar"
        resaltado="contraseña"
        descripcion="Ingresa tu correo electrónico y te enviaremos un código de 6 dígitos para restablecer tu contraseña."
      />

      {mostrarAlertaError && <Alerta>{mensajeParaMostrar(error)}</Alerta>}

      <CampoTexto
        etiqueta="Correo electrónico"
        tipo="email"
        maxLength={254}
        valor={correo}
        onCambiar={(valor) => {
          setCorreo(valor);
          if (error?.codigo === "DATOS_INVALIDOS") setError(null);
        }}
        icono={<IconoCorreo />}
        autoComplete="username"
        autoFocus
        error={errorCorreo}
      />

      <Boton tipo="submit" cargando={cargando}>
        {cargando ? "Enviando…" : "Enviar código"}
      </Boton>

      <EnlaceVolver />
    </form>
  );
}
