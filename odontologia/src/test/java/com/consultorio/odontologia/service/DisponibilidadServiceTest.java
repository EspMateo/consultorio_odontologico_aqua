package com.consultorio.odontologia.service;

import com.consultorio.odontologia.entity.Cita;
import com.consultorio.odontologia.entity.HorarioAtencion;
import com.consultorio.odontologia.repository.CitaRepository;
import com.consultorio.odontologia.repository.HorarioAtencionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DisponibilidadServiceTest {

    @Mock
    private HorarioAtencionRepository horarioRepository;

    @Mock
    private CitaRepository citaRepository;

    @InjectMocks
    private DisponibilidadService service;

    private final LocalDate fecha = LocalDate.now().plusDays(7);

    @BeforeEach
    void configurar() {
        ReflectionTestUtils.setField(service, "zonaHoraria", "America/Montevideo");
        ReflectionTestUtils.setField(service, "anticipacionMinutos", 60);
    }

    private HorarioAtencion horario(String inicio, String fin, int duracion) {
        HorarioAtencion h = new HorarioAtencion();
        h.setDiaSemana(fecha.getDayOfWeek());
        h.setHoraInicio(LocalTime.parse(inicio));
        h.setHoraFin(LocalTime.parse(fin));
        h.setDuracionMinutos(duracion);
        return h;
    }

    private Cita cita(String hora) {
        Cita c = new Cita();
        c.setFecha(fecha);
        c.setHora(LocalTime.parse(hora));
        return c;
    }

    @Test
    void generaTurnosDeLaFranjaSinPasarseDelFin() {
        when(horarioRepository.findByUsuarioIdAndDiaSemana(1L, fecha.getDayOfWeek()))
                .thenReturn(List.of(horario("09:00", "10:45", 30)));
        when(citaRepository.findByUsuarioIdAndFecha(1L, fecha)).thenReturn(List.of());

        assertThat(service.turnosLibres(1L, fecha)).containsExactly(
                LocalTime.of(9, 0), LocalTime.of(9, 30), LocalTime.of(10, 0));
    }

    @Test
    void sacaLosTurnosOcupadosAunqueLaCitaNoEsteAlineada() {
        when(horarioRepository.findByUsuarioIdAndDiaSemana(1L, fecha.getDayOfWeek()))
                .thenReturn(List.of(horario("09:00", "11:00", 30)));
        when(citaRepository.findByUsuarioIdAndFecha(1L, fecha)).thenReturn(List.of(cita("09:00"), cita("10:15")));

        assertThat(service.turnosLibres(1L, fecha)).containsExactly(LocalTime.of(9, 30));
    }

    @Test
    void variasFranjasElMismoDiaSalenOrdenadas() {
        when(horarioRepository.findByUsuarioIdAndDiaSemana(1L, fecha.getDayOfWeek()))
                .thenReturn(List.of(horario("15:00", "16:00", 30), horario("09:00", "10:00", 30)));
        when(citaRepository.findByUsuarioIdAndFecha(1L, fecha)).thenReturn(List.of());

        assertThat(service.turnosLibres(1L, fecha)).containsExactly(
                LocalTime.of(9, 0), LocalTime.of(9, 30), LocalTime.of(15, 0), LocalTime.of(15, 30));
    }

    @Test
    void franjaHastaMedianocheNoDaLaVuelta() {
        when(horarioRepository.findByUsuarioIdAndDiaSemana(1L, fecha.getDayOfWeek()))
                .thenReturn(List.of(horario("22:00", "23:59", 60)));
        when(citaRepository.findByUsuarioIdAndFecha(1L, fecha)).thenReturn(List.of());

        assertThat(service.turnosLibres(1L, fecha)).containsExactly(LocalTime.of(22, 0));
    }

    @Test
    void fechasPasadasNoTienenTurnos() {
        assertThat(service.turnosLibres(1L, LocalDate.now().minusDays(2))).isEmpty();
    }
}
