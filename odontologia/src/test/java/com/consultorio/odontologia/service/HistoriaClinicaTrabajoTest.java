package com.consultorio.odontologia.service;

import com.consultorio.odontologia.entity.AnexoPaciente;
import com.consultorio.odontologia.entity.FichaEndodoncia;
import com.consultorio.odontologia.entity.HistoriaClinica;
import com.consultorio.odontologia.entity.Periodoncia;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class HistoriaClinicaTrabajoTest {

    @Test
    void trabajoRealizado() {
        assertEquals("Limpieza", HistoriaClinicaService.limpiarTrabajo("  Limpieza "));
        assertNull(HistoriaClinicaService.limpiarTrabajo("   "));
        assertThrows(IllegalArgumentException.class,
                () -> HistoriaClinicaService.limpiarTrabajo("a".repeat(HistoriaClinicaService.MAXIMO_TRABAJO + 1)));
    }

    @Test
    void areaDeCadaFicha() {
        assertEquals("PERIODONCIA", ActividadPacienteService.areaDe(new Periodoncia()));
        assertEquals("ENDODONCIA", ActividadPacienteService.areaDe(new FichaEndodoncia()));
        AnexoPaciente foto = new AnexoPaciente();
        foto.setCategoria("ORTODONCIA_FOTOS");
        assertEquals("ORTODONCIA", ActividadPacienteService.areaDe(foto));
        assertEquals("ANEXOS", ActividadPacienteService.areaDe(new AnexoPaciente()));
        assertNull(ActividadPacienteService.areaDe(new HistoriaClinica()));
    }

    @Test
    void fechaDelCambio() {
        LocalDate hoy = LocalDate.of(2026, 12, 9);
        Periodoncia periodoncia = new Periodoncia();
        periodoncia.setFechaRegistro(LocalDate.of(2026, 10, 20));
        assertEquals(LocalDate.of(2026, 10, 20), ActividadPacienteService.fechaDe(periodoncia, hoy));
        assertEquals(hoy, ActividadPacienteService.fechaDe(new FichaEndodoncia(), hoy));
    }
}
