/** Metros en línea recta entre dos puntos (haversine). Solo decide cuándo vale la pena volver a consultar. */
export function metrosEntre(a: { latitud: number; longitud: number }, b: { latitud: number; longitud: number }): number {
  const radio = 6_371_008.8;
  const rad = Math.PI / 180;
  const dLat = (b.latitud - a.latitud) * rad;
  const dLon = (b.longitud - a.longitud) * rad;
  const h = Math.sin(dLat / 2) ** 2 + Math.cos(a.latitud * rad) * Math.cos(b.latitud * rad) * Math.sin(dLon / 2) ** 2;
  return 2 * radio * Math.asin(Math.min(1, Math.sqrt(h)));
}
