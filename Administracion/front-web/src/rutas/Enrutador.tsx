import { createBrowserRouter, Navigate, RouterProvider } from "react-router-dom";
import { LayoutAcceso } from "@/layouts/LayoutAcceso";
import { LayoutPanel } from "@/layouts/LayoutPanel";
import { ContrasenaActualizada } from "@/paginas/acceso/ContrasenaActualizada";
import { IniciarSesion } from "@/paginas/acceso/IniciarSesion";
import { AutorizacionVencida } from "@/paginas/acceso/recuperacion/AutorizacionVencida";
import { FlujoRecuperacion } from "@/paginas/acceso/recuperacion/FlujoRecuperacion";
import { NuevaContrasena } from "@/paginas/acceso/recuperacion/NuevaContrasena";
import { RecuperarAcceso } from "@/paginas/acceso/recuperacion/RecuperarAcceso";
import { VerificarCodigo } from "@/paginas/acceso/recuperacion/VerificarCodigo";
import { ErrorRuta } from "@/paginas/errores/ErrorRuta";
import { NoEncontrada } from "@/paginas/errores/NoEncontrada";
import { Configuracion } from "@/paginas/configuracion/Configuracion";
import { Inicio } from "@/paginas/panel/Inicio";
import { Raiz } from "./Raiz";
import { RutaPorRol } from "./RutaPorRol";
import { RutaPrivada } from "./RutaPrivada";
import { RutaPublica } from "./RutaPublica";
import { RUTAS } from "./rutas";

const enrutador = createBrowserRouter([
  {
    element: <Raiz />,
    // Si una pantalla falla al dibujarse, se muestra la página de error 500
    errorElement: <ErrorRuta />,
    children: [
      { path: RUTAS.inicio, element: <Navigate to={RUTAS.panel} replace /> },
      {
        element: <RutaPublica />,
        children: [
          {
            element: <LayoutAcceso />,
            children: [
              { path: RUTAS.acceso, element: <IniciarSesion /> },
              {
                // Padre de la recuperación: guarda el correo y la autorización entre pasos
                path: RUTAS.recuperar,
                element: <FlujoRecuperacion />,
                children: [
                  { index: true, element: <RecuperarAcceso /> },
                  { path: RUTAS.verificarCodigo, element: <VerificarCodigo /> },
                  { path: RUTAS.nuevaContrasena, element: <NuevaContrasena /> },
                  { path: RUTAS.autorizacionVencida, element: <AutorizacionVencida /> },
                ],
              },
              { path: RUTAS.contrasenaActualizada, element: <ContrasenaActualizada /> },
            ],
          },
        ],
      },
      {
        element: <RutaPrivada />,
        children: [
          {
            element: <LayoutPanel />,
            children: [
              { path: RUTAS.panel, element: <Inicio /> },
              {
                // Solo el administrador del gimnasio (HU-060); el back también responde 403 a los demás
                element: <RutaPorRol roles={["administrador_gimnasio"]} />,
                children: [{ path: RUTAS.configuracion, element: <Configuracion /> }],
              },
            ],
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