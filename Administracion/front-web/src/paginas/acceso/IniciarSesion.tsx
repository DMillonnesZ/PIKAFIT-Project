import { useState, type FormEvent } from "react";
import { useSesion } from "@/hooks/useSesion";
import { ErrorApi } from "@/servicios/http/ErrorApi";

/**
 * Contenedor (padre) del login: guarda los datos del formulario, el estado de carga y el error,
 * y llama a la sesión. El diseño con componentes llega en el paso 7.
 */
export function IniciarSesion() {
  const { iniciarSesion, sesionVencida } = useSesion();
  const [correo, setCorreo] = useState("");
  const [contrasena, setContrasena] = useState("");
  const [cargando, setCargando] = useState(false);
  const [error, setError] = useState<ErrorApi | null>(null);

  async function enviar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    setCargando(true);
    setError(null);
    try {
      await iniciarSesion({ correo, contrasena });
      // Al conectarse, RutaPublica lleva al panel por sí sola
    } catch (e) {
      setError(ErrorApi.desde(e));
      setContrasena("");
    } finally {
      setCargando(false);
    }
  }

  return (
    <form onSubmit={enviar} style={{ display: "grid", gap: 12 }} noValidate>
      <h1>Inicia sesión</h1>
      {sesionVencida && <p role="status">Tu sesión venció. Inicia sesión de nuevo.</p>}
      {error && (
        <p role="alert" style={{ color: "var(--color-error-texto)" }}>
          {error.message}
        </p>
      )}
      <label htmlFor="correo">Correo electrónico</label>
      <input
        id="correo"
        type="email"
        autoComplete="username"
        value={correo}
        onChange={(e) => setCorreo(e.target.value)}
      />
      {error?.errorDe("correo") && <small>{error.errorDe("correo")}</small>}
      <label htmlFor="contrasena">Contraseña</label>
      <input
        id="contrasena"
        type="password"
        autoComplete="current-password"
        value={contrasena}
        onChange={(e) => setContrasena(e.target.value)}
      />
      {error?.errorDe("contrasena") && <small>{error.errorDe("contrasena")}</small>}
      <button type="submit" disabled={cargando}>
        {cargando ? "Verificando…" : "Iniciar sesión"}
      </button>
    </form>
  );
}