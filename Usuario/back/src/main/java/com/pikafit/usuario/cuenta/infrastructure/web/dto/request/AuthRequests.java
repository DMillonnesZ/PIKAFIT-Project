package com.pikafit.usuario.cuenta.infrastructure.web.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Cuerpos de las peticiones de la cuenta (todas públicas: aún no hay sesión). */
public final class AuthRequests {

    private AuthRequests() {
    }

    public record Codigo(
            @NotBlank(message = "Ingresa tu correo.") @Email(message = "Ingresa un correo válido.") String correo,
            @NotBlank(message = "Ingresa el código que recibiste por correo.")
            @Pattern(regexp = "\\d{6}", message = "El código tiene 6 dígitos.") String codigo) {
    }

    public record Activacion(
            @NotBlank(message = "Falta la autorización. Vuelve a ingresar el código.") String autorizacion,
            @NotBlank(message = "Ingresa tu nueva contraseña.") @Size(max = 128) String contrasena,
            @NotNull(message = "Debes aceptar los términos y condiciones para continuar.") Boolean aceptaTerminos) {
    }

    public record Acceso(
            @NotBlank(message = "Ingresa tu correo.") @Email(message = "Ingresa un correo válido.") String correo,
            @NotBlank(message = "Ingresa tu contraseña.") @Size(max = 128) String contrasena) {
    }

    public record Google(@NotBlank(message = "Falta el token de Google.") String idToken) {
    }

    public record Renovacion(@NotBlank(message = "Falta el token de renovación.") String tokenRenovacion) {
    }

    public record Correo(
            @NotBlank(message = "Ingresa tu correo.") @Email(message = "Ingresa un correo válido.") String correo) {
    }

    public record NuevaContrasena(
            @NotBlank(message = "Falta la autorización. Vuelve a ingresar el código.") String autorizacion,
            @NotBlank(message = "Ingresa tu nueva contraseña.") @Size(max = 128) String contrasena) {
    }
}
