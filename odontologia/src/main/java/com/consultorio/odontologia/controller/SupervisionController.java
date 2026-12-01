package com.consultorio.odontologia.controller;

import com.consultorio.odontologia.dto.HistoriaClinicaDTO;
import com.consultorio.odontologia.dto.admin.ActividadUsuarioDTO;
import com.consultorio.odontologia.dto.admin.AuditoriaDTO;
import com.consultorio.odontologia.dto.admin.CitaSupervisionDTO;
import com.consultorio.odontologia.dto.admin.HistoriaResumenDTO;
import com.consultorio.odontologia.dto.admin.PacienteSupervisionDTO;
import com.consultorio.odontologia.dto.admin.PaginaDTO;
import com.consultorio.odontologia.service.SupervisionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Supervisión del ADMIN: solo lectura de los datos de todos los usuarios.
 * Únicamente GET; SecurityConfig rechaza cualquier otro método en esta ruta.
 * Ver el detalle de un paciente o de una historia clínica queda auditado.
 */
@RestController
@RequestMapping("/api/admin/supervision")
public class SupervisionController {

    @Autowired
    private SupervisionService supervisionService;

    @GetMapping("/resumen")
    public Map<String, Object> resumen() {
        return supervisionService.resumen();
    }

    @GetMapping("/pacientes")
    public PaginaDTO<PacienteSupervisionDTO> pacientes(@RequestParam(required = false) String q,
                                                       @RequestParam(required = false) Long usuarioId,
                                                       @RequestParam(defaultValue = "0") int pagina,
                                                       @RequestParam(defaultValue = "20") int tamanio) {
        return supervisionService.pacientes(q, usuarioId, pagina, tamanio);
    }

    @GetMapping("/pacientes/{id}")
    public Map<String, Object> paciente(@PathVariable Long id) {
        return supervisionService.detallePaciente(id);
    }

    @GetMapping("/citas")
    public PaginaDTO<CitaSupervisionDTO> citas(
            @RequestParam(required = false) Long usuarioId,
            @RequestParam(required = false) Long pacienteId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) String estado,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamanio) {
        return supervisionService.citas(usuarioId, pacienteId, desde, hasta, estado, pagina, tamanio);
    }

    @GetMapping("/citas/{id}")
    public CitaSupervisionDTO cita(@PathVariable Long id) {
        return supervisionService.detalleCita(id);
    }

    @GetMapping("/historias")
    public PaginaDTO<HistoriaResumenDTO> historias(@RequestParam(required = false) Long pacienteId,
                                                   @RequestParam(required = false) Long citaId,
                                                   @RequestParam(required = false) Long usuarioId,
                                                   @RequestParam(defaultValue = "0") int pagina,
                                                   @RequestParam(defaultValue = "20") int tamanio) {
        return supervisionService.historias(pacienteId, citaId, usuarioId, pagina, tamanio);
    }

    @GetMapping("/historias/{id}")
    public HistoriaClinicaDTO historia(@PathVariable Long id) {
        return supervisionService.detalleHistoria(id);
    }

    @GetMapping("/actividad")
    public List<ActividadUsuarioDTO> actividad() {
        return supervisionService.actividad();
    }

    @GetMapping("/actividad/{usuarioId}")
    public Map<String, Object> actividadDeUsuario(@PathVariable Long usuarioId) {
        return supervisionService.actividadDeUsuario(usuarioId);
    }

    @GetMapping("/auditoria")
    public PaginaDTO<AuditoriaDTO> auditoria(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) Long adminId,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "50") int tamanio) {
        return supervisionService.auditoria(desde, hasta, adminId, pagina, tamanio);
    }
}
