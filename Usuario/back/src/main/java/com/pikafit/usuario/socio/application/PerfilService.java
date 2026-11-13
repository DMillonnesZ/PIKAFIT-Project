package com.pikafit.usuario.socio.application;

import com.pikafit.usuario.sede.api.SedeConsulta;
import com.pikafit.usuario.shared.exception.DatosInvalidosException;
import com.pikafit.usuario.shared.exception.NoEncontradoException;
import com.pikafit.usuario.socio.domain.ReglasPerfil;
import com.pikafit.usuario.socio.domain.Socio;
import com.pikafit.usuario.socio.domain.SocioRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

/**
 * Perfil del socio: lo ve completo y edita solo nombres, apellidos y teléfono. El correo no se cambia nunca (es
 * con lo que entra a su cuenta) y el DNI, la sede y el plan los maneja el panel.
 */
@Service
public class PerfilService {

    private final SocioRepository socios;
    private final MongoTemplate mongo;
    private final SedeConsulta sedes;
    private final Clock reloj;

    PerfilService(SocioRepository socios, MongoTemplate mongo, SedeConsulta sedes, Clock reloj) {
        this.socios = socios;
        this.mongo = mongo;
        this.sedes = sedes;
        this.reloj = reloj;
    }

    public Perfil obtener(String socioId) {
        Socio socio = buscar(socioId);
        return new Perfil(
                SocioConsultaService.identificador(socio),
                socio.getNombres(),
                socio.getApellidos(),
                socio.getCorreo(),
                socio.getDni(),
                socio.getTelefono(),
                socio.getSedeId() == null ? null : sedes.porId(socio.getSedeId().toHexString()).orElse(null),
                socio.getPlanNombre(),
                dia(socio.getFechaInicio()),
                dia(socio.getFechaFin()));
    }

    public Perfil actualizar(String socioId, CambiosPerfil cambios) {
        Socio socio = buscar(socioId);
        Map<String, List<String>> errores = new LinkedHashMap<>();
        Update actualizacion = new Update();
        nombre(cambios.nombres(), "nombres", "Ingresa tus nombres.", errores, actualizacion);
        nombre(cambios.apellidos(), "apellidos", "Ingresa tus apellidos.", errores, actualizacion);
        if (cambios.telefono() != null) {
            String telefono = ReglasPerfil.limpiarTelefono(cambios.telefono());
            if (ReglasPerfil.telefonoValido(telefono)) {
                actualizacion.set("telefono", telefono);
            } else {
                errores.put("telefono", List.of("Ingresa un teléfono válido (6 a 9 dígitos, con o sin +51)."));
            }
        }
        if (!errores.isEmpty()) {
            throw new DatosInvalidosException(errores);
        }
        if (!actualizacion.getUpdateObject().isEmpty()) {
            actualizacion.set("fecha_actualizacion", Instant.now(reloj));
            mongo.updateFirst(Query.query(Criteria.where("_id").is(socio.getId())), actualizacion, Socio.class);
        }
        return obtener(socioId);
    }

    private static void nombre(String valor, String campo, String mensajeVacio, Map<String, List<String>> errores,
                               Update actualizacion) {
        if (valor == null) {
            return;
        }
        String limpio = ReglasPerfil.limpiarNombre(valor);
        if (limpio.isEmpty()) {
            errores.put(campo, List.of(mensajeVacio));
        } else {
            actualizacion.set(campo, limpio);
        }
    }

    private Socio buscar(String socioId) {
        if (socioId == null || !ObjectId.isValid(socioId)) {
            throw new NoEncontradoException();
        }
        return socios.findById(new ObjectId(socioId)).orElseThrow(NoEncontradoException::new);
    }

    private static LocalDate dia(Instant fecha) {
        return fecha == null ? null : LocalDate.ofInstant(fecha, ZoneOffset.UTC);
    }
}
