package com.pikafit.usuario.sede.infrastructure.web.mapper;

import com.pikafit.usuario.sede.application.dto.SedeDelGimnasio;
import com.pikafit.usuario.sede.domain.model.Sede;
import com.pikafit.usuario.sede.infrastructure.web.dto.response.SedeResponse;
import com.pikafit.usuario.shared.util.Identificadores;
import com.pikafit.usuario.shared.util.MapasGoogle;
import com.pikafit.usuario.shared.web.ArchivosPanel;
import org.springframework.stereotype.Component;

/** Convierte lo que devuelven los casos de uso en el JSON que recibe la app (y nada más). */
@Component
public class SedeWebMapper {

    private final ArchivosPanel archivos;

    SedeWebMapper(ArchivosPanel archivos) {
        this.archivos = archivos;
    }

    public SedeResponse respuesta(SedeDelGimnasio item) {
        Sede sede = item.sede();
        return new SedeResponse(
                Identificadores.armar(sede.getCodigo(), sede.getNombre()),
                sede.getNombre(),
                sede.getDescripcion(),
                sede.getDireccion(),
                sede.getDistrito(),
                sede.getProvincia(),
                sede.getDepartamento(),
                sede.getLatitud(),
                sede.getLongitud(),
                sede.getTelefono(),
                sede.getTelefonoSecundario(),
                sede.getCorreo(),
                sede.horarioTexto(),
                item.abiertaAhora(),
                item.esMiSede(),
                archivos.url("sedes", sede.getFoto()),
                MapasGoogle.ruta(sede.getLatitud(), sede.getLongitud(), sede.getDireccion(), sede.getDistrito(),
                        sede.getProvincia()));
    }
}
