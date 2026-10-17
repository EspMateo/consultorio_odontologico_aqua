package com.consultorio.odontologia.service;

import com.consultorio.odontologia.dto.HistoriaClinicaRequest;
import com.consultorio.odontologia.entity.HistoriaClinica;
import com.consultorio.odontologia.entity.Paciente;
import com.consultorio.odontologia.entity.Usuario;
import com.consultorio.odontologia.repository.HistoriaClinicaRepository;
import com.consultorio.odontologia.repository.PacienteRepository;
import com.consultorio.odontologia.repository.UsuarioRepository;
import com.consultorio.odontologia.security.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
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
    public HistoriaClinica guardar(HistoriaClinicaRequest datos) {
        Paciente paciente = pacienteRepository.findById(datos.getPaciente().getId())
                .orElseThrow(() -> new IllegalArgumentException("El paciente no existe"));

        // El doctor se saca del token ya autenticado, nunca de lo que mande el cliente
        Long usuarioIdActual = SecurityUtils.getUsuarioIdActual();
        if (usuarioIdActual == null) {
            throw new IllegalStateException("No hay un usuario autenticado");
        }
        Usuario usuario = usuarioRepository.findById(usuarioIdActual)
                .orElseThrow(() -> new IllegalArgumentException("Usuario autenticado no encontrado"));

        // Siempre una historia nueva: el id lo genera la base (antes, si el cliente
        // mandaba un id, save() pisaba esa historia existente)
        HistoriaClinica nueva = new HistoriaClinica();
        copiarDatosClinicos(datos, nueva);
        nueva.setPaciente(paciente);
        nueva.setUsuario(usuario);
        nueva.setFechaCreacion(LocalDateTime.now());
        nueva.setFechaActualizacion(LocalDateTime.now());

        return historiaClinicaRepository.save(nueva);
    }

    // Actualizar historia clínica existente (paciente, doctor y fecha de creación no cambian)
    public HistoriaClinica actualizar(Long id, HistoriaClinicaRequest datos) {
        HistoriaClinica actualizada = historiaClinicaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Historia clínica no encontrada"));

        copiarDatosClinicos(datos, actualizada);
        actualizada.setFechaActualizacion(LocalDateTime.now());

        return historiaClinicaRepository.save(actualizada);
    }

    // Solo los campos clínicos que el usuario puede cargar desde el formulario
    private void copiarDatosClinicos(HistoriaClinicaRequest datos, HistoriaClinica destino) {
        destino.setMotivoConsulta(datos.getMotivoConsulta());
        destino.setCepilladoDental(datos.getCepilladoDental());
        destino.setCepilladoEncias(datos.getCepilladoEncias());
        destino.setCepilladoLingual(datos.getCepilladoLingual());
        destino.setObservacionesHigienicas(datos.getObservacionesHigienicas());
        destino.setUsaHiloDental(datos.getUsaHiloDental());
        destino.setHigieneProtesica(datos.getHigieneProtesica());
        destino.setFumador(datos.getFumador());
        destino.setConsumeCafe(datos.getConsumeCafe());
        destino.setConsumeTe(datos.getConsumeTe());
        destino.setConsumeMate(datos.getConsumeMate());
        destino.setConsumeAlcohol(datos.getConsumeAlcohol());
        destino.setConsumeDrogas(datos.getConsumeDrogas());
        destino.setEnfermedadesActuales(datos.getEnfermedadesActuales());
        destino.setMedicamentos(datos.getMedicamentos());
        destino.setAlergias(datos.getAlergias());
        destino.setPosologia(datos.getPosologia());
        destino.setAntecedentesFamiliares(datos.getAntecedentesFamiliares());
        destino.setEnTratamiento(datos.getEnTratamiento());
        destino.setTomaBifosfonatos(datos.getTomaBifosfonatos());
        destino.setApreciacionGeneral(datos.getApreciacionGeneral());
        destino.setApreciacionGeneralDetalle(datos.getApreciacionGeneralDetalle());
        destino.setExamenRegional(datos.getExamenRegional());
        destino.setExamenRegionalDetalle(datos.getExamenRegionalDetalle());
        destino.setExamenRegionalDetalles(datos.getExamenRegionalDetalles());
        destino.setExamenLocal(datos.getExamenLocal());
        destino.setExamenLocalDetalle(datos.getExamenLocalDetalle());
        destino.setContinenteDetalles(datos.getContinenteDetalles());
    }

    // Eliminar historia clínica
    public void eliminar(Long id) {
        if (!historiaClinicaRepository.existsById(id)) {
            throw new IllegalArgumentException("Historia clínica no encontrada");
        }
        historiaClinicaRepository.deleteById(id);
    }
} 