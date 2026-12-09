package com.consultorio.odontologia.service;

import com.consultorio.odontologia.dto.FichaOrtodonciaDTO;
import com.consultorio.odontologia.entity.FichaOrtodoncia;
import com.consultorio.odontologia.entity.Paciente;
import com.consultorio.odontologia.repository.FichaOrtodonciaRepository;
import com.consultorio.odontologia.repository.PacienteRepository;
import com.consultorio.odontologia.repository.UsuarioRepository;
import com.consultorio.odontologia.security.SecurityUtils;
import com.consultorio.odontologia.service.util.DTOConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** Ficha de ortodoncia: una por paciente, se crea al guardarla por primera vez. */
@Service
public class FichaOrtodonciaService {

    static final int MAXIMO_TEXTO = 5000;

    @Autowired
    private FichaOrtodonciaRepository fichaRepository;

    @Autowired
    private PacienteRepository pacienteRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    public FichaOrtodonciaDTO obtener(Long pacienteId) {
        if (!pacienteRepository.existsById(pacienteId)) {
            throw new ErrorNegocio(HttpStatus.NOT_FOUND, "Paciente no encontrado");
        }
        return fichaRepository.findByPacienteId(pacienteId)
                .map(DTOConverter::convertirFichaOrtodonciaADTO)
                .orElseGet(() -> {
                    FichaOrtodonciaDTO vacia = new FichaOrtodonciaDTO();
                    vacia.setPacienteId(pacienteId);
                    return vacia;
                });
    }

    @Transactional
    public FichaOrtodonciaDTO guardar(Long pacienteId, FichaOrtodonciaDTO datos) {
        Paciente paciente = pacienteRepository.findById(pacienteId)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "Paciente no encontrado"));
        FichaOrtodoncia ficha = fichaRepository.findByPacienteId(pacienteId).orElseGet(() -> {
            FichaOrtodoncia nueva = new FichaOrtodoncia();
            nueva.setPaciente(paciente);
            return nueva;
        });
        aplicar(ficha, datos);
        Long usuarioId = SecurityUtils.getUsuarioIdActual();
        if (usuarioId != null) {
            usuarioRepository.findById(usuarioId).ifPresent(ficha::setUsuario);
        }
        ficha.setFechaActualizacion(LocalDateTime.now());
        return DTOConverter.convertirFichaOrtodonciaADTO(fichaRepository.save(ficha));
    }

    void aplicar(FichaOrtodoncia ficha, FichaOrtodonciaDTO datos) {
        ficha.setPreparacion(texto(datos.getPreparacion(), "Preparación / pretratamiento"));
        ficha.setTipoBrackets(texto(datos.getTipoBrackets(), "Tipo de brackets"));
        ficha.setArcos(texto(datos.getArcos(), "Arcos"));
        ficha.setAlineacionArco(texto(datos.getAlineacionArco(), "Arco de alineación y nivelamiento"));
        ficha.setAlineacionObservaciones(texto(datos.getAlineacionObservaciones(), "Observaciones de la primera fase"));
        ficha.setCierreEspaciosArco(texto(datos.getCierreEspaciosArco(), "Arco de cierre de espacios"));
        ficha.setAsentamientoArco(texto(datos.getAsentamientoArco(), "Arco de asentamiento"));
        ficha.setContenciones(texto(datos.getContenciones(), "Contenciones"));
    }

    // Vacío se guarda como null; más largo que el máximo es un error
    private static String texto(String valor, String campo) {
        if (valor == null || valor.isBlank()) return null;
        String limpio = valor.trim();
        if (limpio.length() > MAXIMO_TEXTO) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, campo + " supera los " + MAXIMO_TEXTO + " caracteres");
        }
        return limpio;
    }
}
