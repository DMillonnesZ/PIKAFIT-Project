import { useEffect, useState } from "react";
import { Outlet } from "react-router-dom";
import { BarraLateral } from "@/componentes/panel/BarraLateral";
import { CabeceraPanel } from "@/componentes/panel/CabeceraPanel";
import { menuParaRol } from "@/constantes/menu";
import { useSesion } from "@/hooks/useSesion";
import estilos from "./LayoutPanel.module.css";

// Se recuerda si el usuario dejó la barra oculta (solo comodidad: si el navegador no deja guardar, se abre)
const CLAVE_BARRA_OCULTA = "pikafit.barra_oculta";

function leerBarraOculta(): boolean {
  try {
    return localStorage.getItem(CLAVE_BARRA_OCULTA) === "1";
  } catch {
    return false;
  }
}

function guardarBarraOculta(oculta: boolean) {
  try {
    localStorage.setItem(CLAVE_BARRA_OCULTA, oculta ? "1" : "0");
  } catch {
    // sin almacenamiento disponible: la preferencia dura hasta recargar
  }
}

/** Marco del panel: barra lateral con las opciones del rol, cabecera (solo celular) y el contenido de cada pantalla. */
export function LayoutPanel() {
  const { administrador, cerrarSesion } = useSesion();
  const [barraOculta, setBarraOculta] = useState(leerBarraOculta);
  const [menuMovilAbierto, setMenuMovilAbierto] = useState(false);

  // Escape cierra el menú del celular
  useEffect(() => {
    if (!menuMovilAbierto) return;
    const alPresionar = (evento: KeyboardEvent) => {
      if (evento.key === "Escape") setMenuMovilAbierto(false);
    };
    window.addEventListener("keydown", alPresionar);
    return () => window.removeEventListener("keydown", alPresionar);
  }, [menuMovilAbierto]);

  if (!administrador) return null;

  function alternarBarra() {
    const nueva = !barraOculta;
    setBarraOculta(nueva);
    guardarBarraOculta(nueva);
  }

  return (
    <div className={estilos.panel}>
      <BarraLateral
        grupos={menuParaRol(administrador.rol)}
        oculta={barraOculta}
        abiertaMovil={menuMovilAbierto}
        onAlternar={alternarBarra}
        onCerrarMovil={() => setMenuMovilAbierto(false)}
        onCerrarSesion={() => void cerrarSesion()}
      />

      <div className={estilos.zona}>
        <CabeceraPanel
          menuAbierto={menuMovilAbierto}
          onAbrirMenu={() => setMenuMovilAbierto(true)}
        />
        <main className={estilos.contenido}>
          <Outlet />
        </main>
      </div>
    </div>
  );
}
