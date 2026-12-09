package com.consultorio.odontologia.service;

import com.consultorio.odontologia.entity.*;
import com.consultorio.odontologia.repository.ActividadPacienteRepository;
import com.consultorio.odontologia.repository.PacienteRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

/**
 * Áreas trabajadas con cada paciente por día. Se registran solas al guardar
 * cualquier ficha del paciente, así el historial no depende de que alguien las marque.
 */
@Service
public class ActividadPacienteService {

    // Orden en que se muestran las áreas
    static final List<String> AREAS = List.of("ODONTOGRAMA", "PERIODONTOGRAMA", "PERIODONCIA", "ENDODONCIA",
            "ORTODONCIA", "DIAGNOSTICO", "PLAN_TRATAMIENTO", "PRESUPUESTO", "ANEXOS");

    @Autowired
    private ActividadPacienteRepository actividadRepository;

    @Autowired
    private PacienteRepository pacienteRepository;

    @Value("${app.zona-horaria:America/Montevideo}")
    private String zonaHoraria;

    /** Área a la que corresponde una entidad guardada, o null si no lleva registro. */
    static String areaDe(Object entidad) {
        if (entidad instanceof Odontograma) return "ODONTOGRAMA";
        if (entidad instanceof Periodontograma) return "PERIODONTOGRAMA";
        if (entidad instanceof Periodoncia) return "PERIODONCIA";
        if (entidad instanceof FichaEndodoncia) return "ENDODONCIA";
        if (entidad instanceof FichaOrtodoncia) return "ORTODONCIA";
        if (entidad instanceof Diagnostico) return "DIAGNOSTICO";
        if (entidad instanceof Tratamiento) return "PLAN_TRATAMIENTO";
        if (entidad instanceof Presupuesto) return "PRESUPUESTO";
        if (entidad instanceof AnexoPaciente anexo) {
            return anexo.getCategoria() != null && anexo.getCategoria().startsWith("ORTODONCIA") ? "ORTODONCIA" : "ANEXOS";
        }
        return null;
    }

    /**
     * Día al que corresponde el cambio: las fichas que tienen su propia fecha
     * (periodoncia, presupuesto, diagnóstico) van a esa fecha, así el historial
     * lleva a ese mismo registro; las demás, al día en que se guardaron.
     */
    static LocalDate fechaDe(Object entidad, LocalDate hoy) {
        LocalDate propia = null;
        if (entidad instanceof Periodoncia p) propia = p.getFechaRegistro();
        else if (entidad instanceof Presupuesto p) propia = p.getFechaRegistro();
        else if (entidad instanceof Diagnostico d) propia = d.getFechaDiagnostico();
        return propia != null ? propia : hoy;
    }

    LocalDate hoy() {
        return LocalDate.now(ZoneId.of(zonaHoraria));
    }

    // Transacción propia: se llama después de confirmar el guardado de la ficha
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrar(Long pacienteId, String area, LocalDate fecha) {
        if (actividadRepository.existsByPacienteIdAndFechaAndArea(pacienteId, fecha, area)) return;
        ActividadPaciente actividad = new ActividadPaciente();
        actividad.setPaciente(pacienteRepository.getReferenceById(pacienteId));
        actividad.setFecha(fecha);
        actividad.setArea(area);
        try {
            actividadRepository.saveAndFlush(actividad);
        } catch (DataIntegrityViolationException e) {
            // otro guardado del mismo día ya la registró
        }
    }

    /** Áreas trabajadas por fecha, en el orden de AREAS. */
    @Transactional(readOnly = true)
    public Map<LocalDate, List<String>> areasPorFecha(Long pacienteId) {
        Map<LocalDate, List<String>> porFecha = new HashMap<>();
        for (ActividadPaciente a : actividadRepository.findByPacienteId(pacienteId)) {
            porFecha.computeIfAbsent(a.getFecha(), f -> new ArrayList<>()).add(a.getArea());
        }
        porFecha.values().forEach(areas -> areas.sort(Comparator.comparingInt(AREAS::indexOf)));
        return porFecha;
    }
}
