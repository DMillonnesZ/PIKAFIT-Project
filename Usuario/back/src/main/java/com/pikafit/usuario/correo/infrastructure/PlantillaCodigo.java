package com.pikafit.usuario.correo.infrastructure;

import com.pikafit.usuario.correo.api.CorreoCodigo;
import com.pikafit.usuario.shared.config.RelojConfig;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

/** Arma el asunto y el cuerpo (HTML y texto) del correo con el mismo diseño que los correos del panel. */
@Component
class PlantillaCodigo {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm", Locale.forLanguageTag("es-PE"));
    private static final DateTimeFormatter DIA_Y_HORA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy 'a las' HH:mm", Locale.forLanguageTag("es-PE"));
    private static final String CELDA = "<td width=\"38\" height=\"54\" align=\"center\" valign=\"middle\" "
            + "style=\"width:38px; height:54px; background-color:#eef4fe; border:1px solid #d3e2fb; "
            + "border-radius:10px; font-size:28px; font-weight:bold; color:#0f1b3d;\">%s</td>";

    private final String base = leer("correos/base.html");

    String asunto(CorreoCodigo correo) {
        return correo.tipo() == CorreoCodigo.Tipo.ACTIVACION
                ? "Activa tu cuenta de PikaFit"
                : "Código para restablecer tu contraseña de PikaFit";
    }

    String html(CorreoCodigo correo) {
        boolean activacion = correo.tipo() == CorreoCodigo.Tipo.ACTIVACION;
        String nombre = HtmlUtils.htmlEscape(correo.nombre());
        String titulo = activacion ? "Bienvenido a PikaFit" : "Restablece tu contraseña";
        String saludo = activacion
                ? "Hola <strong style=\"color:#0f1b3d;\">" + nombre + "</strong>,<br>ya eres socio de PikaFit. "
                  + "Entra a PikaFit desde la web o la app, elige <strong style=\"color:#0f1b3d;\">Activar cuenta"
                  + "</strong> e ingresa este código para crear tu contraseña."
                : "Hola <strong style=\"color:#0f1b3d;\">" + nombre + "</strong>,<br>usa este código para "
                  + "restablecer tu contraseña.";
        String vigencia = activacion
                ? "<strong style=\"color:#1a5fd0;\">El código vence el " + DIA_Y_HORA.format(enLima(correo))
                  + "</strong>.<br>Si vence, acércate a tu sede para que te envíen uno nuevo."
                : "<strong style=\"color:#1a5fd0;\">El código vence a las " + HORA.format(enLima(correo))
                  + "</strong>.<br>Si no solicitaste el cambio, ignora este mensaje: tu contraseña no cambiará.";
        StringBuilder celdas = new StringBuilder();
        correo.codigo().chars().forEach(digito -> celdas.append(String.format(CELDA, (char) digito)));
        return base
                .replace("${asunto}", asunto(correo))
                .replace("${resumen}", activacion ? "Activa tu cuenta de PikaFit con este código."
                        : "Usa este código para restablecer tu contraseña de PikaFit.")
                .replace("${etiqueta}", activacion ? "Activar<br>cuenta" : "Restablecer<br>contraseña")
                .replace("${titulo}", titulo)
                .replace("${saludo}", saludo)
                .replace("${celdas}", celdas.toString())
                .replace("${vigencia}", vigencia);
    }

    String texto(CorreoCodigo correo) {
        boolean activacion = correo.tipo() == CorreoCodigo.Tipo.ACTIVACION;
        return "Hola " + correo.nombre() + ",\n\n"
                + (activacion
                        ? "Ya eres socio de PikaFit. Entra a PikaFit desde la web o la app, elige \"Activar cuenta\" "
                          + "e ingresa este código:\n\n"
                        : "Usa este código para restablecer tu contraseña de PikaFit:\n\n")
                + correo.codigo() + "\n\n"
                + (activacion
                        ? "Vence el " + DIA_Y_HORA.format(enLima(correo)) + ". Si vence, acércate a tu sede.\n"
                        : "Vence a las " + HORA.format(enLima(correo)) + ". Si no lo pediste, ignora este correo.\n")
                + "\nEquipo PikaFit";
    }

    private static java.time.ZonedDateTime enLima(CorreoCodigo correo) {
        return correo.vence().atZone(RelojConfig.ZONA);
    }

    private static String leer(String ruta) {
        try (InputStream entrada = new ClassPathResource(ruta).getInputStream()) {
            return new String(entrada.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }
}
