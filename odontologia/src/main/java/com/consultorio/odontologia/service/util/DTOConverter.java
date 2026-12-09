package com.consultorio.odontologia.service.util;

import com.consultorio.odontologia.dto.CitaDTO;
import com.consultorio.odontologia.dto.FichaEndodonciaDTO;
import com.consultorio.odontologia.dto.FichaOrtodonciaDTO;
import com.consultorio.odontologia.dto.GastoDTO;
import com.consultorio.odontologia.dto.HorarioAtencionDTO;
import com.consultorio.odontologia.dto.PresupuestoDTO;
import com.consultorio.odontologia.dto.TratamientoPresupuestoDTO;
import com.consultorio.odontologia.entity.Cita;
import com.consultorio.odontologia.entity.FichaEndodoncia;
import com.consultorio.odontologia.entity.FichaOrtodoncia;
import com.consultorio.odontologia.entity.Gasto;
import com.consultorio.odontologia.entity.HorarioAtencion;
import com.consultorio.odontologia.entity.OrigenCita;
import com.consultorio.odontologia.entity.Paciente;
import com.consultorio.odontologia.entity.Presupuesto;
import com.consultorio.odontologia.entity.TratamientoPresupuesto;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.consultorio.odontologia.dto.admin.AuditoriaDTO;
import com.consultorio.odontologia.dto.admin.CitaSupervisionDTO;
import com.consultorio.odontologia.dto.admin.HistoriaResumenDTO;
import com.consultorio.odontologia.dto.admin.PacienteSupervisionDTO;
import com.consultorio.odontologia.dto.admin.UsuarioAdminDTO;
import com.consultorio.odontologia.entity.AuditoriaAdmin;
import com.consultorio.odontologia.entity.HistoriaClinica;
import com.consultorio.odontologia.entity.RegistroPendiente;
import com.consultorio.odontologia.entity.Usuario;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.time.temporal.Temporal;
import java.util.stream.Collectors;

/**
 * Clase utilitaria para convertir entre entidades y DTOs
 * Centraliza las conversiones para evitar duplicación de código
 */
@Component
public class DTOConverter {

    /**
     * Convierte una entidad Cita a CitaDTO
     */
    public static CitaDTO convertirCitaADTO(Cita cita) {
        if (cita == null) {
            return null;
        }
        
        CitaDTO dto = new CitaDTO();
        dto.setId(cita.getId());
        
        // Asegurarse de que el paciente esté cargado
        Paciente paciente = cita.getPaciente();
        if (paciente != null) {
            dto.setPaciente(paciente);
        }
        
        dto.setFecha(cita.getFecha().toString());
        dto.setHora(cita.getHora().toString());
        dto.setMotivo(cita.getMotivo());
        dto.setUsuarioId(cita.getUsuario().getId());
        dto.setUsuarioName(cita.getUsuario().getName());
        dto.setUsuarioEmail(cita.getUsuario().getEmail());
        dto.setOrigen(cita.getOrigen() == null ? OrigenCita.APP.name() : cita.getOrigen().name());
        
        return dto;
    }

    /**
     * Convierte una entidad Gasto a GastoDTO
     */
    public static GastoDTO convertirGastoADTO(Gasto gasto) {
        if (gasto == null) {
            return null;
        }
        
        GastoDTO dto = new GastoDTO();
        dto.setId(gasto.getId());
        dto.setDescripcion(gasto.getDescripcion());
        dto.setPrecio(gasto.getPrecio());
        dto.setCantidad(gasto.getCantidad());
        dto.setFechaGasto(gasto.getFechaGasto());
        dto.setCategoria(gasto.getCategoria());
        dto.setProveedor(gasto.getProveedor());
        dto.setObservaciones(gasto.getObservaciones());
        dto.setTotal(gasto.getTotal());
        
        return dto;
    }

    /**
     * Convierte una entidad Presupuesto a PresupuestoDTO
     */
    public static PresupuestoDTO convertirPresupuestoADTO(Presupuesto presupuesto) {
        if (presupuesto == null) {
            return null;
        }
        
        PresupuestoDTO dto = new PresupuestoDTO();
        dto.setId(presupuesto.getId());
        dto.setPacienteId(presupuesto.getPaciente().getId());
        dto.setFechaRegistro(presupuesto.getFechaRegistro());
        
        // Convertir tratamientos
        if (presupuesto.getTratamientos() != null) {
            dto.setTratamientos(presupuesto.getTratamientos().stream()
                .map(tratamiento -> {
                    TratamientoPresupuestoDTO tratamientoDTO = new TratamientoPresupuestoDTO();
                    tratamientoDTO.setId(tratamiento.getId());
                    tratamientoDTO.setNombre(tratamiento.getNombre());
                    tratamientoDTO.setPrecio(tratamiento.getPrecio());
                    tratamientoDTO.setAbonado(tratamiento.getAbonado());
                    tratamientoDTO.setPagado(tratamiento.getPagado());
                    return tratamientoDTO;
                })
                .collect(Collectors.toList()));
        }
        
        return dto;
    }

    /**
     * Convierte una entidad HorarioAtencion a HorarioAtencionDTO
     */
    public static HorarioAtencionDTO convertirHorarioAtencionADTO(HorarioAtencion horario) {
        if (horario == null) {
            return null;
        }

        HorarioAtencionDTO dto = new HorarioAtencionDTO();
        dto.setId(horario.getId());
        dto.setUsuarioId(horario.getUsuario().getId());
        dto.setUsuarioName(horario.getUsuario().getName());
        dto.setDiaSemana(horario.getDiaSemana().name());
        dto.setHoraInicio(horario.getHoraInicio().toString());
        dto.setHoraFin(horario.getHoraFin().toString());
        dto.setDuracionMinutos(horario.getDuracionMinutos());
        return dto;
    }

    // ---------- Administración (gestión de usuarios y supervisión) ----------

    public static final String ESTADO_PENDIENTE = "PENDIENTE";
    public static final String ESTADO_ACTIVO = "ACTIVO";
    public static final String ESTADO_INACTIVO = "INACTIVO";

    public static String estadoDe(Usuario usuario) {
        return usuario.isActivoEfectivo() ? ESTADO_ACTIVO : ESTADO_INACTIVO;
    }

    public static UsuarioAdminDTO convertirUsuarioAdminADTO(Usuario usuario) {
        return new UsuarioAdminDTO(usuario.getId(), "USUARIO", usuario.getName(), usuario.getEmail(),
                usuario.getRolEfectivo().name(), estadoDe(usuario), texto(usuario.getCreadoEn()),
                texto(usuario.getUltimoLogin()), usuario.isDebeCambiarPasswordEfectivo());
    }

    public static UsuarioAdminDTO convertirRegistroPendienteADTO(RegistroPendiente registro) {
        return new UsuarioAdminDTO(registro.getId(), "REGISTRO", registro.getName(), registro.getEmail(),
                null, ESTADO_PENDIENTE, texto(registro.getCreado()), null, false);
    }

    public static PacienteSupervisionDTO convertirPacienteSupervisionADTO(Paciente paciente) {
        return new PacienteSupervisionDTO(paciente.getId(), paciente.getCI(), paciente.getName(),
                paciente.getLastname(), paciente.getEmail(), paciente.getTelephone(), paciente.getWhatsapp(),
                paciente.getEdad());
    }

    public static CitaSupervisionDTO convertirCitaSupervisionADTO(Cita cita, Long historiaId) {
        Paciente paciente = cita.getPaciente();
        Usuario usuario = cita.getUsuario();
        return new CitaSupervisionDTO(cita.getId(), texto(cita.getFecha()), texto(cita.getHora()),
                cita.getMotivo(), cita.getOrigen() == null ? OrigenCita.APP.name() : cita.getOrigen().name(),
                cita.getFecha().isBefore(LocalDate.now()) ? "PASADA" : "PROXIMA",
                paciente == null ? null : paciente.getId(), nombreCompleto(paciente),
                usuario == null ? null : usuario.getId(), usuario == null ? null : usuario.getName(),
                cita.getRecordatorioEnviado(), historiaId);
    }

    public static HistoriaResumenDTO convertirHistoriaResumenADTO(HistoriaClinica historia) {
        Cita cita = historia.getCita();
        Usuario usuario = historia.getUsuario();
        return new HistoriaResumenDTO(historia.getId(),
                historia.getPaciente() == null ? null : historia.getPaciente().getId(),
                nombreCompleto(historia.getPaciente()),
                cita == null ? null : cita.getId(), cita == null ? null : texto(cita.getFecha()),
                usuario == null ? null : usuario.getId(), usuario == null ? null : usuario.getName(),
                historia.getMotivoConsulta(), texto(historia.getFechaCreacion()));
    }

    public static AuditoriaDTO convertirAuditoriaADTO(AuditoriaAdmin auditoria) {
        return new AuditoriaDTO(auditoria.getId(), auditoria.getAdminId(), auditoria.getAdminEmail(),
                texto(auditoria.getFechaHora()), auditoria.getTipoDato(), auditoria.getRecursoId());
    }

    public static FichaEndodonciaDTO convertirFichaEndodonciaADTO(FichaEndodoncia ficha) {
        FichaEndodonciaDTO dto = new FichaEndodonciaDTO();
        dto.setId(ficha.getId());
        dto.setPacienteId(ficha.getPaciente().getId());
        dto.setDiente(ficha.getDiente());
        dto.setMotivos(lista(ficha.getMotivos()));
        dto.setMotivoOtro(ficha.getMotivoOtro());
        dto.setDolorTipo(ficha.getDolorTipo());
        dto.setDolorZona(ficha.getDolorZona());
        dto.setDolorProvocado(ficha.getDolorProvocado());
        dto.setDolorEspontaneo(ficha.getDolorEspontaneo());
        dto.setSensibilidad(lista(ficha.getSensibilidad()));
        dto.setTumefaccion(lista(ficha.getTumefaccion()));
        dto.setExamenClinico(lista(ficha.getExamenClinico()));
        dto.setExamenClinicoOtro(ficha.getExamenClinicoOtro());
        dto.setMovilidad(ficha.getMovilidad());
        dto.setMovilidadGrado(ficha.getMovilidadGrado());
        dto.setPalpacionBolsa(lista(ficha.getPalpacionBolsa()));
        dto.setPercusion(lista(ficha.getPercusion()));
        dto.setTestFrio(ficha.getTestFrio());
        dto.setTestCalor(ficha.getTestCalor());
        dto.setTestsPulpares(lista(ficha.getTestsPulpares()));
        dto.setCamaraPulpar(lista(ficha.getCamaraPulpar()));
        dto.setRadiograficoItems(itemsRadiograficos(ficha.getRadiograficoItems()));
        dto.setTejidosPerirradiculares(lista(ficha.getTejidosPerirradiculares()));
        dto.setTejidosPerirradicularesOtro(ficha.getTejidosPerirradicularesOtro());
        dto.setFechaCreacion(ficha.getFechaCreacion());
        dto.setFechaActualizacion(ficha.getFechaActualizacion());
        dto.setCargadoPor(ficha.getUsuario() == null ? null : ficha.getUsuario().getName());
        return dto;
    }

    public static FichaOrtodonciaDTO convertirFichaOrtodonciaADTO(FichaOrtodoncia ficha) {
        FichaOrtodonciaDTO dto = new FichaOrtodonciaDTO();
        dto.setId(ficha.getId());
        dto.setPacienteId(ficha.getPaciente().getId());
        dto.setPreparacion(ficha.getPreparacion());
        dto.setTipoBrackets(ficha.getTipoBrackets());
        dto.setArcos(ficha.getArcos());
        dto.setAlineacionArco(ficha.getAlineacionArco());
        dto.setAlineacionObservaciones(ficha.getAlineacionObservaciones());
        dto.setCierreEspaciosArco(ficha.getCierreEspaciosArco());
        dto.setAsentamientoArco(ficha.getAsentamientoArco());
        dto.setContenciones(ficha.getContenciones());
        dto.setFechaActualizacion(ficha.getFechaActualizacion());
        dto.setGuardadoPor(ficha.getUsuario() == null ? null : ficha.getUsuario().getName());
        return dto;
    }

    private static final ObjectMapper JSON = new ObjectMapper();

    public static List<FichaEndodonciaDTO.ItemRadiografico> itemsRadiograficos(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return JSON.readValue(json, new TypeReference<List<FichaEndodonciaDTO.ItemRadiografico>>() { });
        } catch (JsonProcessingException e) {
            return List.of();
        }
    }

    public static String itemsRadiograficosAJson(List<FichaEndodonciaDTO.ItemRadiografico> items) {
        if (items == null || items.isEmpty()) {
            return null;
        }
        try {
            return JSON.writeValueAsString(items);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No se pudo guardar el examen radiográfico", e);
        }
    }

    // "A,B" -> [A, B]; vacío o null -> []
    private static List<String> lista(String csv) {
        if (csv == null || csv.isBlank()) {
            return List.of();
        }
        return Arrays.stream(csv.split(",")).map(String::trim).filter(v -> !v.isEmpty()).toList();
    }

    private static String nombreCompleto(Paciente paciente) {
        if (paciente == null) {
            return null;
        }
        String apellido = paciente.getLastname() == null ? "" : " " + paciente.getLastname();
        return (paciente.getName() == null ? "" : paciente.getName()) + apellido;
    }

    private static String texto(Temporal valor) {
        return valor == null ? null : valor.toString();
    }
}
