package com.consultorio.odontologia.service;

import com.consultorio.odontologia.dto.HistoriaClinicaDTO;
import com.consultorio.odontologia.dto.admin.ActividadUsuarioDTO;
import com.consultorio.odontologia.dto.admin.AuditoriaDTO;
import com.consultorio.odontologia.dto.admin.CitaSupervisionDTO;
import com.consultorio.odontologia.dto.admin.HistoriaResumenDTO;
import com.consultorio.odontologia.dto.admin.PacienteSupervisionDTO;
import com.consultorio.odontologia.dto.admin.PaginaDTO;
import com.consultorio.odontologia.entity.AuditoriaAdmin;
import com.consultorio.odontologia.entity.Cita;
import com.consultorio.odontologia.entity.HistoriaClinica;
import com.consultorio.odontologia.entity.Paciente;
import com.consultorio.odontologia.entity.Usuario;
import com.consultorio.odontologia.repository.AuditoriaAdminRepository;
import com.consultorio.odontologia.repository.CitaRepository;
import com.consultorio.odontologia.repository.HistoriaClinicaRepository;
import com.consultorio.odontologia.repository.PacienteRepository;
import com.consultorio.odontologia.repository.RegistroPendienteRepository;
import com.consultorio.odontologia.repository.UsuarioRepository;
import com.consultorio.odontologia.security.SecurityUtils;
import com.consultorio.odontologia.service.util.DTOConverter;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Subquery;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Supervisión del ADMIN: vista global de solo lectura de los datos de todos los
 * usuarios, sin el filtro por usuario logueado. Ningún método modifica datos
 * clínicos; lo único que se escribe es el registro de auditoría cuando el admin
 * abre el detalle de un paciente o de una historia clínica.
 */
@Service
@Transactional(readOnly = true)
public class SupervisionService {

    private static final int TAMANIO_MAXIMO = 100;

    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private RegistroPendienteRepository registroRepository;
    @Autowired private PacienteRepository pacienteRepository;
    @Autowired private CitaRepository citaRepository;
    @Autowired private HistoriaClinicaRepository historiaRepository;
    @Autowired private AuditoriaAdminRepository auditoriaRepository;

    // ---------------- Resumen ----------------

    public Map<String, Object> resumen() {
        List<Usuario> usuarios = usuarioRepository.findAll();
        long activos = usuarios.stream().filter(Usuario::isActivoEfectivo).count();
        LocalDate hoy = LocalDate.now();

        Map<String, Object> usuariosPorEstado = new LinkedHashMap<>();
        usuariosPorEstado.put("pendientes", registroRepository.findByEmailVerificadoTrueOrderByCreadoAsc().size());
        usuariosPorEstado.put("activos", activos);
        usuariosPorEstado.put("inactivos", usuarios.size() - activos);

        Map<String, Object> citas = new LinkedHashMap<>();
        citas.put("proximas", citaRepository.countByFechaGreaterThanEqual(hoy));
        citas.put("pasadas", citaRepository.countByFechaLessThan(hoy));
        // Cancelar una cita la borra: no queda registro para contarlas
        citas.put("canceladas", null);

        Map<String, Object> resumen = new LinkedHashMap<>();
        resumen.put("usuarios", usuariosPorEstado);
        resumen.put("pacientes", pacienteRepository.count());
        resumen.put("citas", citas);
        resumen.put("historiasClinicas", historiaRepository.count());
        return resumen;
    }

    // ---------------- Pacientes ----------------

    /** @param usuarioId pacientes con al menos una cita de ese profesional */
    public PaginaDTO<PacienteSupervisionDTO> pacientes(String busqueda, Long usuarioId, int pagina, int tamanio) {
        Specification<Paciente> spec = (root, query, cb) -> {
            List<Predicate> condiciones = new ArrayList<>();
            String texto = normalizar(busqueda);
            if (texto != null) {
                String patron = "%" + texto + "%";
                condiciones.add(cb.or(
                        cb.like(cb.lower(root.get("name")), patron),
                        cb.like(cb.lower(root.get("lastname")), patron),
                        cb.like(cb.lower(root.get("email")), patron),
                        cb.like(root.get("CI").as(String.class), patron)));
            }
            if (usuarioId != null) {
                Subquery<Long> sub = query.subquery(Long.class);
                var cita = sub.from(Cita.class);
                sub.select(cita.get("paciente").get("id"))
                        .where(cb.equal(cita.get("usuario").get("id"), usuarioId));
                condiciones.add(root.get("id").in(sub));
            }
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
        return PaginaDTO.de(pacienteRepository.findAll(spec, paginado(pagina, tamanio, Sort.by("lastname", "name"))),
                DTOConverter::convertirPacienteSupervisionADTO);
    }

    @Transactional
    public Map<String, Object> detallePaciente(Long id) {
        Paciente paciente = pacienteRepository.findById(id)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "El paciente no existe."));
        auditar(AuditoriaAdmin.TIPO_PACIENTE, id);

        Map<String, Object> detalle = new LinkedHashMap<>();
        detalle.put("paciente", paciente);
        detalle.put("citas", citaRepository.findByPacienteId(id).stream()
                .sorted((a, b) -> b.getFecha().compareTo(a.getFecha()))
                .map(this::convertirCita)
                .toList());
        detalle.put("historias", historiaRepository.findByPacienteIdOrderByFechaCreacionDesc(id).stream()
                .map(DTOConverter::convertirHistoriaResumenADTO)
                .toList());
        return detalle;
    }

    // ---------------- Citas ----------------

    /** @param estado PROXIMA (hoy o después) o PASADA */
    public PaginaDTO<CitaSupervisionDTO> citas(Long usuarioId, Long pacienteId, LocalDate desde, LocalDate hasta,
                                               String estado, int pagina, int tamanio) {
        LocalDate hoy = LocalDate.now();
        String filtroEstado = normalizar(estado);
        Specification<Cita> spec = (root, query, cb) -> {
            List<Predicate> condiciones = new ArrayList<>();
            if (usuarioId != null) condiciones.add(cb.equal(root.get("usuario").get("id"), usuarioId));
            if (pacienteId != null) condiciones.add(cb.equal(root.get("paciente").get("id"), pacienteId));
            if (desde != null) condiciones.add(cb.greaterThanOrEqualTo(root.get("fecha"), desde));
            if (hasta != null) condiciones.add(cb.lessThanOrEqualTo(root.get("fecha"), hasta));
            if ("proxima".equals(filtroEstado)) condiciones.add(cb.greaterThanOrEqualTo(root.get("fecha"), hoy));
            if ("pasada".equals(filtroEstado)) condiciones.add(cb.lessThan(root.get("fecha"), hoy));
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
        Sort orden = Sort.by(Sort.Direction.DESC, "fecha", "hora");
        return PaginaDTO.de(citaRepository.findAll(spec, paginado(pagina, tamanio, orden)), this::convertirCita);
    }

    public CitaSupervisionDTO detalleCita(Long id) {
        return citaRepository.findById(id)
                .map(this::convertirCita)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "La cita no existe."));
    }

    // ---------------- Historias clínicas ----------------

    public PaginaDTO<HistoriaResumenDTO> historias(Long pacienteId, Long citaId, Long usuarioId, int pagina, int tamanio) {
        Specification<HistoriaClinica> spec = (root, query, cb) -> {
            List<Predicate> condiciones = new ArrayList<>();
            if (pacienteId != null) condiciones.add(cb.equal(root.get("paciente").get("id"), pacienteId));
            if (citaId != null) condiciones.add(cb.equal(root.get("cita").get("id"), citaId));
            if (usuarioId != null) condiciones.add(cb.equal(root.get("usuario").get("id"), usuarioId));
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
        Sort orden = Sort.by(Sort.Direction.DESC, "fechaCreacion");
        return PaginaDTO.de(historiaRepository.findAll(spec, paginado(pagina, tamanio, orden)),
                DTOConverter::convertirHistoriaResumenADTO);
    }

    @Transactional
    public HistoriaClinicaDTO detalleHistoria(Long id) {
        HistoriaClinica historia = historiaRepository.findById(id)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "La historia clínica no existe."));
        auditar(AuditoriaAdmin.TIPO_HISTORIA_CLINICA, id);
        return new HistoriaClinicaDTO(historia);
    }

    // ---------------- Actividad por usuario ----------------

    public List<ActividadUsuarioDTO> actividad() {
        return usuarioRepository.findAll().stream()
                .map(this::convertirActividad)
                .toList();
    }

    public Map<String, Object> actividadDeUsuario(Long usuarioId) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "El usuario no existe."));
        Map<String, Object> detalle = new LinkedHashMap<>();
        detalle.put("usuario", convertirActividad(usuario));
        detalle.put("ultimasCitas", citaRepository.findTop50ByUsuarioIdOrderByFechaDescHoraDesc(usuarioId).stream()
                .map(this::convertirCita)
                .toList());
        detalle.put("ultimasHistorias", historiaRepository.findTop50ByUsuarioIdOrderByFechaCreacionDesc(usuarioId)
                .stream()
                .map(DTOConverter::convertirHistoriaResumenADTO)
                .toList());
        return detalle;
    }

    // ---------------- Auditoría ----------------

    public PaginaDTO<AuditoriaDTO> auditoria(LocalDate desde, LocalDate hasta, Long adminId, int pagina, int tamanio) {
        Specification<AuditoriaAdmin> spec = (root, query, cb) -> {
            List<Predicate> condiciones = new ArrayList<>();
            if (desde != null) condiciones.add(cb.greaterThanOrEqualTo(root.get("fechaHora"), desde.atStartOfDay()));
            if (hasta != null) condiciones.add(cb.lessThan(root.get("fechaHora"), hasta.plusDays(1).atStartOfDay()));
            if (adminId != null) condiciones.add(cb.equal(root.get("adminId"), adminId));
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
        Sort orden = Sort.by(Sort.Direction.DESC, "fechaHora");
        return PaginaDTO.de(auditoriaRepository.findAll(spec, paginado(pagina, tamanio, orden)),
                DTOConverter::convertirAuditoriaADTO);
    }

    private void auditar(String tipoDato, Long recursoId) {
        AuditoriaAdmin registro = new AuditoriaAdmin();
        registro.setAdminId(SecurityUtils.getUsuarioIdActual());
        registro.setAdminEmail(SecurityContextHolder.getContext().getAuthentication().getName());
        registro.setFechaHora(LocalDateTime.now());
        registro.setTipoDato(tipoDato);
        registro.setRecursoId(recursoId);
        auditoriaRepository.save(registro);
    }

    // ---------------- Auxiliares ----------------

    private CitaSupervisionDTO convertirCita(Cita cita) {
        Long historiaId = historiaRepository.findByCita_Id(cita.getId()).map(HistoriaClinica::getId).orElse(null);
        return DTOConverter.convertirCitaSupervisionADTO(cita, historiaId);
    }

    private ActividadUsuarioDTO convertirActividad(Usuario usuario) {
        Long id = usuario.getId();
        return new ActividadUsuarioDTO(id, usuario.getName(), usuario.getEmail(), usuario.getRolEfectivo().name(),
                DTOConverter.estadoDe(usuario), citaRepository.contarPacientesDeUsuario(id),
                citaRepository.countByUsuarioId(id), historiaRepository.countByUsuarioId(id),
                usuario.getUltimoLogin() == null ? null : usuario.getUltimoLogin().toString());
    }

    private static Pageable paginado(int pagina, int tamanio, Sort orden) {
        int size = Math.max(1, Math.min(tamanio, TAMANIO_MAXIMO));
        return PageRequest.of(Math.max(0, pagina), size, orden);
    }

    private static String normalizar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim().toLowerCase(Locale.ROOT);
    }
}
