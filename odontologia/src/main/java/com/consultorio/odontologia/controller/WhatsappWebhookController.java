package com.consultorio.odontologia.controller;

import com.consultorio.odontologia.service.WhatsappWebhookProcessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * Webhook que llama Meta (WhatsApp Cloud API). Es público en SecurityConfig:
 * el GET se valida con el verify token y el POST con la firma HMAC del app secret.
 */
@RestController
@RequestMapping("/api/whatsapp/webhook")
public class WhatsappWebhookController {

    private static final Logger log = LoggerFactory.getLogger(WhatsappWebhookController.class);

    @Autowired
    private WhatsappWebhookProcessor processor;

    @Value("${app.whatsapp.verify-token:}")
    private String verifyToken;

    @Value("${app.whatsapp.app-secret:}")
    private String appSecret;

    // Verificación que hace Meta al configurar el webhook en el panel de la app
    @GetMapping
    public ResponseEntity<String> verificar(@RequestParam(name = "hub.mode", required = false) String modo,
                                            @RequestParam(name = "hub.verify_token", required = false) String token,
                                            @RequestParam(name = "hub.challenge", required = false) String challenge) {
        if ("subscribe".equals(modo) && !verifyToken.isBlank() && verifyToken.equals(token)) {
            return ResponseEntity.ok(challenge);
        }
        return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }

    @PostMapping
    public ResponseEntity<Void> recibir(@RequestHeader(name = "X-Hub-Signature-256", required = false) String firma,
                                        @RequestBody byte[] cuerpo) {
        // La firma se calcula sobre los bytes crudos, antes de cualquier conversión
        if (!firmaValida(firma, cuerpo)) {
            log.warn("Webhook de WhatsApp con firma inválida o WHATSAPP_APP_SECRET sin configurar");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        processor.procesar(new String(cuerpo, StandardCharsets.UTF_8));
        return ResponseEntity.ok().build();
    }

    private boolean firmaValida(String firma, byte[] cuerpo) {
        if (appSecret.isBlank() || firma == null || !firma.startsWith("sha256=")) {
            return false;
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(appSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String esperada = HexFormat.of().formatHex(mac.doFinal(cuerpo));
            return MessageDigest.isEqual(
                    esperada.getBytes(StandardCharsets.UTF_8),
                    firma.substring("sha256=".length()).getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            return false;
        }
    }
}
