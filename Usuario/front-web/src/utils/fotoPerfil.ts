/** Lado de la foto de perfil que se sube: suficiente para el avatar y liviana (unos 30 KB). */
const LADO = 320;

/**
 * Recorta la foto elegida al centro en un cuadrado y la reduce a 320 × 320 en JPEG, así nunca se sube la foto
 * original del celular (varios MB).
 */
export async function reducirFoto(archivo: File): Promise<Blob> {
  const imagen = await createImageBitmap(archivo);
  const lado = Math.min(imagen.width, imagen.height);
  const lienzo = document.createElement("canvas");
  lienzo.width = LADO;
  lienzo.height = LADO;
  const contexto = lienzo.getContext("2d");
  if (!contexto) throw new Error("Sin lienzo");
  contexto.drawImage(imagen, (imagen.width - lado) / 2, (imagen.height - lado) / 2, lado, lado, 0, 0, LADO, LADO);
  imagen.close();
  return new Promise((resolver, rechazar) =>
    lienzo.toBlob((foto) => (foto ? resolver(foto) : rechazar(new Error("Sin foto"))), "image/jpeg", 0.86),
  );
}
