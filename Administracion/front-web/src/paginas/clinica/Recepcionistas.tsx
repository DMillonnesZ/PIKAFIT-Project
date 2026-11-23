import { GRUPOS_RECEPCION } from "@/constantes/personal";
import { PaginaPersonal, type ConfigPersonal } from "@/paginas/personal/Personal";
import { recepcionistasServicio } from "@/servicios/recepcionistasServicio";

const RECEPCIONISTAS: ConfigPersonal = {
  titulo: "Recepcionistas",
  subtitulo: "Las cuentas que generan el QR de atención en tu clínica.",
  buscador: "Buscar por nombre, correo o DNI…",
  agregar: "Agregar recepcionista",
  cargando: "Cargando los recepcionistas…",
  grupos: GRUPOS_RECEPCION,
  servicio: recepcionistasServicio,
  rolFijo: "recepcionista_clinica",
};

/** Recepcionistas de la clínica (solo su administrador): alta, edición, activación, código y eliminación. */
export function Recepcionistas() {
  return <PaginaPersonal config={RECEPCIONISTAS} />;
}
