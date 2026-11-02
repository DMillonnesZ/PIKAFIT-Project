/** Cálculos de las gráficas SVG de Inicio (sin librería: solo líneas y una dona). */

export type Punto = readonly [x: number, y: number];

/**
 * Trazo SVG que pasa por todos los puntos con curvas suaves (Catmull-Rom convertida a Bézier).
 * Los puntos de control se limitan al alto del área para que la curva no baje de 0 ni pase el máximo.
 */
export function trazoSuave(puntos: readonly Punto[], minY = -Infinity, maxY = Infinity): string {
  if (puntos.length === 0) return "";
  if (puntos.length === 1) return `M${puntos[0][0]},${puntos[0][1]}`;
  const limitar = (y: number) => Math.min(Math.max(y, minY), maxY);
  let trazo = `M${puntos[0][0]},${puntos[0][1]}`;
  for (let i = 0; i < puntos.length - 1; i++) {
    const p0 = puntos[i - 1] ?? puntos[i];
    const p1 = puntos[i];
    const p2 = puntos[i + 1];
    const p3 = puntos[i + 2] ?? p2;
    const c1x = p1[0] + (p2[0] - p0[0]) / 6;
    const c1y = limitar(p1[1] + (p2[1] - p0[1]) / 6);
    const c2x = p2[0] - (p3[0] - p1[0]) / 6;
    const c2y = limitar(p2[1] - (p3[1] - p1[1]) / 6);
    trazo += ` C${c1x},${c1y} ${c2x},${c2y} ${p2[0]},${p2[1]}`;
  }
  return trazo;
}

/** Tope del eje Y: el máximo redondeado hacia arriba a un número cómodo (5, 10, 25, 50, 100…). */
export function topeEje(maximo: number): number {
  if (maximo <= 0) return 4;
  const potencia = 10 ** Math.floor(Math.log10(maximo));
  const paso = [1, 2, 2.5, 5, 10].find((factor) => factor * potencia >= maximo) ?? 10;
  return paso * potencia;
}

/** Índices de las etiquetas del eje X que se muestran (como máximo `cantidad`, repartidas parejo). */
export function indicesEtiquetas(total: number, cantidad = 7): number[] {
  if (total <= cantidad) return Array.from({ length: total }, (_, i) => i);
  return Array.from({ length: cantidad }, (_, i) => Math.round((i * (total - 1)) / (cantidad - 1)));
}
