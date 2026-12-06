import type { CSSProperties } from "react";
import { Outlet, useLocation } from "react-router-dom";
import atleta from "@/assets/imagenes/acceso/atleta-acceso.webp";
import fondo from "@/assets/imagenes/acceso/fondo-gimnasio.webp";
import { LogoPikafit } from "@/componentes/acceso/LogoPikafit";
import { RUTAS } from "@/rutas/rutas";
import estilos from "./LayoutAcceso.module.css";

/**
 * Escena fija del acceso: gimnasio de fondo, línea amarilla y atleta.
 * Solo cambia el contenido del <Outlet/> (login, recuperación…), que entra como página de libro.
 */
export function LayoutAcceso() {
  const { pathname } = useLocation();
  // Los pasos de la recuperación (y los de la activación) comparten un padre con datos: aquí se tratan como una sola
  // pantalla para no volver a montarlo y perder la autorización (FlujoRecuperacion anima cada paso por su cuenta)
  const flujo = [RUTAS.recuperar, RUTAS.activar].find((ruta) => pathname.startsWith(ruta));
  const clavePantalla = flujo ?? pathname;

  return (
    <div className={estilos.escena}>
      <img className={`${estilos.fondo} anim-enfocar-foto`} src={fondo} alt="" decoding="async" />
      <div className={estilos.velo} aria-hidden="true" />

      <main className={estilos.contenido}>
        <section className={estilos.formulario}>
          <div className={estilos.marca}>
            <LogoPikafit />
            <p className={estilos.etiqueta}>Portal del equipo</p>
          </div>

          {/* La key cambia con la ruta: React vuelve a montar el bloque y se repite la animación */}
          <div key={clavePantalla} className="anim-pagina-entrar">
            <Outlet />
          </div>

          <p className={estilos.lema}>ENTRENAR · RENDIR · CRECER</p>
        </section>

        <div className={estilos.decoracion} aria-hidden="true">
          <span className={estilos.eje}>
            <span
              className={`${estilos.linea} anim-crecer-linea`}
              style={{ "--retraso": "200ms" } as CSSProperties}
            />
          </span>
          <span className={estilos.rayas} />
          <img className={`${estilos.atleta} anim-enfocar-foto`} src={atleta} alt="" decoding="async" />
        </div>
      </main>
    </div>
  );
}