package com.pikafit.usuario.correo.api;

/** Fachada pública del Correo. Si el envío falla lanza ServicioNoDisponibleException. */
public interface EnvioCorreo {

    void enviarCodigo(CorreoCodigo correo);
}
