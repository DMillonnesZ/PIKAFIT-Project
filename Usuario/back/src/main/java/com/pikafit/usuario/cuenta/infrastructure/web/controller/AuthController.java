package com.pikafit.usuario.cuenta.infrastructure.web.controller;

import com.pikafit.usuario.cuenta.application.service.AccesoService;
import com.pikafit.usuario.cuenta.application.service.ActivacionService;
import com.pikafit.usuario.cuenta.application.service.RecuperacionService;
import com.pikafit.usuario.cuenta.application.service.SesionService;
import com.pikafit.usuario.cuenta.infrastructure.web.dto.request.AuthRequests;
import com.pikafit.usuario.cuenta.infrastructure.web.dto.response.AuthResponses;
import com.pikafit.usuario.shared.web.RutasApi;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Cuenta", description = "Activar la cuenta, entrar, renovar la sesión y recuperar la contraseña")
@SecurityRequirements
@RestController
public class AuthController {

    private static final String MENSAJE_RECUPERACION =
            "Si el correo pertenece a una cuenta activa, te enviamos un código para restablecer tu contraseña.";

    private final ActivacionService activacion;
    private final AccesoService acceso;
    private final SesionService sesiones;
    private final RecuperacionService recuperacion;

    AuthController(ActivacionService activacion, AccesoService acceso, SesionService sesiones,
                   RecuperacionService recuperacion) {
        this.activacion = activacion;
        this.acceso = acceso;
        this.sesiones = sesiones;
        this.recuperacion = recuperacion;
    }

    @Operation(summary = "Activar cuenta · paso 1: verificar el código del correo de bienvenida")
    @PostMapping(RutasApi.AUTH_ACTIVACION_VERIFICACION)
    AuthResponses.Autorizacion verificarActivacion(@Valid @RequestBody AuthRequests.Codigo peticion) {
        return new AuthResponses.Autorizacion(activacion.verificarCodigo(peticion.correo(), peticion.codigo()));
    }

    @Operation(summary = "Activar cuenta · paso 2: crear la contraseña y aceptar los términos (abre sesión)")
    @PostMapping(RutasApi.AUTH_ACTIVACION)
    AuthResponses.Sesion activar(@Valid @RequestBody AuthRequests.Activacion peticion) {
        return AuthResponses.Sesion.de(activacion.activar(peticion.autorizacion(), peticion.contrasena(),
                peticion.aceptaTerminos()));
    }

    @Operation(summary = "Entrar con correo y contraseña")
    @PostMapping(RutasApi.AUTH_SESION)
    AuthResponses.Sesion entrar(@Valid @RequestBody AuthRequests.Acceso peticion, HttpServletRequest http) {
        // Detrás de Nginx, getRemoteAddr ya es la IP real del cliente (USUARIO_CABECERAS_PROXY=native)
        return AuthResponses.Sesion.de(acceso.entrar(peticion.correo(), peticion.contrasena(), http.getRemoteAddr()));
    }

    @Operation(summary = "Entrar con Google (solo cuentas ya activadas, mismo correo)")
    @PostMapping(RutasApi.AUTH_SESION_GOOGLE)
    AuthResponses.Sesion entrarConGoogle(@Valid @RequestBody AuthRequests.Google peticion) {
        return AuthResponses.Sesion.de(acceso.entrarConGoogle(peticion.idToken()));
    }

    @Operation(summary = "Renovar la sesión (el token de renovación cambia en cada uso)")
    @PostMapping(RutasApi.AUTH_RENOVACION)
    AuthResponses.Sesion renovar(@Valid @RequestBody AuthRequests.Renovacion peticion) {
        return AuthResponses.Sesion.de(sesiones.renovar(peticion.tokenRenovacion()));
    }

    @Operation(summary = "Cerrar la sesión en este dispositivo")
    @PostMapping(RutasApi.AUTH_CIERRE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void cerrar(@Valid @RequestBody AuthRequests.Renovacion peticion) {
        sesiones.cerrar(peticion.tokenRenovacion());
    }

    @Operation(summary = "¿Olvidaste tu contraseña? · paso 1: pedir el código (respuesta igual exista o no)")
    @PostMapping(RutasApi.AUTH_RECUPERACION)
    @ResponseStatus(HttpStatus.ACCEPTED)
    AuthResponses.Mensaje solicitarRecuperacion(@Valid @RequestBody AuthRequests.Correo peticion) {
        recuperacion.solicitar(peticion.correo());
        return new AuthResponses.Mensaje(MENSAJE_RECUPERACION);
    }

    @Operation(summary = "¿Olvidaste tu contraseña? · paso 2: verificar el código")
    @PostMapping(RutasApi.AUTH_RECUPERACION_VERIFICACION)
    AuthResponses.Autorizacion verificarRecuperacion(@Valid @RequestBody AuthRequests.Codigo peticion) {
        return new AuthResponses.Autorizacion(recuperacion.verificarCodigo(peticion.correo(), peticion.codigo()));
    }

    @Operation(summary = "¿Olvidaste tu contraseña? · paso 3: nueva contraseña (cierra todas las sesiones)")
    @PostMapping(RutasApi.AUTH_RECUPERACION_CONTRASENA)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void cambiarContrasena(@Valid @RequestBody AuthRequests.NuevaContrasena peticion) {
        recuperacion.cambiarContrasena(peticion.autorizacion(), peticion.contrasena());
    }
}
