package com.pikafit.usuario.correo.infrastructure;

import com.pikafit.usuario.correo.api.CorreoCodigo;
import com.pikafit.usuario.correo.api.EnvioCorreo;
import com.pikafit.usuario.shared.exception.ServicioNoDisponibleException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

/**
 * Envía por SMTP o, en modo consola, deja el código en el registro (solo desarrollo). Con EMAIL_ENABLED=False no
 * envía nada. Nunca registra el código en modo SMTP.
 */
@Service
@EnableConfigurationProperties(PropiedadesCorreo.class)
class EnvioCorreoService implements EnvioCorreo {

    private static final Logger REGISTRO = LoggerFactory.getLogger(EnvioCorreoService.class);

    private final PropiedadesCorreo propiedades;
    private final ObjectProvider<JavaMailSender> servidor;
    private final PlantillaCodigo plantilla;

    EnvioCorreoService(PropiedadesCorreo propiedades, ObjectProvider<JavaMailSender> servidor,
                       PlantillaCodigo plantilla) {
        this.propiedades = propiedades;
        this.servidor = servidor;
        this.plantilla = plantilla;
    }

    @Override
    public void enviarCodigo(CorreoCodigo correo) {
        if (!propiedades.habilitado()) {
            REGISTRO.info("Envío de correos desactivado: no se envió el correo {} a {}", correo.tipo(),
                    correo.destino());
            return;
        }
        if (!propiedades.porSmtp()) {
            REGISTRO.info("[correo consola] {} para {}: código {}", correo.tipo(), correo.destino(), correo.codigo());
            return;
        }
        JavaMailSender smtp = servidor.getIfAvailable();
        if (smtp == null) {
            REGISTRO.error("EMAIL_MODO=smtp pero falta EMAIL_HOST: no se pudo enviar el correo a {}", correo.destino());
            throw new ServicioNoDisponibleException();
        }
        try {
            var mensaje = smtp.createMimeMessage();
            MimeMessageHelper ayudante = new MimeMessageHelper(mensaje, true, StandardCharsets.UTF_8.name());
            ayudante.setFrom(propiedades.remitente());
            // Message-ID con el dominio del remitente: el que inventa JavaMail lleva el nombre del contenedor y los
            // filtros de correo lo toman como señal de spam. Spring respeta el que se fija aquí.
            mensaje.setHeader("Message-ID", idMensaje(propiedades.remitente()));
            ayudante.setTo(correo.destino());
            ayudante.setSubject(plantilla.asunto(correo));
            ayudante.setText(plantilla.texto(correo), plantilla.html(correo));
            ayudante.addInline("logo", new ClassPathResource("correos/logo.png"), "image/png");
            ayudante.addInline("ilustracion", new ClassPathResource("correos/ilustracion_seguridad.png"), "image/png");
            smtp.send(mensaje);
        } catch (MessagingException | MailException error) {
            REGISTRO.error("No se pudo enviar el correo {} a {}", correo.tipo(), correo.destino(), error);
            throw new ServicioNoDisponibleException();
        }
    }

    /** "<uuid@dominio-del-remitente>"; si el remitente no se puede leer, usa pikafit.pe. */
    static String idMensaje(String remitente) {
        String dominio = "pikafit.pe";
        try {
            String direccion = new InternetAddress(remitente).getAddress();
            int arroba = direccion.lastIndexOf('@');
            if (arroba > 0 && arroba < direccion.length() - 1) {
                dominio = direccion.substring(arroba + 1);
            }
        } catch (AddressException error) {
            REGISTRO.warn("El remitente de los correos no es una dirección válida");
        }
        return "<" + UUID.randomUUID() + "@" + dominio + ">";
    }
}
