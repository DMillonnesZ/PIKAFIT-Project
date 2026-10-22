import { createBrowserRouter, Navigate, RouterProvider } from "react-router-dom";
import { LayoutAcceso } from "@/layouts/LayoutAcceso";
import { LayoutPanel } from "@/layouts/LayoutPanel";
import { IniciarSesion } from "@/paginas/acceso/IniciarSesion";
import { NoEncontrada } from "@/paginas/errores/NoEncontrada";
import { Inicio } from "@/paginas/panel/Inicio";
import { Raiz } from "./Raiz";
import { RutaPrivada } from "./RutaPrivada";
import { RutaPublica } from "./RutaPublica";
import { RUTAS } from "./rutas";

const enrutador = createBrowserRouter([
  {
    element: <Raiz />,
    children: [
      { path: RUTAS.inicio, element: <Navigate to={RUTAS.panel} replace /> },
      {
        element: <RutaPublica />,
        children: [
          {
            element: <LayoutAcceso />,
            children: [{ path: RUTAS.acceso, element: <IniciarSesion /> }],
          },
        ],
      },
      {
        element: <RutaPrivada />,
        children: [
          {
            element: <LayoutPanel />,
            children: [{ path: RUTAS.panel, element: <Inicio /> }],
          },
        ],
      },
      { path: "*", element: <NoEncontrada /> },
    ],
  },
]);

export function Enrutador() {
  return <RouterProvider router={enrutador} />;
}