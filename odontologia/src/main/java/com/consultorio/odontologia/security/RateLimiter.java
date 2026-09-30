package com.consultorio.odontologia.security;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limitador genérico por ventana fija: permite hasta N acciones por clave dentro
 * de una ventana de tiempo. Se usa para que el registro no pueda usarse para
 * mandar mails masivos desde la cuenta del consultorio.
 */
@Component
public class RateLimiter {

    private static class Ventana {
        Instant inicio;
        Duration duracion;
        int usos;
    }

    private final ConcurrentHashMap<String, Ventana> ventanas = new ConcurrentHashMap<>();

    public boolean permitir(String clave, int maximo, Duration duracion) {
        Instant ahora = Instant.now();
        Ventana v = ventanas.compute(clave, (k, actual) -> {
            if (actual == null || actual.inicio.plus(actual.duracion).isBefore(ahora)) {
                actual = new Ventana();
                actual.inicio = ahora;
                actual.duracion = duracion;
            }
            actual.usos++;
            return actual;
        });
        return v.usos <= maximo;
    }

    @Scheduled(fixedDelay = 600_000)
    public void limpiar() {
        Instant ahora = Instant.now();
        ventanas.entrySet().removeIf(e -> e.getValue().inicio.plus(e.getValue().duracion).isBefore(ahora));
    }
}
