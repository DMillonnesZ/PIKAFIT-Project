package com.pikafit.usuario.socio.application.service;

import com.pikafit.usuario.sede.api.SedeConsulta;
import com.pikafit.usuario.shared.exception.DatosInvalidosException;
import com.pikafit.usuario.shared.exception.NoEncontradoException;
import com.pikafit.usuario.socio.application.dto.CambiosPerfil;
import com.pikafit.usuario.socio.application.dto.Perfil;
import com.pikafit.usuario.socio.domain.model.Socio;
import com.pikafit.usuario.socio.domain.repository.SocioRepository;
import com.pikafit.usuario.socio.domain.service.ReglasPerfil;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/** Perfil propio del socio: lo ve completo y solo puede cambiar nombres, apellidos y teléfono (nunca el correo). */
@Service
public class PerfilService {

    private final SocioRepository socios;
    private final SedeConsulta sedes;
    private final Clock reloj;

    PerfilService(SocioRepository socios, SedeConsulta sedes, Clock reloj) {
        this.socios = socios;
        this.sedes = sedes;
        this.reloj = reloj;
    }

    public Perfil obtener(String socioId) {
        Socio socio = socios.porId(socioId).orElseThrow(NoEncontradoException::new);
        return new Perfil(
                SocioConsultaService.identificador(socio),
                socio.getNombres(),
                socio.getApellidos(),
                socio.getCorreo(),
                socio.getDni(),
                socio.getTelefono(),
                socio.getSedeId() == null ? null : sedes.porId(socio.getSedeId()).orElse(null),
                socio.getPlanNombre(),
                socio.getFechaInicio(),
                socio.getFechaFin());
    }

    public Perfil actualizar(String socioId, CambiosPerfil cambios) {
        socios.porId(socioId).orElseThrow(NoEncontradoException::new);
        Map<String, List<String>> errores = new LinkedHashMap<>();
        String nombres = nombre(cambios.nombres(), "nombres", "Ingresa tus nombres.", errores);
        String apellidos = nombre(cambios.apellidos(), "apellidos", "Ingresa tus apellidos.", errores);
        String telefono = null;
        if (cambios.telefono() != null) {
            telefono = ReglasPerfil.limpiarTelefono(cambios.telefono());
            if (!ReglasPerfil.telefonoValido(telefono)) {
                errores.put("telefono", List.of("Ingresa un teléfono válido (6 a 9 dígitos, con o sin +51)."));
            }
        }
        if (!errores.isEmpty()) {
            throw new DatosInvalidosException(errores);
        }
        socios.actualizarPerfil(socioId, nombres, apellidos, telefono, Instant.now(reloj));
        return obtener(socioId);
    }

    /** El nombre limpio, o null si no se envió (no se cambia). */
    private static String nombre(String valor, String campo, String mensajeVacio, Map<String, List<String>> errores) {
        if (valor == null) {
            return null;
        }
        String limpio = ReglasPerfil.limpiarNombre(valor);
        if (limpio.isEmpty()) {
            errores.put(campo, List.of(mensajeVacio));
        }
        return limpio;
    }
}
