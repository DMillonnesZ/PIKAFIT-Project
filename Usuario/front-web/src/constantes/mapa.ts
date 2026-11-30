/**
 * Mapa de respaldo de "Cómo llegar", si el de Google no está disponible: las calles de OpenStreetMap (no piden llave),
 * oscurecidas con un filtro para que combinen con la app. Los créditos son obligatorios y van en la esquina del mapa.
 */
export const MAPA_BASE = {
  teselas: "https://tile.openstreetmap.org/{z}/{x}/{y}.png",
  creditos: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>',
  oscurecer: true,
};
