import type { Departamento } from "@/tipos/sedes";
import type { ComponenteDireccion } from "./googleMaps";

export interface Ubigeo {
  departamento: string;
  provincia: string;
  distrito: string;
}

/** Para comparar nombres sin mayúsculas, tildes ni prefijos ("Provincia de Lima" == "lima"). */
function clave(texto: string): string {
  return texto
    .normalize("NFD")
    .replace(/[̀-ͯ]/g, "")
    .toLowerCase()
    .replace(/^(municipalidad metropolitana de|provincia constitucional del|provincia de|departamento de|region|distrito de)\s+/, "")
    .replace(/\s+/g, " ")
    .trim();
}

// Google nombra el distrito como localidad (o nivel 3) y la provincia y el departamento como niveles 2 y 1.
// En Lima Metropolitana ambos niveles dicen "Provincia de Lima", por eso provincia y departamento se comparan con los dos.
const TIPOS_DISTRITO = ["locality", "sublocality", "sublocality_level_1", "administrative_area_level_3"];
const TIPOS_REGION = ["administrative_area_level_1", "administrative_area_level_2"];

function nombresDe(componentes: ComponenteDireccion[], tipos: string[]): Set<string> {
  return new Set(
    componentes
      .filter((componente) => componente.tipos.some((tipo) => tipos.includes(tipo)))
      .flatMap((componente) => [clave(componente.nombre), clave(componente.corto)]),
  );
}

/**
 * Departamento, provincia y distrito del catálogo que corresponden a una dirección de Google.
 * Solo ayuda a llenar las listas: el back vuelve a validar la combinación al guardar.
 * Elige el distrito cuyo nombre aparece en la dirección y, si hay varios con ese nombre (hay "Bellavista" en varias
 * provincias), el que además coincide en provincia y departamento. null si no reconoce ninguno.
 */
export function reconocerUbigeo(componentes: ComponenteDireccion[], catalogo: Departamento[]): Ubigeo | null {
  const distritos = nombresDe(componentes, TIPOS_DISTRITO);
  const regiones = nombresDe(componentes, TIPOS_REGION);
  let mejor: { ubigeo: Ubigeo; puntaje: number } | null = null;
  for (const departamento of catalogo) {
    for (const provincia of departamento.provincias) {
      for (const distrito of provincia.distritos) {
        if (!distritos.has(clave(distrito))) continue;
        const puntaje = Number(regiones.has(clave(provincia.nombre))) + Number(regiones.has(clave(departamento.nombre)));
        if (!mejor || puntaje > mejor.puntaje) {
          mejor = { ubigeo: { departamento: departamento.nombre, provincia: provincia.nombre, distrito }, puntaje };
        }
      }
    }
  }
  return mejor?.ubigeo ?? null;
}
