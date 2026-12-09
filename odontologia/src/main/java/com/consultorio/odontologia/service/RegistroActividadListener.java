package com.consultorio.odontologia.service;

import com.consultorio.odontologia.entity.DelPaciente;
import jakarta.persistence.PostPersist;
import jakarta.persistence.PostUpdate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDate;

/**
 * Listener JPA de las fichas del paciente: al crearlas o modificarlas registra
 * el área trabajada ese día. Se escribe después del commit, así un guardado que
 * falla no deja actividad.
 */
@Component
public class RegistroActividadListener {

    @Autowired
    @Lazy
    private ActividadPacienteService actividadService;

    @PostPersist
    @PostUpdate
    public void alGuardar(Object entidad) {
        String area = ActividadPacienteService.areaDe(entidad);
        if (area == null || !(entidad instanceof DelPaciente delPaciente) || delPaciente.getPaciente() == null) return;
        Long pacienteId = delPaciente.getPaciente().getId();
        LocalDate fecha = ActividadPacienteService.fechaDe(entidad, actividadService.hoy());
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    actividadService.registrar(pacienteId, area, fecha);
                }
            });
        } else {
            actividadService.registrar(pacienteId, area, fecha);
        }
    }
}
