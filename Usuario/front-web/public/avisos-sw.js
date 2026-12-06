/*
 * Notificaciones de comunicados: la web las muestra con este service worker (así también se ven en el celular) y,
 * al tocarlas, abre los comunicados. No guarda nada en caché.
 */
self.addEventListener("install", () => self.skipWaiting());
self.addEventListener("activate", (evento) => evento.waitUntil(self.clients.claim()));

self.addEventListener("notificationclick", (evento) => {
  evento.notification.close();
  const url = new URL((evento.notification.data && evento.notification.data.url) || "/", self.location.origin).href;
  evento.waitUntil(
    self.clients.matchAll({ type: "window", includeUncontrolled: true }).then((ventanas) => {
      const abierta = ventanas.find((ventana) => ventana.url.startsWith(self.location.origin));
      if (!abierta) return self.clients.openWindow(url);
      return abierta
        .focus()
        .then((ventana) => ventana.navigate(url))
        .catch(() => self.clients.openWindow(url));
    }),
  );
});
