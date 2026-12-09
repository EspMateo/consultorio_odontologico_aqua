package com.consultorio.odontologia.service;

import com.consultorio.odontologia.dto.AnexoPacienteDTO;
import com.consultorio.odontologia.entity.AnexoPaciente;
import com.consultorio.odontologia.entity.Paciente;
import com.consultorio.odontologia.repository.AnexoPacienteRepository;
import com.consultorio.odontologia.repository.PacienteRepository;
import com.consultorio.odontologia.repository.UsuarioRepository;
import com.consultorio.odontologia.security.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Anexos de la historia clínica de un paciente (PDF, radiografías, fotos, estudios).
 */
@Service
public class AnexoPacienteService {

    public static final long TAMANIO_MAXIMO = 20L * 1024 * 1024; // 20 MB

    // Extensiones permitidas y el tipo con el que se sirven
    private static final Map<String, String> TIPOS = Map.ofEntries(
            Map.entry("pdf", "application/pdf"),
            Map.entry("jpg", "image/jpeg"),
            Map.entry("jpeg", "image/jpeg"),
            Map.entry("png", "image/png"),
            Map.entry("gif", "image/gif"),
            Map.entry("webp", "image/webp"),
            Map.entry("bmp", "image/bmp"),
            Map.entry("tif", "image/tiff"),
            Map.entry("tiff", "image/tiff"),
            Map.entry("heic", "image/heic"),
            Map.entry("dcm", "application/dicom"),
            Map.entry("doc", "application/msword"),
            Map.entry("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
            Map.entry("txt", "text/plain"));

    // Secciones fuera de la historia clínica que tienen sus propios archivos
    static final Set<String> CATEGORIAS = Set.of("ORTODONCIA_FOTOS", "ORTODONCIA_IMAGENOLOGIA");

    @Autowired
    private AnexoPacienteRepository anexoRepository;

    @Autowired
    private PacienteRepository pacienteRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    public List<AnexoPacienteDTO> listar(Long pacienteId, String categoria) {
        return anexoRepository.listarPorPaciente(pacienteId, validarCategoria(categoria));
    }

    static String validarCategoria(String categoria) {
        if (categoria == null || categoria.isBlank()) return null;
        if (!CATEGORIAS.contains(categoria)) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "Categoría de anexo no válida");
        }
        return categoria;
    }

    @Transactional
    public AnexoPacienteDTO subir(Long pacienteId, MultipartFile archivo, String descripcion, String categoria) {
        Paciente paciente = pacienteRepository.findById(pacienteId)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "Paciente no encontrado"));
        if (archivo == null || archivo.isEmpty()) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "El archivo está vacío");
        }
        if (archivo.getSize() > TAMANIO_MAXIMO) {
            throw new ErrorNegocio(HttpStatus.PAYLOAD_TOO_LARGE, "El archivo supera los 20 MB");
        }
        String nombre = limpiarNombre(archivo.getOriginalFilename());
        String tipo = TIPOS.get(extension(nombre));
        if (tipo == null) {
            throw new ErrorNegocio(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "Tipo de archivo no permitido. Se aceptan PDF, imágenes (JPG, PNG, TIFF...), DICOM, Word y TXT");
        }

        AnexoPaciente anexo = new AnexoPaciente();
        anexo.setPaciente(paciente);
        Long usuarioId = SecurityUtils.getUsuarioIdActual();
        if (usuarioId != null) {
            usuarioRepository.findById(usuarioId).ifPresent(anexo::setUsuario);
        }
        anexo.setNombreArchivo(nombre);
        anexo.setTipoContenido(tipo);
        anexo.setTamanioBytes(archivo.getSize());
        anexo.setDescripcion(descripcion != null && !descripcion.isBlank()
                ? descripcion.trim().substring(0, Math.min(descripcion.trim().length(), 500)) : null);
        anexo.setCategoria(validarCategoria(categoria));
        anexo.setFechaSubida(LocalDateTime.now());
        try {
            anexo.setContenido(archivo.getBytes());
        } catch (IOException e) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "No se pudo leer el archivo");
        }
        AnexoPaciente guardado = anexoRepository.save(anexo);
        return anexoRepository.buscarDatos(guardado.getId()).orElseThrow();
    }

    @Transactional(readOnly = true)
    public AnexoPaciente obtenerConContenido(Long id) {
        AnexoPaciente anexo = anexoRepository.findById(id)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "Anexo no encontrado"));
        anexo.getContenido(); // fuerza la carga dentro de la transacción
        return anexo;
    }

    @Transactional
    public void eliminar(Long id) {
        if (!anexoRepository.existsById(id)) {
            throw new ErrorNegocio(HttpStatus.NOT_FOUND, "Anexo no encontrado");
        }
        anexoRepository.deleteById(id);
    }

    private static String extension(String nombre) {
        int punto = nombre.lastIndexOf('.');
        return punto < 0 ? "" : nombre.substring(punto + 1).toLowerCase(Locale.ROOT);
    }

    // Saca rutas y caracteres de control del nombre que manda el navegador
    private static String limpiarNombre(String original) {
        String nombre = original == null ? "" : original;
        nombre = nombre.substring(Math.max(nombre.lastIndexOf('/'), nombre.lastIndexOf('\\')) + 1);
        nombre = nombre.replaceAll("[\\p{Cntrl}\"]", "").trim();
        if (nombre.isEmpty()) {
            nombre = "archivo";
        }
        return nombre.length() > 200 ? nombre.substring(nombre.length() - 200) : nombre;
    }
}
