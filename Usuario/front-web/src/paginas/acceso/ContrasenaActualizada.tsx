import { useNavigate } from "react-router-dom";
import { TituloAcceso } from "@/componentes/acceso/TituloAcceso";
import { Boton } from "@/componentes/ui/Boton";
import { RUTAS } from "@/rutas/rutas";
import estilos from "./Acceso.module.css";

/** Fin de la recuperación: confirma con un check que se dibuja (la activación entra directo a su espacio). */
export function ContrasenaActualizada() {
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
        descripcion="Tu contraseña se actualizó. Por seguridad, cerramos las sesiones abiertas en otros dispositivos. Ya puedes iniciar sesión."
      />
      <Boton onClick={() => navegar(RUTAS.acceso, { replace: true })}>Iniciar sesión</Boton>
    </div>
  );
}
