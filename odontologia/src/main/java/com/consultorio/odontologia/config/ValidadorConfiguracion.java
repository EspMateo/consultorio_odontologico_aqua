package com.consultorio.odontologia.config;

import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.env.ConfigurableEnvironment;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Corta el arranque si falta algún secreto obligatorio, con un mensaje que dice
 * cuáles faltan. Los secretos vienen solo de variables de entorno (ver .env.example):
 * en el repo no hay ningún valor real ni valor por defecto.
 */
public class ValidadorConfiguracion implements ApplicationListener<ApplicationEnvironmentPreparedEvent> {

    /** propiedad -> variable de entorno que la alimenta */
    private static final Map<String, String> OBLIGATORIAS = new LinkedHashMap<>();

    static {
        OBLIGATORIAS.put("spring.datasource.url", "DB_URL");
        OBLIGATORIAS.put("spring.datasource.username", "DB_USERNAME");
        OBLIGATORIAS.put("spring.datasource.password", "DB_PASSWORD");
        OBLIGATORIAS.put("jwt.secret", "JWT_SECRET");
        OBLIGATORIAS.put("spring.mail.username", "MAIL_USERNAME");
        OBLIGATORIAS.put("spring.mail.password", "MAIL_PASSWORD");
        OBLIGATORIAS.put("app.whatsapp.verify-token", "WHATSAPP_VERIFY_TOKEN");
        OBLIGATORIAS.put("app.whatsapp.access-token", "WHATSAPP_ACCESS_TOKEN");
        OBLIGATORIAS.put("app.whatsapp.phone-number-id", "WHATSAPP_PHONE_NUMBER_ID");
        OBLIGATORIAS.put("app.whatsapp.app-secret", "WHATSAPP_APP_SECRET");
    }

    @Override
    public void onApplicationEvent(ApplicationEnvironmentPreparedEvent event) {
        ConfigurableEnvironment env = event.getEnvironment();
        List<String> faltantes = new ArrayList<>();
        OBLIGATORIAS.forEach((propiedad, variable) -> {
            String valor;
            try {
                valor = env.getProperty(propiedad);
            } catch (IllegalArgumentException placeholderSinResolver) {
                valor = null;
            }
            if (valor == null || valor.isBlank()) {
                faltantes.add(variable);
            }
        });
        if (!faltantes.isEmpty()) {
            throw new IllegalStateException("Faltan variables de entorno obligatorias: "
                    + String.join(", ", faltantes) + ". Ver .env.example y SETUP_GUIDE.md.");
        }
    }
}
