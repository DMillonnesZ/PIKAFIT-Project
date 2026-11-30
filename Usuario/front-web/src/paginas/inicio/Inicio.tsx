import { useState } from "react";
import fondo from "@/assets/imagenes/acceso/fondo-gimnasio.webp";
import { LogoPikafit } from "@/componentes/acceso/LogoPikafit";
import { Boton } from "@/componentes/ui/Boton";
import { useSesion } from "@/hooks/useSesion";
import estilos from "./Inicio.module.css";

/** Espacio del socio. Por ahora da la bienvenida; aquí irán su membresía, su pase QR y sus asistencias. */
export function Inicio() {
  const { socio, cerrarSesion } = useSesion();
  const [saliendo, setSaliendo] = useState(false);
  const nombre = socio?.nombres.split(" ")[0] ?? "";

  async function salir() {
    setSaliendo(true);
    await cerrarSesion();
  }

  return (
    <div className={estilos.escena}>
      <img className={estilos.fondo} src={fondo} alt="" decoding="async" />
      <main className={`${estilos.tarjeta} anim-pagina-entrar`}>
        <LogoPikafit animado={false} />
        <h1 className={estilos.titulo}>
          Hola, <span>{nombre}</span>
        </h1>
        <p className={estilos.texto}>
          Bienvenido a tu espacio en PikaFit. Muy pronto aquí verás tu membresía, tu pase QR, tus asistencias y tus
          beneficios en las clínicas afiliadas.
        </p>
        <Boton variante="discreto" onClick={salir} cargando={saliendo}>
          Cerrar sesión
        </Boton>
      </main>
    </div>
  );
}
