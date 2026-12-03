import type { RespuestaSesion } from "@/tipos/autenticacion";
import type { CambiosPerfil, Perfil, PeticionCambioContrasena } from "@/tipos/perfil";
import { almacenTokens } from "./http/almacenTokens";
import { clienteHttp } from "./http/clienteHttp";
import { ENDPOINTS } from "./http/endpoints";

interface Opciones {
  signal?: AbortSignal;
}

const rutas = ENDPOINTS.perfil;

/** Perfil del socio: sus datos, su ficha (la usa la IA), su foto y el cambio de contraseña. */
export const perfilServicio = {
  async obtener({ signal }: Opciones = {}): Promise<Perfil> {
    const { data } = await clienteHttp.get<Perfil>(rutas.yo, { signal });
    return data;
  },

  /** Guarda el formulario completo y devuelve el perfil actualizado (con la edad y el IMC calculados). */
  async guardar(cambios: CambiosPerfil): Promise<Perfil> {
    const { data } = await clienteHttp.patch<Perfil>(rutas.yo, cambios);
    return data;
  },

  async subirFoto(foto: Blob): Promise<Perfil> {
    const formulario = new FormData();
    formulario.append("foto", foto, "foto.jpg");
    const { data } = await clienteHttp.post<Perfil>(rutas.foto, formulario);
    return data;
  },

  async quitarFoto(): Promise<Perfil> {
    const { data } = await clienteHttp.delete<Perfil>(rutas.foto);
    return data;
  },

  /** El back cierra las demás sesiones y abre una nueva para este dispositivo: se guardan sus tokens. */
  async cambiarContrasena(datos: PeticionCambioContrasena): Promise<void> {
    const { data } = await clienteHttp.post<RespuestaSesion>(ENDPOINTS.sesion.contrasena, datos);
    almacenTokens.guardarSesion(data.token_acceso, data.token_renovacion);
  },
};
