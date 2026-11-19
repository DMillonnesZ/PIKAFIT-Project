import { createBrowserRouter, Navigate, RouterProvider } from "react-router-dom";
import { LayoutAcceso } from "@/layouts/LayoutAcceso";
import { LayoutPanel } from "@/layouts/LayoutPanel";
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
import { Asistencias } from "@/paginas/asistencias/Asistencias";
import { Configuracion } from "@/paginas/configuracion/Configuracion";
import { Personal } from "@/paginas/personal/Personal";
import { Clinicas } from "@/paginas/clinicas/Clinicas";
import { Comunicados } from "@/paginas/comunicados/Comunicados";
import { Maquinas } from "@/paginas/maquinas/Maquinas";
import { Planes } from "@/paginas/planes/Planes";
import { Recepcion } from "@/paginas/recepcion/Recepcion";
import { Reportes } from "@/paginas/reportes/Reportes";
import { Sedes } from "@/paginas/sedes/Sedes";
import { Socios } from "@/paginas/socios/Socios";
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
              {
                // Activación de una cuenta nueva (HU-007): mismos pasos que la recuperación, con el código ya enviado
                path: RUTAS.activar,
                element: <FlujoRecuperacion modo="activacion" />,
                children: [
                  { index: true, element: <ActivarCuenta /> },
                  { path: RUTAS.activarContrasena, element: <NuevaContrasena /> },
                ],
              },
              { path: RUTAS.cuentaActivada, element: <ContrasenaActualizada modo="activacion" /> },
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
                // Cualquier administrador del gimnasio; el de sede solo ve la suya y sin editar (HU-010)
                element: <RutaPorRol roles={["administrador_gimnasio"]} />,
                children: [
                  { path: RUTAS.sedes, element: <Sedes /> },
                  { path: RUTAS.clinicas, element: <Clinicas /> }, // HU-010
                  { path: RUTAS.socios, element: <Socios /> }, // HU-057 (cada administrador, su alcance)
                  { path: RUTAS.asistencias, element: <Asistencias /> }, // lector QR de la sede
                  { path: RUTAS.planes, element: <Planes /> }, // HU-057 (el de sede solo consulta)
                  { path: RUTAS.maquinas, element: <Maquinas /> }, // HU-015 (cada sede, las suyas)
                  { path: RUTAS.comunicados, element: <Comunicados /> }, // cada sede publica en la suya
                  { path: RUTAS.reportes, element: <Reportes /> }, // actividad y personal: solo la general
                ],
              },
              {
                // Personal de la clínica: el socio pide su atención en la app y aquí se le genera el QR (HU-011)
                element: <RutaPorRol roles={["administrador_clinica", "recepcionista_clinica"]} />,
                children: [{ path: RUTAS.recepcion, element: <Recepcion /> }],
              },
              {
                // Solo la administración general (HU-060, HU-005, HU-006); el back también responde 403 a los demás
                element: <RutaPorRol roles={["administrador_gimnasio"]} soloGeneral />,
                children: [
                  { path: RUTAS.configuracion, element: <Configuracion /> },
                  { path: RUTAS.personal, element: <Personal /> }, // HU-005 y HU-007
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