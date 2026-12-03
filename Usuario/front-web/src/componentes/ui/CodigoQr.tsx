import qrcode from "qrcode-generator";
import { useMemo } from "react";

/** Dibuja el texto como QR en SVG (módulos negros sobre blanco, con su margen), a cualquier tamaño. */
export function CodigoQr({ texto, etiqueta }: { texto: string; etiqueta: string }) {
  const { lado, trazo } = useMemo(() => {
    const qr = qrcode(0, "M");
    qr.addData(texto);
    qr.make();
    const modulos = qr.getModuleCount();
    let camino = "";
    for (let fila = 0; fila < modulos; fila++) {
      for (let columna = 0; columna < modulos; columna++) {
        if (qr.isDark(fila, columna)) camino += `M${columna + 4} ${fila + 4}h1v1h-1z`;
      }
    }
    return { lado: modulos + 8, trazo: camino };
  }, [texto]);

  return (
    <svg viewBox={`0 0 ${lado} ${lado}`} role="img" aria-label={etiqueta} shapeRendering="crispEdges">
      <rect width={lado} height={lado} fill="#ffffff" />
      <path d={trazo} fill="#0a0a0a" />
    </svg>
  );
}
