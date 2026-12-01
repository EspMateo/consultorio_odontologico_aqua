package com.consultorio.odontologia.service;

import com.consultorio.odontologia.dto.CitaDTO;
import com.consultorio.odontologia.entity.Cita;
import com.consultorio.odontologia.entity.Paciente;
import com.consultorio.odontologia.entity.Usuario;
import com.consultorio.odontologia.repository.CitaRepository;
import com.consultorio.odontologia.repository.HistoriaClinicaRepository;
import com.consultorio.odontologia.repository.PacienteRepository;
import com.consultorio.odontologia.repository.UsuarioRepository;
import com.consultorio.odontologia.security.SecurityUtils;
import com.consultorio.odontologia.service.util.DTOConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CitaService {
    
    @Autowired
    private CitaRepository citaRepository;

    @Autowired
    private PacienteRepository pacienteRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private HistoriaClinicaRepository historiaClinicaRepository;

    @Autowired
    private DisponibilidadService disponibilidadService;

    private static final String MSG_OCUPADO = "Ese horario ya está ocupado por otra cita. Elegí otro turno.";

    @Value("${app.zona-horaria:America/Montevideo}")
    private String zonaHoraria;

    private static final String MSG_FECHA_PASADA = "No se pueden agendar citas en fechas u horas que ya pasaron";

    private boolean esPasado(LocalDate fecha, LocalTime hora) {
        return LocalDateTime.of(fecha, hora).isBefore(LocalDateTime.now(ZoneId.of(zonaHoraria)));
    }

    public Cita crearCita(CitaDTO citaDTO) {
        Paciente paciente = pacienteRepository.findById(citaDTO.getPaciente().getId())
                .orElseThrow(() -> new RuntimeException("Paciente no encontrado"));

        // El doctor se saca del token ya autenticado, no de lo que mande el cliente
        Long usuarioIdActual = SecurityUtils.getUsuarioIdActual();
        Usuario usuario = usuarioRepository.findById(usuarioIdActual)
                .orElseThrow(() -> new RuntimeException("Usuario autenticado no encontrado"));

        LocalDate fecha = LocalDate.parse(citaDTO.getFecha());
        LocalTime hora = LocalTime.parse(citaDTO.getHora());
        if (esPasado(fecha, hora)) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, MSG_FECHA_PASADA);
        }
        if (disponibilidadService.haySuperposicion(usuario.getId(), fecha, hora, null)) {
            throw new ErrorNegocio(HttpStatus.CONFLICT, MSG_OCUPADO);
        }

        Cita cita = new Cita();
        cita.setPaciente(paciente);
        cita.setFecha(fecha);
        cita.setHora(hora);
        cita.setMotivo(citaDTO.getMotivo());
        cita.setUsuario(usuario);

        return citaRepository.save(cita);
    }

    public List<CitaDTO> obtenerTodasLasCitas() {
        List<Cita> citas = citaRepository.findAllWithPaciente();
        return citas.stream()
                .map(DTOConverter::convertirCitaADTO)
                .collect(Collectors.toList());
    }

    public List<CitaDTO> obtenerCitasPorFecha(String fecha) {
        LocalDate fechaLocal = LocalDate.parse(fecha);
        List<Cita> citas = citaRepository.findByFechaWithPaciente(fechaLocal);
        return citas.stream()
                .map(DTOConverter::convertirCitaADTO)
                .collect(Collectors.toList());
    }

    public void eliminarCita(Long id) {
        Cita cita = citaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Cita no encontrada con ID: " + id));
        // La historia clínica de esa cita no se borra: queda como historia sin cita
        historiaClinicaRepository.findByCita_Id(id).ifPresent(h -> {
            h.setCita(null);
            historiaClinicaRepository.save(h);
        });
        citaRepository.delete(cita);
    }

    public Cita actualizarCita(Long id, CitaDTO citaDTO) {
        Cita cita = citaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Cita no encontrada con ID: " + id));

        Paciente paciente = pacienteRepository.findById(citaDTO.getPaciente().getId())
                .orElseThrow(() -> new RuntimeException("Paciente no encontrado"));

        // El doctor se saca del token ya autenticado, no de lo que mande el cliente
        Long usuarioIdActual = SecurityUtils.getUsuarioIdActual();
        Usuario usuario = usuarioRepository.findById(usuarioIdActual)
                .orElseThrow(() -> new RuntimeException("Usuario autenticado no encontrado"));

        // Una cita pasada se puede corregir sin moverla, pero no moverla al pasado
        LocalDate fecha = LocalDate.parse(citaDTO.getFecha());
        LocalTime hora = LocalTime.parse(citaDTO.getHora());
        boolean movida = !fecha.equals(cita.getFecha()) || !hora.withSecond(0).withNano(0).equals(cita.getHora().withSecond(0).withNano(0));
        if (movida && esPasado(fecha, hora)) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, MSG_FECHA_PASADA);
        }
        if (movida && disponibilidadService.haySuperposicion(usuario.getId(), fecha, hora, id)) {
            throw new ErrorNegocio(HttpStatus.CONFLICT, MSG_OCUPADO);
        }

        cita.setPaciente(paciente);
        cita.setFecha(fecha);
        cita.setHora(hora);
        cita.setMotivo(citaDTO.getMotivo());
        cita.setUsuario(usuario);
        if (movida) {
            cita.setRecordatorioEnviado(false); // nueva fecha/hora: se vuelve a recordar
        }

        return citaRepository.save(cita);
    }
}
