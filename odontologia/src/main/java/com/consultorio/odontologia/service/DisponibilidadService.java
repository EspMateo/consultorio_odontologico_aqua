package com.consultorio.odontologia.service;

import com.consultorio.odontologia.entity.Cita;
import com.consultorio.odontologia.entity.HorarioAtencion;
import com.consultorio.odontologia.entity.Usuario;
import com.consultorio.odontologia.repository.CitaRepository;
import com.consultorio.odontologia.repository.HorarioAtencionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * Calcula los turnos libres de un doctor a partir de sus horarios de atención
 * y las citas que ya tiene agendadas.
 */
@Service
public class DisponibilidadService {

    @Autowired
    private HorarioAtencionRepository horarioRepository;

    @Autowired
    private CitaRepository citaRepository;

    // El servidor (Railway) corre en UTC: "hoy" y "ahora" se calculan en la zona del consultorio
    @Value("${app.zona-horaria:America/Montevideo}")
    private String zonaHoraria;

    // No se ofrecen turnos que empiecen dentro de este margen
    @Value("${app.agenda.anticipacion-minutos:60}")
    private int anticipacionMinutos;

    public LocalDateTime ahora() {
        return LocalDateTime.now(ZoneId.of(zonaHoraria));
    }

    public List<Usuario> doctoresConAgenda() {
        return horarioRepository.findDoctoresConHorario();
    }

    public List<LocalTime> turnosLibres(Long usuarioId, LocalDate fecha) {
        return turnosLibres(usuarioId, fecha, anticipacionMinutos, null);
    }

    /**
     * Turnos libres de la agenda. anticipacion: minutos desde ahora que ya no se
     * ofrecen (el bot usa un margen; la app, 0). excluirCitaId: la cita que se está
     * editando no ocupa su propio turno.
     */
    public List<LocalTime> turnosLibres(Long usuarioId, LocalDate fecha, int anticipacion, Long excluirCitaId) {
        LocalDateTime limite = ahora().plusMinutes(anticipacion);
        if (fecha.isBefore(limite.toLocalDate())) {
            return List.of();
        }

        List<HorarioAtencion> horarios = horarioRepository.findByUsuarioIdAndDiaSemana(usuarioId, fecha.getDayOfWeek());
        if (horarios.isEmpty()) {
            return List.of();
        }
        List<Cita> citas = citaRepository.findByUsuarioIdAndFecha(usuarioId, fecha).stream()
                .filter(c -> excluirCitaId == null || !c.getId().equals(excluirCitaId))
                .toList();

        TreeSet<LocalTime> libres = new TreeSet<>();
        for (HorarioAtencion horario : horarios) {
            int duracion = horario.getDuracionMinutos();
            LocalTime turno = horario.getHoraInicio();
            // plusMinutes da la vuelta a medianoche: se corta si el fin queda "antes" del inicio
            while (!turno.plusMinutes(duracion).isAfter(horario.getHoraFin())
                    && turno.plusMinutes(duracion).isAfter(turno)) {
                boolean yaPaso = !LocalDateTime.of(fecha, turno).isAfter(limite);
                if (!yaPaso && !seSuperpone(turno, duracion, citas)) {
                    libres.add(turno);
                }
                turno = turno.plusMinutes(duracion);
            }
        }
        return new ArrayList<>(libres);
    }

    public boolean estaLibre(Long usuarioId, LocalDate fecha, LocalTime hora) {
        return turnosLibres(usuarioId, fecha).contains(hora);
    }

    /**
     * Próximas fechas (desde hoy) con al menos un turno libre, buscando hasta diasBusqueda días adelante.
     */
    public List<LocalDate> proximasFechasConTurnos(Long usuarioId, int maxFechas, int diasBusqueda) {
        List<LocalDate> fechas = new ArrayList<>();
        LocalDate hoy = ahora().toLocalDate();
        for (int i = 0; i < diasBusqueda && fechas.size() < maxFechas; i++) {
            LocalDate fecha = hoy.plusDays(i);
            if (!turnosLibres(usuarioId, fecha).isEmpty()) {
                fechas.add(fecha);
            }
        }
        return fechas;
    }

    /**
     * true si una cita a esa hora pisa otra del mismo doctor ese día. Cada cita
     * ocupa la duración del turno de sus horarios de atención (30 min si no tiene).
     */
    public boolean haySuperposicion(Long usuarioId, LocalDate fecha, LocalTime hora, Long excluirCitaId) {
        int duracion = horarioRepository.findByUsuarioIdAndDiaSemana(usuarioId, fecha.getDayOfWeek()).stream()
                .map(HorarioAtencion::getDuracionMinutos)
                .findFirst().orElse(DURACION_POR_DEFECTO);
        List<Cita> citas = citaRepository.findByUsuarioIdAndFecha(usuarioId, fecha).stream()
                .filter(c -> excluirCitaId == null || !c.getId().equals(excluirCitaId))
                .toList();
        return seSuperpone(hora, duracion, citas);
    }

    private static final int DURACION_POR_DEFECTO = 30;

    // Las citas no guardan duración: se asume que ocupan lo mismo que un turno de la franja
    private boolean seSuperpone(LocalTime turno, int duracion, List<Cita> citas) {
        LocalTime finTurno = turno.plusMinutes(duracion);
        for (Cita cita : citas) {
            LocalTime inicioCita = cita.getHora();
            LocalTime finCita = inicioCita.plusMinutes(duracion);
            if (inicioCita.isBefore(finTurno) && turno.isBefore(finCita)) {
                return true;
            }
        }
        return false;
    }
}
