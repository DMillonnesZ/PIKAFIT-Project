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
import { Catalogo } from "@/paginas/catalogo/Catalogo";
import { Configuracion } from "@/paginas/configuracion/Configuracion";
import { Personal } from "@/paginas/personal/Personal";
import { Clinicas } from "@/paginas/clinicas/Clinicas";
import { Comunicados } from "@/paginas/comunicados/Comunicados";
import { Maquinas } from "@/paginas/maquinas/Maquinas";
import { Planes } from "@/paginas/planes/Planes";
import { MiClinica } from "@/paginas/clinica/MiClinica";
import { Recepcionistas } from "@/paginas/clinica/Recepcionistas";
import { SociosAtendidos } from "@/paginas/clinica/SociosAtendidos";
import { Recepcion } from "@/paginas/recepcion/Recepcion";
import { Reportes } from "@/paginas/reportes/Reportes";
import { Sedes } from "@/paginas/sedes/Sedes";
import { Socios } from "@/paginas/socios/Socios";
import { Inicio } from "@/paginas/panel/Inicio";
import { IrAlInicio } from "./IrAlInicio";
import { Raiz } from "./Raiz";
import { RutaDeZona } from "./RutaDeZona";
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
      { path: RUTAS.inicio, element: <IrAlInicio /> },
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
            // Zona del gimnasio: administración general y de sede
            element: <RutaDeZona zona="gimnasio" />,
            children: [
              {
                element: <LayoutPanel />,
                children: [
                  { path: RUTAS.panel, element: <Inicio /> },
                  {
                    // Cada página la ve solo el rol (y alcance) de su opción del menú: constantes/menu.ts
                    element: <RutaPorRol />,
                    children: [
                      // El jefe de sede solo ve lo suyo (HU-010, HU-057, HU-015)
                      { path: RUTAS.sedes, element: <Sedes /> },
                      { path: RUTAS.clinicas, element: <Clinicas /> },
                      { path: RUTAS.socios, element: <Socios /> },
                      { path: RUTAS.asistencias, element: <Asistencias /> }, // lector QR de la sede
                      { path: RUTAS.planes, element: <Planes /> },
                      { path: RUTAS.maquinas, element: <Maquinas /> },
                      { path: RUTAS.comunicados, element: <Comunicados /> },
                      { path: RUTAS.reportes, element: <Reportes /> },
                      { path: RUTAS.catalogo, element: <Catalogo /> }, // rutinas de todas las sedes
                      // Solo la administración general (HU-060, HU-005, HU-007)
                      { path: RUTAS.configuracion, element: <Configuracion /> },
                      { path: RUTAS.personal, element: <Personal /> },
                    ],
                  },
                ],
              },
            ],
          },
          {
            // Zona de la clínica: su jefe y su recepción
            element: <RutaDeZona zona="clinica" />,
            children: [
              {
                element: <LayoutPanel />,
                children: [
                  { path: RUTAS.clinica, element: <Inicio /> },
                  {
                    element: <RutaPorRol />,
                    children: [
                      // El socio pide su atención en la app y aquí se le genera el QR (HU-011)
                      { path: RUTAS.recepcion, element: <Recepcion /> },
                      // Solo el jefe de la clínica
                      { path: RUTAS.sociosAtendidos, element: <SociosAtendidos /> },
                      { path: RUTAS.recepcionistas, element: <Recepcionistas /> },
                      { path: RUTAS.miClinica, element: <MiClinica /> },
                    ],
                  },
                ],
              },
            ],
          },
        ],
      },
      // Dirección anterior de la recepción
      { path: RUTAS.recepcionAnterior, element: <Navigate to={RUTAS.recepcion} replace /> },
      { path: "*", element: <NoEncontrada /> },
    ],
  },
]);

export function Enrutador() {
  return <RouterProvider router={enrutador} />;
}