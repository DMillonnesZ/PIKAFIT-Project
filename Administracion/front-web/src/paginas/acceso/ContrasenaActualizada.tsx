import { useNavigate } from "react-router-dom";
import { TituloAcceso } from "@/componentes/acceso/TituloAcceso";
import { Boton } from "@/componentes/ui/Boton";
import { RUTAS } from "@/rutas/rutas";
import estilos from "./Acceso.module.css";

const DESCRIPCIONES = {
  recuperacion:
    "Tu contraseña se actualizó. Por seguridad, cerramos las sesiones abiertas en otros dispositivos. Ya puedes iniciar sesión.",
  activacion: "Tu cuenta quedó activada. Ya puedes iniciar sesión con tu correo y la contraseña que creaste.",
};

/** Fin de la recuperación o de la activación: confirma con un check que se dibuja. */
export function ContrasenaActualizada({ modo = "recuperacion" }: { modo?: keyof typeof DESCRIPCIONES }) {
  const navegar = useNavigate();

  return (
    <div className={`${estilos.formulario} ${estilos.centrado}`} role="status">
      <svg className={estilos.check} viewBox="0 0 52 52" aria-hidden="true">
        <circle className={estilos.checkCirculo} cx="26" cy="26" r="24" />
        <path className={estilos.checkMarca} d="M15 27l7 7 15-15" />
      </svg>
      <TituloAcceso
        centrado
        resaltado="¡Listo!"
        descripcion={DESCRIPCIONES[modo]}
      />
      <Boton onClick={() => navegar(RUTAS.acceso, { replace: true })}>Iniciar sesión</Boton>
    </div>
  );
}
