import { useCallback, useState, type CSSProperties } from "react";
import { Outlet, useLocation, useNavigate } from "react-router-dom";
import fondo from "@/assets/imagenes/acceso/fondo-gimnasio.webp";
import socios from "@/assets/imagenes/acceso/socios-acceso.webp";
import { AvisoRayo } from "@/componentes/acceso/AvisoRayo";
import { LogoPikafit } from "@/componentes/acceso/LogoPikafit";
import { RUTAS } from "@/rutas/rutas";
import { AvisoAccesoContexto, type Aviso } from "./avisoAcceso";
import estilos from "./LayoutAcceso.module.css";

/**
 * Escena fija del acceso: gimnasio de fondo, línea amarilla, rayas y la foto de los socios. Solo cambia el contenido
 * del <Outlet/> (login, activación, recuperación…), que entra como página de libro. Ocupa justo el alto de la
 * pantalla: nunca hay scroll. El aviso "¡ACTIVA TU CUENTA!" se dibuja aquí, sobre la foto.
 */
export function LayoutAcceso() {
  const { pathname } = useLocation();
  const navegar = useNavigate();
  const [aviso, setAviso] = useState<{ aviso: Aviso; ruta: string } | null>(null);
  // Los pasos de la recuperación (y los de la activación) comparten un padre con datos: aquí se tratan como una sola
  // pantalla para no volver a montarlo y perder la autorización (FlujoRecuperacion anima cada paso por su cuenta)
  const flujo = [RUTAS.recuperar, RUTAS.activar].find((ruta) => pathname.startsWith(ruta));
  const clavePantalla = flujo ?? pathname;
  // El aviso es de la pantalla donde se pidió: al cambiar de pantalla ya no se muestra
  const avisoVisible = aviso?.ruta === pathname ? aviso.aviso : null;

  const mostrarAviso = useCallback((nuevo: Aviso) => setAviso({ aviso: nuevo, ruta: pathname }), [pathname]);
  const cerrarAviso = useCallback(() => setAviso(null), []);
  const activar = useCallback(
    (correo: string) => {
      setAviso(null);
      navegar(RUTAS.activar, { state: { correo } });
    },
    [navegar],
  );

  return (
    <AvisoAccesoContexto value={mostrarAviso}>
      <div className={estilos.escena}>
        <img className={`${estilos.fondo} anim-enfocar-foto`} src={fondo} alt="" decoding="async" />
        <div className={estilos.velo} aria-hidden="true" />

        <main className={estilos.contenido}>
          <section className={estilos.formulario}>
            <div className={estilos.marca}>
              <LogoPikafit />
              <p className={estilos.etiqueta}>Gimnasio</p>
            </div>

            {/* La key cambia con la ruta: React vuelve a montar el bloque y se repite la animación */}
            <div key={clavePantalla} className={`${estilos.pantalla} anim-pagina-entrar`}>
              <Outlet />
            </div>

            <p className={estilos.lema}>ENTRENA · RINDE · PERTENECE</p>
          </section>

          <div className={`${estilos.decoracion} ${avisoVisible ? estilos.conAviso : ""}`}>
            <span className={estilos.eje} aria-hidden="true">
              <span
                className={`${estilos.linea} anim-crecer-linea`}
                style={{ "--retraso": "200ms" } as CSSProperties}
              />
            </span>
            <span className={estilos.rayas} aria-hidden="true" />
            <img className={`${estilos.foto} anim-enfocar-foto`} src={socios} alt="" decoding="async" />

            {avisoVisible && (
              <div className={estilos.capaAviso}>
                <AvisoRayo aviso={avisoVisible} onActivar={activar} onCerrar={cerrarAviso} />
              </div>
            )}
          </div>
        </main>
      </div>
    </AvisoAccesoContexto>
  );
}
