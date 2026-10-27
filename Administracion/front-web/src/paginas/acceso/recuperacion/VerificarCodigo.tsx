import { useState, type AnimationEvent, type FormEvent } from "react";
import { Navigate, useNavigate } from "react-router-dom";
import { CasillasCodigo } from "@/componentes/acceso/CasillasCodigo";
import { EnlaceVolver } from "@/componentes/acceso/EnlaceVolver";
import { TituloAcceso } from "@/componentes/acceso/TituloAcceso";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { IconoInfo } from "@/componentes/ui/Iconos";
import { useCuentaRegresiva } from "@/hooks/useCuentaRegresiva";
import { RUTAS } from "@/rutas/rutas";
import { autenticacionServicio } from "@/servicios/autenticacionServicio";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import { formatearCuenta } from "@/utils/tiempo";
import { validarCodigo } from "@/utils/validaciones";
import estilos from "../Acceso.module.css";
import { useRecuperacion } from "./contextoRecuperacion";

/** Errores del back que se muestran bajo las casillas y no en la alerta. */
const ERRORES_DEL_CODIGO = new Set(["CODIGO_INVALIDO_O_VENCIDO", "DATOS_INVALIDOS"]);

/** Paso 2: valida el código de 6 dígitos y permite reenviarlo pasados 60 segundos. */
export function VerificarCodigo() {
  const { correo, vigenciaMinutos, reenvioDisponibleEn, codigoEnviado, codigoVerificado } = useRecuperacion();
  const navegar = useNavigate();
  const segundosParaReenviar = useCuentaRegresiva(reenvioDisponibleEn);
  const [codigo, setCodigo] = useState("");
  const [intentado, setIntentado] = useState(false);
  const [cargando, setCargando] = useState(false);
  const [reenviando, setReenviando] = useState(false);
  const [error, setError] = useState<ErrorApi | null>(null);
  const [reenviado, setReenviado] = useState(false);
  const [sacudir, setSacudir] = useState(false);

  // Sin correo (por ejemplo, al recargar la página) no hay código que verificar: vuelve al paso 1
  if (!correo) return <Navigate to={RUTAS.recuperar} replace />;

  // Mensaje rojo bajo las casillas: el de la validación local o el del back (código incorrecto o vencido)
  const errorDelBack =
    error?.codigo === "CODIGO_INVALIDO_O_VENCIDO" ? error.message : error?.errorDe("codigo");
  const errorCodigo = (intentado ? validarCodigo(codigo) : undefined) ?? errorDelBack;
  const mostrarAlertaError = error !== null && !ERRORES_DEL_CODIGO.has(error.codigo);

  async function verificar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (cargando) return;

    setIntentado(true);
    setReenviado(false);
    if (validarCodigo(codigo)) {
      setError(null);
      setSacudir(true);
      return;
    }

    setCargando(true);
    setError(null);
    try {
      const respuesta = await autenticacionServicio.verificarCodigo({ correo, codigo });
      codigoVerificado(respuesta);
      navegar(RUTAS.nuevaContrasena);
    } catch (e) {
      setError(ErrorApi.desde(e));
      setCodigo("");
      setIntentado(false); // Las casillas se vaciaron a propósito: se muestra el mensaje del back
      setSacudir(true);
    } finally {
      setCargando(false);
    }
  }

  async function reenviar() {
    if (reenviando || segundosParaReenviar > 0) return;
    setReenviando(true);
    setError(null);
    setIntentado(false);
    setReenviado(false);
    try {
      const respuesta = await autenticacionServicio.solicitarCodigo({ correo });
      codigoEnviado(correo, respuesta);
      setCodigo("");
      setReenviado(true);
    } catch (e) {
      setError(ErrorApi.desde(e));
    } finally {
      setReenviando(false);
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
        texto="Ingresa el"
        resaltado="código"
        descripcion={
          <>
            Si <strong>{correo}</strong> pertenece a una cuenta activa, te enviamos un código de 6 dígitos.
            Vence en {vigenciaMinutos} minutos.
          </>
        }
      />

      {reenviado && <Alerta tipo="exito">Te enviamos un código nuevo. El anterior ya no sirve.</Alerta>}
      {mostrarAlertaError && <Alerta>{mensajeParaMostrar(error)}</Alerta>}

      <CasillasCodigo
        valor={codigo}
        onCambiar={(valor) => {
          setCodigo(valor);
          // Al escribir un código nuevo, el error del código anterior desaparece
          if (error && ERRORES_DEL_CODIGO.has(error.codigo)) setError(null);
        }}
        error={errorCodigo}
        deshabilitado={cargando}
        autoFocus
      />

      <Boton tipo="submit" cargando={cargando}>
        {cargando ? "Verificando…" : "Verificar código"}
      </Boton>

      <div className={estilos.ayuda}>
        <IconoInfo />
        <div>
          <p>¿No te llegó? Revisa tu carpeta de spam.</p>
          <div className={estilos.acciones}>
            <Boton
              variante="enlace"
              onClick={reenviar}
              cargando={reenviando}
              deshabilitado={segundosParaReenviar > 0}
            >
              {segundosParaReenviar > 0
                ? `Reenviar código en ${formatearCuenta(segundosParaReenviar)}`
                : "Reenviar código"}
            </Boton>
            <Boton variante="discreto" onClick={() => navegar(RUTAS.recuperar)}>
              Usar otro correo
            </Boton>
          </div>
        </div>
      </div>

      <EnlaceVolver />
    </form>
  );
}
