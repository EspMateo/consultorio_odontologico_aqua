package com.consultorio.odontologia.service;

import com.consultorio.odontologia.dto.OdontogramaDTO;
import com.consultorio.odontologia.entity.Odontograma;
import com.consultorio.odontologia.entity.Paciente;
import com.consultorio.odontologia.repository.OdontogramaRepository;
import com.consultorio.odontologia.repository.PacienteRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class OdontogramaService {

    @Autowired
    private OdontogramaRepository odontogramaRepository;

    @Autowired
    private PacienteRepository pacienteRepository;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * Guardar el odontograma de un paciente: actualiza el vigente si ya existe,
     * o crea uno nuevo si el paciente todavía no tiene ninguno.
     */
    public OdontogramaDTO guardarOdontograma(OdontogramaDTO dto) throws Exception {
        Paciente paciente = pacienteRepository.findById(dto.getPacienteId())
                .orElseThrow(() -> new RuntimeException("Paciente no encontrado"));

        Odontograma odontograma = odontogramaRepository.findMostRecentByPacienteId(dto.getPacienteId())
                .orElse(null);

        if (odontograma != null) {
            odontograma.setTipoDenticion(dto.getTipoDenticion());
            odontograma.setObservaciones(dto.getObservaciones());
            odontograma.setFechaModificacion(LocalDateTime.now());
        } else {
            odontograma = new Odontograma();
            odontograma.setPaciente(paciente);
            odontograma.setTipoDenticion(dto.getTipoDenticion());
            odontograma.setObservaciones(dto.getObservaciones());
            odontograma.setFechaCreacion(LocalDateTime.now());
        }

        if (dto.getDatosDientes() != null) {
            odontograma.setDatosDientes(objectMapper.writeValueAsString(dto.getDatosDientes()));
        }

        Odontograma guardado = odontogramaRepository.save(odontograma);
        return new OdontogramaDTO(guardado);
    }

    /**
     * Obtener todos los odontogramas de un paciente ordenados por fecha
     */
    public List<OdontogramaDTO> obtenerOdontogramasPaciente(Long pacienteId) {
        return odontogramaRepository.findByPacienteIdOrderByFechaCreacionDesc(pacienteId).stream()
                .map(OdontogramaDTO::new)
                .collect(Collectors.toList());
    }

    /**
     * Obtener un odontograma específico por ID
     */
    public OdontogramaDTO obtenerOdontogramaPorId(Long id) {
        Odontograma odontograma = odontogramaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Odontograma no encontrado con ID: " + id));
        return new OdontogramaDTO(odontograma);
    }

    /**
     * Obtener el odontograma vigente de un paciente
     */
    public Optional<OdontogramaDTO> obtenerOdontogramaMasReciente(Long pacienteId) {
        return odontogramaRepository.findMostRecentByPacienteId(pacienteId)
                .map(OdontogramaDTO::new);
    }

    /**
     * Actualizar un odontograma existente por ID
     */
    public OdontogramaDTO actualizarOdontograma(Long id, OdontogramaDTO dto) throws Exception {
        Odontograma odontograma = odontogramaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Odontograma no encontrado con ID: " + id));

        odontograma.setTipoDenticion(dto.getTipoDenticion());
        odontograma.setObservaciones(dto.getObservaciones());
        odontograma.setFechaModificacion(LocalDateTime.now());

        if (dto.getDatosDientes() != null) {
            odontograma.setDatosDientes(objectMapper.writeValueAsString(dto.getDatosDientes()));
        }

        Odontograma actualizado = odontogramaRepository.save(odontograma);
        return new OdontogramaDTO(actualizado);
    }

    /**
     * Eliminar un odontograma
     */
    public void eliminarOdontograma(Long id) {
        if (!odontogramaRepository.existsById(id)) {
            throw new RuntimeException("Odontograma no encontrado con ID: " + id);
        }

        odontogramaRepository.deleteById(id);
    }

    /**
     * Contar odontogramas de un paciente
     */
    public long contarOdontogramasPaciente(Long pacienteId) {
        return odontogramaRepository.countByPacienteId(pacienteId);
    }
}
