package com.pikafit.usuario.socio.infrastructure.web;

import com.pikafit.usuario.socio.application.CambiosPerfil;
import com.pikafit.usuario.socio.application.Perfil;
import org.springframework.stereotype.Component;

@Component
class PerfilMapper {

    PerfilResponse respuesta(Perfil perfil) {
        return new PerfilResponse(
                perfil.identificador(),
                perfil.nombres(),
                perfil.apellidos(),
                perfil.correo(),
                perfil.dni(),
                perfil.telefono(),
                perfil.sede() == null ? null
                        : new PerfilResponse.SedeResponse(perfil.sede().identificador(), perfil.sede().nombre()),
                new PerfilResponse.MembresiaResponse(perfil.plan(), perfil.fechaInicio(), perfil.fechaFin()));
    }

    CambiosPerfil cambios(ActualizarPerfilRequest peticion) {
        return new CambiosPerfil(peticion.nombres(), peticion.apellidos(), peticion.telefono());
    }
}
