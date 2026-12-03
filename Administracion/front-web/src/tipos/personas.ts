/** Las personas detrás del número de una tarjeta (las arma el back, la más reciente primero). */
export interface PersonaTarjeta {
  identificador: string;
  nombre: string;
  /** Debajo del nombre en la lista del "+N": su plan, su DNI… */
  detalle: string;
}

/** Cuántas son en total y las primeras con nombre (las de los círculos y la lista). */
export interface PersonasTarjeta {
  total: number;
  lista: PersonaTarjeta[];
}
