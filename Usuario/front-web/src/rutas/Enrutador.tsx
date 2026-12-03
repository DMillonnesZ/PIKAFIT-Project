import { createBrowserRouter, RouterProvider } from "react-router-dom";
import { LayoutAcceso } from "@/layouts/LayoutAcceso";
import { LayoutEspacio } from "@/layouts/LayoutEspacio";
import { LayoutSocio } from "@/layouts/LayoutSocio";
import { ContrasenaActualizada } from "@/paginas/acceso/ContrasenaActualizada";
import { IniciarSesion } from "@/paginas/acceso/IniciarSesion";
import { ActivarCuenta } from "@/paginas/acceso/recuperacion/ActivarCuenta";
import { AutorizacionVencida } from "@/paginas/acceso/recuperacion/AutorizacionVencida";
import { FlujoRecuperacion } from "@/paginas/acceso/recuperacion/FlujoRecuperacion";
import { NuevaContrasena } from "@/paginas/acceso/recuperacion/NuevaContrasena";
import { RecuperarAcceso } from "@/paginas/acceso/recuperacion/RecuperarAcceso";
import { VerificarCodigo } from "@/paginas/acceso/recuperacion/VerificarCodigo";
import { ErrorRuta } from "@/paginas/errores/ErrorRuta";
import { NoEncontrada } from "@/paginas/errores/NoEncontrada";
import { DetalleClinica } from "@/paginas/clinicas/DetalleClinica";
import { Inicio } from "@/paginas/inicio/Inicio";
import { Coach, Comunicados, Perfil, Qr, Rutina } from "@/paginas/espacio/Secciones";
import { Resultados } from "@/paginas/resultados/Resultados";
import { IrAlInicio } from "./IrAlInicio";
import { Raiz } from "./Raiz";
import { RutaEspacio } from "./RutaEspacio";
import { RutaPrivada } from "./RutaPrivada";
import { RutaPublica } from "./RutaPublica";
import { RUTAS } from "./rutas";

const enrutador = createBrowserRouter([
  {
    element: <Raiz />,
    // Si una pantalla falla al dibujarse, se muestra la página de error 500
    errorElement: <ErrorRuta />,
    children: [
      { path: RUTAS.raiz, element: <IrAlInicio /> },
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
              {
                // Activación: el código llegó en el correo de bienvenida al inscribirse; al terminar entra directo
                path: RUTAS.activar,
                element: <FlujoRecuperacion modo="activacion" />,
                children: [
                  { index: true, element: <ActivarCuenta /> },
                  { path: RUTAS.activarContrasena, element: <NuevaContrasena /> },
                  { path: RUTAS.activacionVencida, element: <AutorizacionVencida /> },
                ],
              },
            ],
          },
        ],
      },
      {
        element: <RutaPrivada />,
        children: [
          {
            // Barra superior y ubicación en tiempo real, compartidas por todas las pantallas del socio
            element: <LayoutSocio />,
            children: [
              { path: RUTAS.inicio, element: <Inicio /> },
              { path: RUTAS.clinica, element: <DetalleClinica /> },
              {
                // Espacio del socio: solo con el chequeo completo (se entra con "Continuar" en las clínicas)
                element: <RutaEspacio />,
                children: [
                  {
                    // Barra de secciones abajo
                    element: <LayoutEspacio />,
                    children: [
                      { path: RUTAS.rutina, element: <Rutina /> },
                      { path: RUTAS.resultados, element: <Resultados /> },
                      { path: RUTAS.coach, element: <Coach /> },
                      { path: RUTAS.qr, element: <Qr /> },
                      { path: RUTAS.perfil, element: <Perfil /> },
                      { path: RUTAS.comunicados, element: <Comunicados /> },
                    ],
                  },
                ],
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
