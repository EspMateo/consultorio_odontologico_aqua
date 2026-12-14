package com.consultorio.odontologia.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

/**
 * Envío de mails por SMTP (Gmail). Las credenciales vienen de MAIL_USERNAME y
 * MAIL_PASSWORD (contraseña de aplicación de Google). Si no están configuradas,
 * el mail no se envía y su contenido se escribe en el log, para poder probar
 * el registro en desarrollo sin una cuenta de Gmail.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final ObjectProvider<JavaMailSender> mailSender;

    @Value("${spring.mail.username:}")
    private String remitente;

    @Value("${app.mail.brevo-api-key:}")
    private String brevoApiKey;

    private final RestClient brevo = RestClient.builder().baseUrl("https://api.brevo.com").build();

    public EmailService(ObjectProvider<JavaMailSender> mailSender) {
        this.mailSender = mailSender;
    }

    /**
     * Envía el mail; si falla lanza ErrorNegocio para que el usuario se entere.
     */
    public void enviar(String destinatario, String asunto, String cuerpo) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null || remitente == null || remitente.isBlank()) {
            log.warn("Mail NO enviado (MAIL_USERNAME/MAIL_PASSWORD sin configurar). Para: {} | Asunto: {}\n{}",
                    destinatario, asunto, cuerpo);
            return;
        }
        // Railway (plan Hobby) bloquea SMTP: en producción se manda por la API HTTPS de Brevo
        if (!brevoApiKey.isBlank()) {
            enviarPorBrevo(destinatario, asunto, cuerpo);
            return;
        }
        try {
            SimpleMailMessage mensaje = new SimpleMailMessage();
            mensaje.setFrom(remitente);
            mensaje.setTo(destinatario);
            mensaje.setSubject(asunto);
            mensaje.setText(cuerpo);
            sender.send(mensaje);
        } catch (MailException e) {
            log.error("No se pudo enviar el mail a {}", destinatario, e);
            throw new ErrorNegocio(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo enviar el mail. Probá de nuevo en unos minutos.");
        }
    }

    private void enviarPorBrevo(String destinatario, String asunto, String cuerpo) {
        try {
            brevo.post()
                    .uri("/v3/smtp/email")
                    .header("api-key", brevoApiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "sender", Map.of("email", remitente),
                            "to", List.of(Map.of("email", destinatario)),
                            "subject", asunto,
                            "textContent", cuerpo))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            log.error("No se pudo enviar el mail por Brevo a {}: {}", destinatario, e.getMessage());
            throw new ErrorNegocio(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo enviar el mail. Probá de nuevo en unos minutos.");
        }
    }

    /**
     * Para avisos no críticos: si el envío falla solo se registra en el log.
     */
    public void enviarSinFallar(String destinatario, String asunto, String cuerpo) {
        try {
            enviar(destinatario, asunto, cuerpo);
        } catch (ErrorNegocio e) {
            // ya quedó logueado en enviar()
        }
    }
}
