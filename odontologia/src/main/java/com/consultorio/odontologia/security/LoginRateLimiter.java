package com.consultorio.odontologia.security;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bloquea temporalmente el login después de varios intentos fallidos, para
 * frenar ataques de fuerza bruta. Hay dos contadores independientes:
 * - por email: 3 fallos seguidos -> 1 minuto de bloqueo para esa cuenta
 * - por IP: 10 fallos -> 1 minuto de bloqueo para esa IP (frena que se pruebe
 *   la misma contraseña contra muchos emails distintos)
 *
 * Se guarda en memoria (por instancia del backend). Si en algún momento el
 * backend corre en más de una instancia a la vez, conviene mover esto a Redis
 * para que el límite se comparta entre todas.
 */
@Component
public class LoginRateLimiter {

    private static final int MAX_INTENTOS_EMAIL = 3;
    private static final int MAX_INTENTOS_IP = 10;
    private static final Duration BLOQUEO = Duration.ofMinutes(1);
    // Fallos más viejos que esto ya no cuentan para el próximo bloqueo
    private static final Duration OLVIDO = Duration.ofMinutes(15);

    private static class Intentos {
        int fallidos = 0;
        Instant ultimoFallo = Instant.now();
        Instant bloqueadoHasta = null;
    }

    private final ConcurrentHashMap<String, Intentos> registro = new ConcurrentHashMap<>();

    /**
     * Segundos que faltan para poder volver a intentar (0 si no está bloqueado).
     */
    public long segundosDeBloqueo(String email, String ip) {
        return Math.max(segundosRestantes(claveEmail(email)), segundosRestantes(claveIp(ip)));
    }

    public void registrarIntentoFallido(String email, String ip) {
        registrarFallo(claveEmail(email), MAX_INTENTOS_EMAIL);
        registrarFallo(claveIp(ip), MAX_INTENTOS_IP);
    }

    public void registrarLoginExitoso(String email) {
        registro.remove(claveEmail(email));
    }

    private long segundosRestantes(String clave) {
        Intentos intentos = registro.get(clave);
        if (intentos == null || intentos.bloqueadoHasta == null) {
            return 0;
        }
        long segundos = Instant.now().until(intentos.bloqueadoHasta, ChronoUnit.SECONDS);
        if (segundos <= 0) {
            registro.remove(clave);
            return 0;
        }
        return segundos;
    }

    private void registrarFallo(String clave, int maximo) {
        registro.compute(clave, (k, intentos) -> {
            Instant ahora = Instant.now();
            if (intentos == null || intentos.ultimoFallo.plus(OLVIDO).isBefore(ahora)) {
                intentos = new Intentos();
            }
            intentos.fallidos++;
            intentos.ultimoFallo = ahora;
            if (intentos.fallidos >= maximo) {
                intentos.bloqueadoHasta = ahora.plus(BLOQUEO);
            }
            return intentos;
        });
    }

    // Limpieza periódica para que el mapa no crezca sin límite
    @Scheduled(fixedDelay = 300_000)
    public void limpiar() {
        Instant ahora = Instant.now();
        registro.entrySet().removeIf(e -> {
            Intentos i = e.getValue();
            boolean bloqueoVencido = i.bloqueadoHasta == null || i.bloqueadoHasta.isBefore(ahora);
            return bloqueoVencido && i.ultimoFallo.plus(OLVIDO).isBefore(ahora);
        });
    }

    private String claveEmail(String email) {
        return "email:" + (email == null ? "" : email.trim().toLowerCase());
    }

    private String claveIp(String ip) {
        return "ip:" + (ip == null ? "" : ip);
    }
}
