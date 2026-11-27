package com.consultorio.odontologia.service;

import com.consultorio.odontologia.entity.MensajeWhatsappProcesado;
import com.consultorio.odontologia.repository.MensajeWhatsappProcesadoRepository;
import com.consultorio.odontologia.service.BotAgendaService.MensajeEntrante;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Procesa en segundo plano los webhooks de Meta, así el controller responde
 * 200 al instante. Corre en un executor de un solo hilo (WhatsappConfig):
 * los mensajes se atienden en orden y de a uno.
 */
@Service
public class WhatsappWebhookProcessor {

    private static final Logger log = LoggerFactory.getLogger(WhatsappWebhookProcessor.class);

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MensajeWhatsappProcesadoRepository procesadosRepository;

    @Autowired
    private BotAgendaService bot;

    @Autowired
    private DisponibilidadService disponibilidad;

    @Async("whatsappExecutor")
    public void procesar(String cuerpo) {
        JsonNode raiz;
        try {
            raiz = objectMapper.readTree(cuerpo);
        } catch (Exception e) {
            log.warn("Webhook de WhatsApp con JSON inválido");
            return;
        }

        for (JsonNode entry : raiz.path("entry")) {
            for (JsonNode change : entry.path("changes")) {
                JsonNode value = change.path("value");
                String nombrePerfil = value.path("contacts").path(0).path("profile").path("name").asText("");
                // "statuses" (entregado/leído) no traen "messages" y se ignoran
                for (JsonNode mensaje : value.path("messages")) {
                    procesarMensaje(mensaje, nombrePerfil);
                }
            }
        }
    }

    private void procesarMensaje(JsonNode mensaje, String nombrePerfil) {
        String wamid = mensaje.path("id").asText("");
        if (wamid.isEmpty() || procesadosRepository.existsByWamid(wamid)) {
            return;
        }
        procesadosRepository.save(new MensajeWhatsappProcesado(wamid, disponibilidad.ahora()));

        String texto = null;
        String seleccion = null;
        switch (mensaje.path("type").asText()) {
            case "text" -> texto = mensaje.path("text").path("body").asText();
            case "interactive" -> {
                JsonNode interactive = mensaje.path("interactive");
                JsonNode respuesta = interactive.has("button_reply")
                        ? interactive.path("button_reply")
                        : interactive.path("list_reply");
                seleccion = respuesta.path("id").asText(null);
                texto = respuesta.path("title").asText(null);
            }
            case "button" -> {
                seleccion = mensaje.path("button").path("payload").asText(null);
                texto = mensaje.path("button").path("text").asText(null);
            }
            default -> {
                // audio, imagen, sticker, etc.: el bot responde como a un texto vacío
            }
        }

        try {
            bot.procesar(new MensajeEntrante(mensaje.path("from").asText(), nombrePerfil, texto, seleccion));
        } catch (RuntimeException e) {
            log.error("Error procesando mensaje de WhatsApp {}", wamid, e);
        }
    }

    // Los reintentos de Meta llegan en minutos: alcanza con recordar los ids unos días
    @Scheduled(cron = "0 30 4 * * *")
    public void limpiarProcesados() {
        procesadosRepository.borrarAnterioresA(disponibilidad.ahora().minusDays(3));
    }
}
