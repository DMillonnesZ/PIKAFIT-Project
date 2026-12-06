import { useNavigate } from "react-router-dom";
import { EnlaceVolver } from "@/componentes/acceso/EnlaceVolver";
import { TituloAcceso } from "@/componentes/acceso/TituloAcceso";
import { Boton } from "@/componentes/ui/Boton";
import { RUTAS } from "@/rutas/rutas";
import estilos from "../Acceso.module.css";
import { useRecuperacion } from "./contextoRecuperacion";

const TEXTOS = {
  recuperacion: {
    descripcion:
      "Pasó demasiado tiempo desde que verificaste el código o ya se usó para cambiar la contraseña. Pide un código nuevo para continuar.",
    boton: "Pedir un código nuevo",
    destino: RUTAS.recuperar,
  },
  activacion: {
    descripcion:
      "Pasó demasiado tiempo desde que verificaste el código o tu cuenta ya está activada. Vuelve a ingresar el código o inicia sesión.",
    boton: "Ingresar el código de nuevo",
    destino: RUTAS.activar,
  },
} as const;

/** La autorización del último paso venció o ya se usó: hay que volver a ingresar el código. */
export function AutorizacionVencida() {
  const { modo, correo } = useRecuperacion();
  const textos = TEXTOS[modo];
  const navegar = useNavigate();

  return (
    <div className={estilos.formulario} role="alert">
      <TituloAcceso texto="Autorización" resaltado="vencida" descripcion={textos.descripcion} />
      <Boton onClick={() => navegar(textos.destino, { state: { correo } })}>{textos.boton}</Boton>
      <EnlaceVolver />
    </div>
  );
}
