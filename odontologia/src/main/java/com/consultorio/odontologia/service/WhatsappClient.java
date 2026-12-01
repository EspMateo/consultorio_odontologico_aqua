package com.consultorio.odontologia.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Envía mensajes por la WhatsApp Cloud API de Meta.
 * Límites de Meta: botones (máx. 3, título 20 caracteres) y listas
 * (máx. 10 filas, título 24 caracteres, descripción 72).
 */
@Component
public class WhatsappClient {

    private static final Logger log = LoggerFactory.getLogger(WhatsappClient.class);

    public record Opcion(String id, String titulo, String descripcion) {
        public Opcion(String id, String titulo) {
            this(id, titulo, null);
        }
    }

    private final RestClient http = RestClient.builder().baseUrl("https://graph.facebook.com").build();

    @Value("${app.whatsapp.access-token:}")
    private String accessToken;

    @Value("${app.whatsapp.phone-number-id:}")
    private String phoneNumberId;

    @Value("${app.whatsapp.api-version:v21.0}")
    private String apiVersion;

    public void enviarTexto(String telefono, String texto) {
        enviar(telefono, "text", Map.of("body", recortar(texto, 4096)));
    }

    public void enviarBotones(String telefono, String texto, List<Opcion> botones) {
        List<Map<String, Object>> buttons = botones.stream().limit(3)
                .map(b -> Map.<String, Object>of("type", "reply",
                        "reply", Map.of("id", b.id(), "title", recortar(b.titulo(), 20))))
                .toList();
        enviar(telefono, "interactive", Map.of(
                "type", "button",
                "body", Map.of("text", recortar(texto, 1024)),
                "action", Map.of("buttons", buttons)));
    }

    public void enviarLista(String telefono, String texto, String textoBoton, List<Opcion> filas) {
        List<Map<String, Object>> rows = filas.stream().limit(10)
                .map(f -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", f.id());
                    row.put("title", recortar(f.titulo(), 24));
                    if (f.descripcion() != null) {
                        row.put("description", recortar(f.descripcion(), 72));
                    }
                    return row;
                })
                .toList();
        enviar(telefono, "interactive", Map.of(
                "type", "list",
                "body", Map.of("text", recortar(texto, 4096)),
                "action", Map.of(
                        "button", recortar(textoBoton, 20),
                        "sections", List.of(Map.of("title", recortar(textoBoton, 24), "rows", rows)))));
    }

    /**
     * Mensaje con plantilla aprobada por Meta (obligatorio para escribirle a
     * alguien que no habló con el bot en las últimas 24 h).
     * @return true si Meta lo aceptó (o si WhatsApp no está configurado, en local)
     */
    public boolean enviarPlantilla(String telefono, String nombre, String idioma, List<String> parametros) {
        List<Map<String, Object>> params = parametros.stream()
                .map(p -> Map.<String, Object>of("type", "text", "text", p))
                .toList();
        return enviar(telefono, "template", Map.of(
                "name", nombre,
                "language", Map.of("code", idioma),
                "components", List.of(Map.of("type", "body", "parameters", params))));
    }

    private boolean enviar(String telefono, String tipo, Map<String, Object> contenido) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("messaging_product", "whatsapp");
        body.put("to", telefono);
        body.put("type", tipo);
        body.put(tipo, contenido);
        // Sin credenciales (desarrollo local) el mensaje solo se escribe en el log
        if (accessToken.isBlank() || phoneNumberId.isBlank()) {
            log.info("[WhatsApp sin configurar] mensaje a {}: {}", telefono, contenido);
            return true;
        }
        try {
            http.post()
                    .uri("/{version}/{phoneNumberId}/messages", apiVersion, phoneNumberId)
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
            return true;
        } catch (RestClientException e) {
            log.error("Error enviando mensaje de WhatsApp a {}: {}", telefono, e.getMessage());
            return false;
        }
    }

    private static String recortar(String texto, int max) {
        return texto.length() <= max ? texto : texto.substring(0, max - 1) + "…";
    }
}
