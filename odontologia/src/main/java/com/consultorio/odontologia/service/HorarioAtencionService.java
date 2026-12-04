package com.consultorio.odontologia.service;

import com.consultorio.odontologia.dto.HorarioAtencionDTO;
import com.consultorio.odontologia.entity.HorarioAtencion;
import com.consultorio.odontologia.entity.Usuario;
import com.consultorio.odontologia.repository.HorarioAtencionRepository;
import com.consultorio.odontologia.repository.UsuarioRepository;
import com.consultorio.odontologia.security.SecurityUtils;
import com.consultorio.odontologia.service.util.DTOConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;

/**
 * Horarios de atención de cada doctor. Cada usuario administra los suyos;
 * el administrador puede administrar los de cualquiera.
 */
@Service
public class HorarioAtencionService {

    @Autowired
    private HorarioAtencionRepository horarioRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    public List<HorarioAtencionDTO> listar(Long usuarioId) {
        Long id = usuarioId != null ? usuarioId : SecurityUtils.getUsuarioIdActual();
        return horarioRepository.findByUsuarioId(id).stream()
                .sorted(Comparator.comparing(HorarioAtencion::getDiaSemana)
                        .thenComparing(HorarioAtencion::getHoraInicio))
                .map(DTOConverter::convertirHorarioAtencionADTO)
                .toList();
    }

    public HorarioAtencionDTO crear(HorarioAtencionDTO dto) {
        Long usuarioId = dto.getUsuarioId() != null ? dto.getUsuarioId() : SecurityUtils.getUsuarioIdActual();
        verificarPermiso(usuarioId);
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "Usuario no encontrado"));

        HorarioAtencion horario = new HorarioAtencion();
        horario.setUsuario(usuario);
        aplicarDatos(horario, dto, null);
        return DTOConverter.convertirHorarioAtencionADTO(horarioRepository.save(horario));
    }

    public HorarioAtencionDTO actualizar(Long id, HorarioAtencionDTO dto) {
        HorarioAtencion horario = horarioRepository.findById(id)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "Horario no encontrado"));
        verificarPermiso(horario.getUsuario().getId());
        aplicarDatos(horario, dto, id);
        return DTOConverter.convertirHorarioAtencionADTO(horarioRepository.save(horario));
    }

    // Valida día y horas, controla que no se superponga con otro horario del
    // mismo doctor (salvo el que se está editando) y copia los datos.
    private void aplicarDatos(HorarioAtencion horario, HorarioAtencionDTO dto, Long idExcluido) {
        DayOfWeek dia;
        LocalTime inicio;
        LocalTime fin;
        try {
            dia = DayOfWeek.valueOf(dto.getDiaSemana());
            inicio = LocalTime.parse(dto.getHoraInicio());
            fin = LocalTime.parse(dto.getHoraFin());
        } catch (IllegalArgumentException | DateTimeParseException e) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "Día u horario inválido");
        }
        if (!inicio.isBefore(fin)) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "La hora de inicio debe ser anterior a la de fin");
        }

        boolean seSuperpone = horarioRepository.findByUsuarioIdAndDiaSemana(horario.getUsuario().getId(), dia).stream()
                .filter(h -> !h.getId().equals(idExcluido))
                .anyMatch(h -> h.getHoraInicio().isBefore(fin) && inicio.isBefore(h.getHoraFin()));
        if (seSuperpone) {
            throw new ErrorNegocio(HttpStatus.CONFLICT, "Ese horario se superpone con otro del mismo día");
        }

        horario.setDiaSemana(dia);
        horario.setHoraInicio(inicio);
        horario.setHoraFin(fin);
        horario.setDuracionMinutos(dto.getDuracionMinutos());
    }

    public void eliminar(Long id) {
        HorarioAtencion horario = horarioRepository.findById(id)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "Horario no encontrado"));
        verificarPermiso(horario.getUsuario().getId());
        horarioRepository.delete(horario);
    }

    private void verificarPermiso(Long usuarioId) {
        if (!usuarioId.equals(SecurityUtils.getUsuarioIdActual()) && !SecurityUtils.esAdminActual()) {
            throw new ErrorNegocio(HttpStatus.FORBIDDEN, "Solo podés modificar tus propios horarios");
        }
    }
}
