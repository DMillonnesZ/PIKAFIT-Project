package com.pikafit.usuario.socio.application.service;

import com.pikafit.usuario.sede.api.SedeConsulta;
import com.pikafit.usuario.shared.exception.DatosInvalidosException;
import com.pikafit.usuario.shared.exception.NoEncontradoException;
import com.pikafit.usuario.socio.api.FichaDesdeResultados;
import com.pikafit.usuario.socio.api.FichaSocio;
import com.pikafit.usuario.socio.application.dto.CambiosPerfil;
import com.pikafit.usuario.socio.application.dto.Perfil;
import com.pikafit.usuario.socio.domain.model.Ficha;
import com.pikafit.usuario.socio.domain.model.Socio;
import com.pikafit.usuario.socio.domain.repository.FichaRepository;
import com.pikafit.usuario.socio.domain.repository.SocioRepository;
import com.pikafit.usuario.socio.domain.service.ReglasFicha;
import com.pikafit.usuario.socio.domain.service.ReglasPerfil;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Perfil propio del socio. Lo ve completo; nombres, correo, sede y membresía los maneja el panel. Él solo cambia su
 * teléfono, su ficha (nacimiento, peso, altura, objetivo y alergias, que la IA usa para cuidarlo) y su foto.
 */
@Service
public class PerfilService implements FichaDesdeResultados {

    static final String CAMPO_FOTO = "foto";

    private final SocioRepository socios;
    private final FichaRepository fichas;
    private final SedeConsulta sedes;
    private final Clock reloj;

    PerfilService(SocioRepository socios, FichaRepository fichas, SedeConsulta sedes, Clock reloj) {
        this.socios = socios;
        this.fichas = fichas;
        this.sedes = sedes;
        this.reloj = reloj;
    }

    public Perfil obtener(String socioId) {
        Socio socio = socios.porId(socioId).orElseThrow(NoEncontradoException::new);
        Ficha ficha = fichas.delSocio(socioId).orElse(Ficha.VACIA);
        LocalDate hoy = LocalDate.now(reloj);
        boolean vigente = socio.getFechaInicio() != null && socio.getFechaFin() != null
                && !hoy.isBefore(socio.getFechaInicio()) && !hoy.isAfter(socio.getFechaFin());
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
                socio.getFechaFin(),
                vigente,
                ficha.fechaNacimiento(),
                ficha.fechaNacimiento() == null ? null : ReglasFicha.edad(ficha.fechaNacimiento(), hoy),
                ficha.pesoKg(),
                ficha.alturaCm(),
                ReglasFicha.imc(ficha.pesoKg(), ficha.alturaCm()),
                ficha.objetivo(),
                ficha.alergias(),
                ficha.foto() == null ? null
                        : "data:" + ficha.fotoTipo() + ";base64," + Base64.getEncoder().encodeToString(ficha.foto()));
    }

    /** Guarda todo el formulario: el teléfono y la ficha. Un dato vacío se quita. */
    public Perfil actualizar(String socioId, CambiosPerfil cambios) {
        socios.porId(socioId).orElseThrow(NoEncontradoException::new);
        LocalDate hoy = LocalDate.now(reloj);
        Map<String, List<String>> errores = new LinkedHashMap<>();
        String telefono = ReglasPerfil.limpiarTelefono(cambios.telefono());
        if (!ReglasPerfil.telefonoValido(telefono)) {
            errores.put("telefono", List.of("El teléfono debe tener 9 dígitos."));
        }
        LocalDate nacimiento = cambios.fechaNacimiento();
        if (nacimiento != null) {
            int edad = nacimiento.isAfter(hoy) ? -1 : ReglasFicha.edad(nacimiento, hoy);
            if (edad < ReglasFicha.EDAD_MINIMA || edad > ReglasFicha.EDAD_MAXIMA) {
                errores.put("fecha_nacimiento", List.of("Revisa tu fecha de nacimiento."));
            }
        }
        Double peso = cambios.pesoKg() == null ? null : Math.round(cambios.pesoKg() * 10) / 10.0;
        if (peso != null && (peso < ReglasFicha.PESO_MINIMO || peso > ReglasFicha.PESO_MAXIMO)) {
            errores.put("peso_kg", List.of("Ingresa tu peso en kilos (entre 25 y 300)."));
        }
        Integer altura = cambios.alturaCm();
        if (altura != null && (altura < ReglasFicha.ALTURA_MINIMA || altura > ReglasFicha.ALTURA_MAXIMA)) {
            errores.put("altura_cm", List.of("Ingresa tu altura en centímetros (entre 100 y 250)."));
        }
        String objetivo = ReglasFicha.limpiarTexto(cambios.objetivo());
        if (objetivo != null && !ReglasFicha.OBJETIVOS.contains(objetivo)) {
            errores.put("objetivo", List.of("Elige uno de los objetivos."));
        }
        String alergias = ReglasFicha.limpiarTexto(cambios.alergias());
        if (alergias != null && alergias.length() > ReglasFicha.LARGO_ALERGIAS) {
            errores.put("alergias", List.of("Escribe como máximo " + ReglasFicha.LARGO_ALERGIAS + " caracteres."));
        }
        if (!errores.isEmpty()) {
            throw new DatosInvalidosException(errores);
        }
        Instant ahora = Instant.now(reloj);
        socios.actualizarTelefono(socioId, telefono, ahora);
        Ficha ficha = fichas.delSocio(socioId).orElse(Ficha.VACIA);
        fichas.guardar(socioId, ficha.conDatos(nacimiento, peso, altura, objetivo, alergias), ahora);
        return obtener(socioId);
    }

    @Override
    public void completar(String socioId, FichaSocio leidos) {
        if (leidos == null || socios.porId(socioId).isEmpty()) {
            return;
        }
        LocalDate hoy = LocalDate.now(reloj);
        Ficha ficha = fichas.delSocio(socioId).orElse(Ficha.VACIA);
        LocalDate nacimiento = ficha.fechaNacimiento();
        if (nacimiento == null && leidos.fechaNacimiento() != null && !leidos.fechaNacimiento().isAfter(hoy)) {
            int edad = ReglasFicha.edad(leidos.fechaNacimiento(), hoy);
            nacimiento = edad >= ReglasFicha.EDAD_MINIMA && edad <= ReglasFicha.EDAD_MAXIMA ? leidos.fechaNacimiento()
                    : null;
        }
        Double peso = ficha.pesoKg();
        if (peso == null && leidos.pesoKg() != null && leidos.pesoKg() >= ReglasFicha.PESO_MINIMO
                && leidos.pesoKg() <= ReglasFicha.PESO_MAXIMO) {
            peso = Math.round(leidos.pesoKg() * 10) / 10.0;
        }
        Integer altura = ficha.alturaCm();
        if (altura == null && leidos.alturaCm() != null && leidos.alturaCm() >= ReglasFicha.ALTURA_MINIMA
                && leidos.alturaCm() <= ReglasFicha.ALTURA_MAXIMA) {
            altura = leidos.alturaCm();
        }
        String alergias = ficha.alergias();
        String leidas = ReglasFicha.limpiarTexto(leidos.alergias());
        if (alergias == null && leidas != null && leidas.length() <= ReglasFicha.LARGO_ALERGIAS) {
            alergias = leidas;
        }
        Ficha completa = ficha.conDatos(nacimiento, peso, altura, ficha.objetivo(), alergias);
        if (!completa.equals(ficha)) {
            fichas.guardar(socioId, completa, Instant.now(reloj));
        }
    }

    /** Su foto (JPG, PNG o WebP de hasta 1 MB; la app la reduce antes). null la quita. */
    public Perfil cambiarFoto(String socioId, byte[] foto) {
        socios.porId(socioId).orElseThrow(NoEncontradoException::new);
        String tipo = null;
        if (foto != null) {
            tipo = ReglasFicha.tipoFoto(foto);
            if (tipo == null) {
                throw new DatosInvalidosException(CAMPO_FOTO, "Elige una foto JPG, PNG o WebP.");
            }
            if (foto.length > ReglasFicha.MAXIMO_BYTES_FOTO) {
                throw new DatosInvalidosException(CAMPO_FOTO, "La foto pesa más de 1 MB.");
            }
        }
        Ficha ficha = fichas.delSocio(socioId).orElse(Ficha.VACIA);
        fichas.guardar(socioId, ficha.conFoto(tipo, foto), Instant.now(reloj));
        return obtener(socioId);
    }
}
