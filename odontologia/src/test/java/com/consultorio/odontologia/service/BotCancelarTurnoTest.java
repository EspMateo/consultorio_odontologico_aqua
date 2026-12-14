package com.consultorio.odontologia.service;

import com.consultorio.odontologia.entity.Cita;
import com.consultorio.odontologia.entity.ConversacionWhatsapp;
import com.consultorio.odontologia.entity.EstadoConversacion;
import com.consultorio.odontologia.entity.Paciente;
import com.consultorio.odontologia.entity.Usuario;
import com.consultorio.odontologia.repository.CitaRepository;
import com.consultorio.odontologia.repository.ConversacionWhatsappRepository;
import com.consultorio.odontologia.repository.PacienteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BotCancelarTurnoTest {

    private static final String TELEFONO = "59899000000";

    @Mock private ConversacionWhatsappRepository conversacionRepository;
    @Mock private PacienteRepository pacienteRepository;
    @Mock private CitaRepository citaRepository;
    @Mock private CitaService citaService;
    @Mock private DisponibilidadService disponibilidad;
    @Mock private WhatsappClient whatsapp;

    @InjectMocks
    private BotAgendaService bot;

    private final LocalDateTime ahora = LocalDateTime.now();

    @BeforeEach
    void configurar() {
        ReflectionTestUtils.setField(bot, "telefonoContacto", "");
        ConversacionWhatsapp conv = new ConversacionWhatsapp();
        conv.setTelefono(TELEFONO);
        conv.setEstado(EstadoConversacion.MENU);
        conv.setActualizado(ahora);
        when(disponibilidad.ahora()).thenReturn(ahora);
        when(conversacionRepository.findByTelefono(TELEFONO)).thenReturn(Optional.of(conv));

        Paciente paciente = new Paciente();
        paciente.setId(1L);
        Usuario doctor = new Usuario();
        doctor.setName("Dra. Prueba");
        Cita propia = new Cita();
        propia.setId(5L);
        propia.setFecha(ahora.toLocalDate().plusDays(2));
        propia.setHora(LocalTime.of(10, 0));
        propia.setUsuario(doctor);
        when(pacienteRepository.findFirstByWhatsapp(TELEFONO)).thenReturn(Optional.of(paciente));
        when(citaRepository.findByPacienteIdAndFechaGreaterThanEqualOrderByFechaAscHoraAsc(eq(1L), any()))
                .thenReturn(List.of(propia));
    }

    private void elegir(String seleccion) {
        bot.procesar(new BotAgendaService.MensajeEntrante(TELEFONO, "Pepe", "", seleccion));
    }

    @Test
    void cancelaUnTurnoPropioAlConfirmar() {
        elegir("SI_BAJA_5");
        verify(citaService).eliminarCita(5L);
    }

    @Test
    void noCancelaUnTurnoDeOtroPaciente() {
        elegir("SI_BAJA_9");
        verify(citaService, never()).eliminarCita(anyLong());
    }

    @Test
    void noGraciasSeDespideYDespuesNoInsiste() {
        elegir("SALIR");
        verify(whatsapp).enviarTexto(eq(TELEFONO), any());
        bot.procesar(new BotAgendaService.MensajeEntrante(TELEFONO, "Pepe", "gracias", null));
        verify(whatsapp, never()).enviarBotones(any(), any(), any());
        verify(whatsapp, never()).enviarLista(any(), any(), any(), any());
    }

    @Test
    void elegirElTurnoSoloPideConfirmacion() {
        elegir("BAJA_5");
        verify(citaService, never()).eliminarCita(anyLong());
    }
}
