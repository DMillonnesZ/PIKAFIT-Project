import { useNavigate } from "react-router-dom";
import { EnlaceVolver } from "@/componentes/acceso/EnlaceVolver";
import { TituloAcceso } from "@/componentes/acceso/TituloAcceso";
import { Boton } from "@/componentes/ui/Boton";
import { RUTAS } from "@/rutas/rutas";
import estilos from "../Acceso.module.css";

/** La autorización del paso 3 venció o ya se usó: hay que pedir un código nuevo. */
export function AutorizacionVencida() {
  const navegar = useNavigate();

  return (
    <div className={estilos.formulario} role="alert">
      <TituloAcceso
        texto="Autorización"
        resaltado="vencida"
        descripcion="Pasó demasiado tiempo desde que verificaste el código o ya se usó para cambiar la contraseña. Pide un código nuevo para continuar."
      />
      <Boton onClick={() => navegar(RUTAS.recuperar)}>Pedir un código nuevo</Boton>
      <EnlaceVolver />
    </div>
  );
}
