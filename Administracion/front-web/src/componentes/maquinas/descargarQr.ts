import { maquinasServicio } from "@/servicios/maquinasServicio";
import type { Maquina } from "@/tipos/maquinas";

/** Pide al back la imagen del QR y la guarda como "qr-CAR-001.png" (para imprimirla y pegarla en la máquina). */
export async function descargarQr(maquina: Maquina): Promise<void> {
  const imagen = await maquinasServicio.qr(maquina.identificador);
  const url = URL.createObjectURL(imagen);
  const enlace = document.createElement("a");
  enlace.href = url;
  enlace.download = `qr-${maquina.codigo_equipo}.png`;
  document.body.append(enlace);
  enlace.click();
  enlace.remove();
  window.setTimeout(() => URL.revokeObjectURL(url), 1000);
}
