import { ROLES_CLINICA } from "@/constantes/roles";
import { useSesion } from "@/hooks/useSesion";
import { esGeneral, sedeDe } from "@/utils/alcance";
import { InicioClinica } from "./InicioClinica";
import { InicioGimnasio } from "./InicioGimnasio";
import estilos from "./Inicio.module.css";

/**
 * Inicio del panel: bienvenida y el resumen según el rol.
 * El resumen con datos del gimnasio solo lo carga el administrador del gimnasio; la clínica tiene su propia vista.
 */
export function Inicio() {
  const { administrador } = useSesion();
  if (!administrador) return null;
  const esClinica = ROLES_CLINICA.includes(administrador.rol);
  const sede = sedeDe(administrador);
  const lugar = esClinica ? "tu clínica" : !esGeneral(administrador) && sede ? `la sede ${sede.nombre}` : "tu gimnasio";

  return (
    <section className={estilos.pagina}>
      <header className={`${estilos.bienvenida} anim-entrar-arriba`}>
        <h1 className={estilos.titulo}>¡Bienvenido de vuelta!</h1>
        <p className={estilos.subtitulo}>
          Este es el pulso de {lugar} hoy.
        </p>
      </header>

      {esClinica ? <InicioClinica /> : <InicioGimnasio />}
    </section>
  );
}
