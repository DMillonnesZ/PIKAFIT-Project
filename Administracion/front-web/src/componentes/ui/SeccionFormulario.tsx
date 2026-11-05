import type { ReactNode } from "react";
import estilos from "./SeccionFormulario.module.css";

/** Sección numerada de un formulario largo (registro de sedes y clínicas). */
export function Seccion({ numero, titulo, children }: { numero: number; titulo: string; children: ReactNode }) {
  return (
    <section className={estilos.seccion}>
      <h3 className={estilos.tituloSeccion}>
        <span className={estilos.numero}>{numero}</span>
        {titulo}
      </h3>
      {children}
    </section>
  );
}
