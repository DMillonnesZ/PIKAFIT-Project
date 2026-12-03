package com.pikafit.usuario.socio.infrastructure.web.mapper;

import com.pikafit.usuario.socio.application.dto.CambiosPerfil;
import com.pikafit.usuario.socio.application.dto.Perfil;
import com.pikafit.usuario.socio.infrastructure.web.dto.request.ActualizarPerfilRequest;
import com.pikafit.usuario.socio.infrastructure.web.dto.response.PerfilResponse;
import org.springframework.stereotype.Component;

@Component
public class PerfilMapper {

    public PerfilResponse respuesta(Perfil perfil) {
        return new PerfilResponse(
                perfil.identificador(),
                perfil.nombres(),
                perfil.apellidos(),
                perfil.correo(),
                perfil.dni(),
                perfil.telefono(),
                perfil.sede() == null ? null
                        : new PerfilResponse.SedeResponse(perfil.sede().identificador(), perfil.sede().nombre()),
                new PerfilResponse.MembresiaResponse(perfil.plan(), perfil.fechaInicio(), perfil.fechaFin(),
                        perfil.vigente()),
                perfil.fechaNacimiento(),
                perfil.edad(),
                perfil.pesoKg(),
                perfil.alturaCm(),
                perfil.imc(),
                perfil.objetivo(),
                perfil.alergias(),
                perfil.fotoUrl());
    }

    public CambiosPerfil cambios(ActualizarPerfilRequest peticion) {
        return new CambiosPerfil(peticion.telefono(), peticion.fechaNacimiento(), peticion.pesoKg(),
                peticion.alturaCm(), peticion.objetivo(), peticion.alergias());
    }
}
