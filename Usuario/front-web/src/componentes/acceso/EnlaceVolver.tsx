import { Link } from "react-router-dom";
import { IconoFlechaAtras } from "@/componentes/ui/Iconos";
import { RUTAS } from "@/rutas/rutas";
import estilos from "./EnlaceVolver.module.css";

interface Props {
  a?: string;
  texto?: string;
}

/** "← Volver al inicio de sesión", al pie de las pantallas de recuperación. */
export function EnlaceVolver({ a = RUTAS.acceso, texto = "Volver al inicio de sesión" }: Props) {
  return (
    <Link className={estilos.enlace} to={a}>
      <IconoFlechaAtras />
      {texto}
    </Link>
  );
}
