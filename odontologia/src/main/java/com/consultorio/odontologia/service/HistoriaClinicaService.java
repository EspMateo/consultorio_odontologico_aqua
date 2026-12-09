package com.consultorio.odontologia.service;

import com.consultorio.odontologia.dto.HistoriaClinicaDTO;

import com.consultorio.odontologia.dto.ConsultaHistoriaDTO;
import com.consultorio.odontologia.entity.Cita;
import com.consultorio.odontologia.entity.HistoriaClinica;
import com.consultorio.odontologia.entity.OrigenCita;
import com.consultorio.odontologia.entity.Paciente;
import com.consultorio.odontologia.entity.Usuario;
import com.consultorio.odontologia.repository.CitaRepository;
import com.consultorio.odontologia.repository.HistoriaClinicaRepository;
import com.consultorio.odontologia.repository.PacienteRepository;
import com.consultorio.odontologia.repository.UsuarioRepository;
import com.consultorio.odontologia.security.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional
public class HistoriaClinicaService {

    @Autowired
    private HistoriaClinicaRepository historiaClinicaRepository;

    @Autowired
    private PacienteRepository pacienteRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private CitaRepository citaRepository;

    @Value("${app.zona-horaria:America/Montevideo}")
    private String zonaHoraria;

    private LocalDateTime ahora() {
        return LocalDateTime.now(ZoneId.of(zonaHoraria));
    }

    /**
     * Consultas del paciente para elegir en la historia clínica, de la más nueva
     * a la más vieja: sus citas hasta hoy (con su historia, si ya tiene) y las
     * historias viejas que no están ligadas a ninguna cita.
     */
    @Transactional(readOnly = true)
    public List<ConsultaHistoriaDTO> listarConsultas(Long pacienteId) {
        LocalDate hoy = ahora().toLocalDate();
        List<ConsultaHistoriaDTO> consultas = new ArrayList<>();
        List<HistoriaClinica> historias = historiaClinicaRepository.findByPacienteIdOrderByFechaCreacionDesc(pacienteId);

        for (Cita cita : citaRepository.findByPacienteId(pacienteId)) {
            if (cita.getFecha().isAfter(hoy)) continue; // todavía no ocurrió
            Long historiaId = historias.stream()
                    .filter(h -> h.getCita() != null && h.getCita().getId().equals(cita.getId()))
                    .map(HistoriaClinica::getId).findFirst().orElse(null);
            consultas.add(new ConsultaHistoriaDTO(cita.getId(), cita.getFecha().toString(),
                    cita.getHora().toString().substring(0, 5), cita.getMotivo(), historiaId));
        }
        for (HistoriaClinica h : historias) {
            if (h.getCita() != null || h.getFechaCreacion() == null) continue;
            consultas.add(new ConsultaHistoriaDTO(null, h.getFechaCreacion().toLocalDate().toString(),
                    h.getFechaCreacion().toLocalTime().toString().substring(0, 5),
                    "Historia sin cita asociada", h.getId()));
        }
        consultas.sort(Comparator.comparing(ConsultaHistoriaDTO::fecha)
                .thenComparing(ConsultaHistoriaDTO::hora).reversed());
        return consultas;
    }

    /**
     * Paciente atendido sin turno: crea una cita para ahora, así la historia
     * queda ligada a una consulta y aparece en la agenda.
     */
    public ConsultaHistoriaDTO crearConsultaSinTurno(Long pacienteId, String motivo) {
        Paciente paciente = pacienteRepository.findById(pacienteId)
                .orElseThrow(() -> new IllegalArgumentException("El paciente no existe"));
        LocalDateTime ahora = ahora();
        Cita cita = new Cita();
        cita.setPaciente(paciente);
        cita.setFecha(ahora.toLocalDate());
        cita.setHora(ahora.toLocalTime().truncatedTo(ChronoUnit.MINUTES));
        cita.setMotivo(motivo != null && !motivo.isBlank() ? motivo.trim() : "Atención sin turno");
        cita.setOrigen(OrigenCita.APP);
        Long usuarioIdActual = SecurityUtils.getUsuarioIdActual();
        if (usuarioIdActual != null) {
            usuarioRepository.findById(usuarioIdActual).ifPresent(cita::setUsuario);
        }
        cita = citaRepository.save(cita);
        return new ConsultaHistoriaDTO(cita.getId(), cita.getFecha().toString(),
                cita.getHora().toString().substring(0, 5), cita.getMotivo(), null);
    }

    // Obtener todas las historias clínicas
    public List<HistoriaClinica> obtenerTodas() {
        return historiaClinicaRepository.findAll();
    }

    // Obtener historia clínica por ID
    public Optional<HistoriaClinica> obtenerPorId(Long id) {
        return historiaClinicaRepository.findById(id);
    }

    // Obtener todas las historias clínicas de un paciente
    public List<HistoriaClinica> obtenerPorPaciente(Long pacienteId) {
        return historiaClinicaRepository.findByPacienteIdOrderByFechaCreacionDesc(pacienteId);
    }

    // Obtener la historia clínica más reciente de un paciente
    public Optional<HistoriaClinica> obtenerMasReciente(Long pacienteId) {
        return historiaClinicaRepository.findFirstByPacienteIdOrderByFechaCreacionDesc(pacienteId);
    }

    // Obtener historia clínica por paciente y fecha
    public Optional<HistoriaClinica> obtenerPorPacienteYFecha(Long pacienteId, LocalDate fecha) {
        return historiaClinicaRepository.findByPacienteIdAndFecha(pacienteId, fecha);
    }

    // Obtener la historia clínica más reciente de un paciente por fecha
    public Optional<HistoriaClinica> obtenerMasRecientePorPacienteYFecha(Long pacienteId, LocalDate fecha) {
        return historiaClinicaRepository.findMostRecentByPacienteIdAndFecha(pacienteId, fecha);
    }

    // Obtener fechas disponibles para un paciente
    public List<String> obtenerFechasDisponibles(Long pacienteId) {
        return historiaClinicaRepository.findFechasDisponiblesByPacienteId(pacienteId);
    }

    // Verificar si existe historia clínica para paciente y fecha
    public boolean existeHistoriaClinica(Long pacienteId, LocalDate fecha) {
        return historiaClinicaRepository.existsByPacienteIdAndFecha(pacienteId, fecha);
    }

    // Contar historias clínicas por paciente
    public long contarPorPaciente(Long pacienteId) {
        return historiaClinicaRepository.countByPacienteId(pacienteId);
    }

    // Guardar nueva historia clínica
    public HistoriaClinica guardar(HistoriaClinica historiaClinica) {
        // Validar que el paciente existe
        if (historiaClinica.getPaciente() == null || historiaClinica.getPaciente().getId() == null) {
            throw new IllegalArgumentException("El paciente es requerido");
        }

        Optional<Paciente> paciente = pacienteRepository.findById(historiaClinica.getPaciente().getId());
        if (paciente.isEmpty()) {
            throw new IllegalArgumentException("El paciente no existe");
        }

        // El doctor se saca del token ya autenticado, no de lo que mande el cliente
        // (antes se ignoraba lo que mandaba el frontend y siempre quedaba en el usuario 1)
        Long usuarioIdActual = SecurityUtils.getUsuarioIdActual();
        if (usuarioIdActual != null) {
            Usuario usuario = usuarioRepository.findById(usuarioIdActual)
                    .orElseThrow(() -> new IllegalArgumentException("Usuario autenticado no encontrado"));
            historiaClinica.setUsuario(usuario);
        }

        // Ligar a la cita: una historia por cita; si ya existe, se actualiza esa
        if (historiaClinica.getCitaId() != null) {
            Cita cita = citaRepository.findById(historiaClinica.getCitaId())
                    .orElseThrow(() -> new IllegalArgumentException("La cita no existe"));
            if (!cita.getPaciente().getId().equals(paciente.get().getId())) {
                throw new IllegalArgumentException("La cita no corresponde a este paciente");
            }
            if (cita.getFecha().isAfter(ahora().toLocalDate())) {
                throw new IllegalArgumentException("No se puede cargar la historia de una cita que todavía no ocurrió");
            }
            Optional<HistoriaClinica> deLaCita = historiaClinicaRepository.findByCita_Id(cita.getId());
            if (deLaCita.isPresent()) {
                return actualizar(deLaCita.get().getId(), historiaClinica);
            }
            historiaClinica.setCita(cita);
        }

        historiaClinica.setTrabajoRealizado(limpiarTrabajo(historiaClinica.getTrabajoRealizado()));

        // Establecer timestamps
        historiaClinica.setFechaCreacion(LocalDateTime.now());
        historiaClinica.setFechaActualizacion(LocalDateTime.now());

        return historiaClinicaRepository.save(historiaClinica);
    }

    // Actualizar historia clínica existente
    static final int MAXIMO_TRABAJO = 5000;

    @Autowired
    private ActividadPacienteService actividadService;

    /** Historias del paciente con las áreas que tuvieron cambios el día de cada consulta. */
    public List<HistoriaClinicaDTO> listarConAreas(Long pacienteId) {
        Map<LocalDate, List<String>> areas = actividadService.areasPorFecha(pacienteId);
        return obtenerPorPaciente(pacienteId).stream().map(h -> {
            HistoriaClinicaDTO dto = new HistoriaClinicaDTO(h);
            LocalDate fecha = h.getCita() != null ? h.getCita().getFecha()
                    : h.getFechaCreacion() != null ? h.getFechaCreacion().toLocalDate() : null;
            dto.setAreasTrabajadas(fecha == null ? List.of() : areas.getOrDefault(fecha, List.of()));
            return dto;
        }).toList();
    }

    static String limpiarTrabajo(String trabajo) {
        if (trabajo == null || trabajo.isBlank()) return null;
        String limpio = trabajo.trim();
        if (limpio.length() > MAXIMO_TRABAJO) {
            throw new IllegalArgumentException("El trabajo realizado supera los " + MAXIMO_TRABAJO + " caracteres");
        }
        return limpio;
    }

    public HistoriaClinica actualizar(Long id, HistoriaClinica historiaClinica) {
        Optional<HistoriaClinica> existente = historiaClinicaRepository.findById(id);
        if (existente.isEmpty()) {
            throw new IllegalArgumentException("Historia clínica no encontrada");
        }

        HistoriaClinica actualizada = existente.get();
        
        // Actualizar campos
        actualizada.setMotivoConsulta(historiaClinica.getMotivoConsulta());
        actualizada.setCepilladoDental(historiaClinica.getCepilladoDental());
        actualizada.setCepilladoEncias(historiaClinica.getCepilladoEncias());
        actualizada.setCepilladoLingual(historiaClinica.getCepilladoLingual());
        actualizada.setObservacionesHigienicas(historiaClinica.getObservacionesHigienicas());
        actualizada.setUsaHiloDental(historiaClinica.getUsaHiloDental());
        actualizada.setHigieneProtesica(historiaClinica.getHigieneProtesica());
        actualizada.setFumador(historiaClinica.getFumador());
        actualizada.setConsumeCafe(historiaClinica.getConsumeCafe());
        actualizada.setConsumeTe(historiaClinica.getConsumeTe());
        actualizada.setConsumeMate(historiaClinica.getConsumeMate());
        actualizada.setConsumeAlcohol(historiaClinica.getConsumeAlcohol());
        actualizada.setConsumeDrogas(historiaClinica.getConsumeDrogas());
        actualizada.setEnfermedadesActuales(historiaClinica.getEnfermedadesActuales());
        actualizada.setMedicamentos(historiaClinica.getMedicamentos());
        actualizada.setAlergias(historiaClinica.getAlergias());
        actualizada.setPosologia(historiaClinica.getPosologia());
        actualizada.setAntecedentesFamiliares(historiaClinica.getAntecedentesFamiliares());
        actualizada.setEnTratamiento(historiaClinica.getEnTratamiento());
        actualizada.setTomaBifosfonatos(historiaClinica.getTomaBifosfonatos());
        actualizada.setApreciacionGeneral(historiaClinica.getApreciacionGeneral());
        actualizada.setApreciacionGeneralDetalle(historiaClinica.getApreciacionGeneralDetalle());
        actualizada.setExamenRegional(historiaClinica.getExamenRegional());
        actualizada.setExamenRegionalDetalle(historiaClinica.getExamenRegionalDetalle());
        actualizada.setExamenRegionalDetalles(historiaClinica.getExamenRegionalDetalles());
        actualizada.setExamenLocal(historiaClinica.getExamenLocal());
        actualizada.setExamenLocalDetalle(historiaClinica.getExamenLocalDetalle());
        actualizada.setContinenteDetalles(historiaClinica.getContinenteDetalles());
        actualizada.setTrabajoRealizado(limpiarTrabajo(historiaClinica.getTrabajoRealizado()));
        
        // Actualizar timestamp
        actualizada.setFechaActualizacion(LocalDateTime.now());

        return historiaClinicaRepository.save(actualizada);
    }

    // Eliminar historia clínica
    public void eliminar(Long id) {
        if (!historiaClinicaRepository.existsById(id)) {
            throw new IllegalArgumentException("Historia clínica no encontrada");
        }
        historiaClinicaRepository.deleteById(id);
    }

    // Crear o actualizar historia clínica
    public HistoriaClinica crearOActualizar(HistoriaClinica historiaClinica) {
        if (historiaClinica.getId() != null) {
            return actualizar(historiaClinica.getId(), historiaClinica);
        } else {
            return guardar(historiaClinica);
        }
    }
} 