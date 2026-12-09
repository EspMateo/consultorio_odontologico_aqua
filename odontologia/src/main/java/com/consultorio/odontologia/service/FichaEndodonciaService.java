package com.consultorio.odontologia.service;

import com.consultorio.odontologia.dto.FichaEndodonciaDTO;
import com.consultorio.odontologia.entity.FichaEndodoncia;
import com.consultorio.odontologia.entity.Paciente;
import com.consultorio.odontologia.repository.FichaEndodonciaRepository;
import com.consultorio.odontologia.repository.PacienteRepository;
import com.consultorio.odontologia.repository.UsuarioRepository;
import com.consultorio.odontologia.security.SecurityUtils;
import com.consultorio.odontologia.service.util.DTOConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Fichas de endodoncia por diente. Valida que cada opción sea uno de los códigos
 * conocidos y limpia los datos del dolor cuando el motivo no incluye DOLOR.
 */
@Service
public class FichaEndodonciaService {

    public static final List<String> MOTIVOS = List.of("DOLOR", "CARIES", "TRAUMATISMO", "ESTETICA", "OTROS");
    public static final List<String> DOLOR_TIPOS = List.of("LOCALIZADO", "DIFUSO");
    public static final List<String> DOLOR_PROVOCADO = List.of("CESA_INMEDIATAMENTE", "PERSISTE");
    public static final List<String> DOLOR_ESPONTANEO = List.of("INTERMITENTE", "CONTINUO");
    public static final List<String> SENSIBILIDAD = List.of("FRIO", "CALOR", "MASTICACION");
    public static final List<String> TUMEFACCION = List.of("FACIAL", "INTRAORAL", "FISTULA", "NO_PRESENTA");
    public static final List<String> EXAMEN_CLINICO = List.of("NORMAL", "CARIES", "FRACTURADO", "CAMBIO_COLOR",
            "RESTAURADO", "COMUNICACION_BUCOCAMERAL", "SANGRADO", "OTRO");
    public static final List<String> PALPACION_BOLSA = List.of("PALPACION", "BOLSA");
    public static final List<String> PERCUSION = List.of("VERTICAL", "HORIZONTAL");
    public static final List<String> TEST_TERMICO = List.of("CESA", "PERSISTE", "ALIVIA");
    public static final List<String> TESTS_PULPARES = List.of("FRESADO", "MORDIDA", "ELECTRICO", "ANESTESIA");
    public static final List<String> TEJIDOS_PERIRRADICULARES = List.of("NORMAL", "ENSANCHE_LIGAMENTO", "OTROS");
    public static final int MAXIMO_ITEMS_RADIOGRAFICOS = 30;
    public static final List<String> CAMARA_PULPAR = List.of("NORMAL", "AMPLIA", "ATRESICA", "CALCIFICADA",
            "CALCULOS", "OBTURADA");

    @Autowired
    private FichaEndodonciaRepository fichaRepository;

    @Autowired
    private PacienteRepository pacienteRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    public List<FichaEndodonciaDTO> listar(Long pacienteId) {
        return fichaRepository.findByPacienteIdOrderByFechaCreacionDesc(pacienteId).stream()
                .map(DTOConverter::convertirFichaEndodonciaADTO)
                .toList();
    }

    @Transactional
    public FichaEndodonciaDTO crear(Long pacienteId, FichaEndodonciaDTO datos) {
        Paciente paciente = pacienteRepository.findById(pacienteId)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "Paciente no encontrado"));
        FichaEndodoncia ficha = new FichaEndodoncia();
        ficha.setPaciente(paciente);
        Long usuarioId = SecurityUtils.getUsuarioIdActual();
        if (usuarioId != null) {
            usuarioRepository.findById(usuarioId).ifPresent(ficha::setUsuario);
        }
        ficha.setFechaCreacion(LocalDateTime.now());
        aplicar(ficha, datos);
        return DTOConverter.convertirFichaEndodonciaADTO(fichaRepository.save(ficha));
    }

    @Transactional
    public FichaEndodonciaDTO actualizar(Long id, FichaEndodonciaDTO datos) {
        FichaEndodoncia ficha = fichaRepository.findById(id)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "Ficha de endodoncia no encontrada"));
        aplicar(ficha, datos);
        return DTOConverter.convertirFichaEndodonciaADTO(fichaRepository.save(ficha));
    }

    @Transactional
    public void eliminar(Long id) {
        if (!fichaRepository.existsById(id)) {
            throw new ErrorNegocio(HttpStatus.NOT_FOUND, "Ficha de endodoncia no encontrada");
        }
        fichaRepository.deleteById(id);
    }

    void aplicar(FichaEndodoncia ficha, FichaEndodonciaDTO datos) {
        if (datos == null) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "Faltan los datos de la ficha");
        }
        if (!dienteValido(datos.getDiente())) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "Elegí el diente a tratar");
        }
        Set<String> motivos = opciones(datos.getMotivos(), MOTIVOS, "motivo");
        if (motivos.isEmpty()) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "Elegí al menos un motivo de consulta");
        }
        String motivoOtro = recortar(datos.getMotivoOtro(), 255);
        if (motivos.contains("OTROS") && motivoOtro == null) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "Escribí el motivo en \"Otros\"");
        }

        ficha.setDiente(datos.getDiente());
        ficha.setMotivos(String.join(",", motivos));
        ficha.setMotivoOtro(motivos.contains("OTROS") ? motivoOtro : null);

        // Los datos del dolor solo tienen sentido si el motivo incluye DOLOR
        boolean conDolor = motivos.contains("DOLOR");
        ficha.setDolorTipo(conDolor ? una(datos.getDolorTipo(), DOLOR_TIPOS, "tipo de dolor") : null);
        ficha.setDolorZona(conDolor ? recortar(datos.getDolorZona(), 500) : null);
        ficha.setDolorProvocado(conDolor ? una(datos.getDolorProvocado(), DOLOR_PROVOCADO, "dolor provocado") : null);
        ficha.setDolorEspontaneo(conDolor ? una(datos.getDolorEspontaneo(), DOLOR_ESPONTANEO, "dolor espontáneo") : null);

        ficha.setSensibilidad(unir(opciones(datos.getSensibilidad(), SENSIBILIDAD, "sensibilidad")));
        Set<String> tumefaccion = opciones(datos.getTumefaccion(), TUMEFACCION, "tumefacción");
        if (tumefaccion.contains("NO_PRESENTA") && tumefaccion.size() > 1) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "\"No presenta\" no se puede combinar con otro tipo de tumefacción");
        }
        ficha.setTumefaccion(unir(tumefaccion));

        // Examen clínico: "Aspecto normal" no se combina con hallazgos
        Set<String> examen = opciones(datos.getExamenClinico(), EXAMEN_CLINICO, "examen clínico");
        if (examen.contains("NORMAL") && examen.size() > 1) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "\"Aspecto normal\" no se puede combinar con otros hallazgos del examen clínico");
        }
        String examenOtro = recortar(datos.getExamenClinicoOtro(), 255);
        if (examen.contains("OTRO") && examenOtro == null) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "Escribí el hallazgo en \"Otro\" del examen clínico");
        }
        ficha.setExamenClinico(unir(examen));
        ficha.setExamenClinicoOtro(examen.contains("OTRO") ? examenOtro : null);

        // Movilidad: si hay, el grado (1 a 3) es obligatorio
        Boolean movilidad = datos.getMovilidad();
        if (Boolean.TRUE.equals(movilidad)) {
            Integer grado = datos.getMovilidadGrado();
            if (grado == null || grado < 1 || grado > 3) {
                throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "Elegí el grado de movilidad (1 a 3)");
            }
            ficha.setMovilidadGrado(grado);
        } else {
            ficha.setMovilidadGrado(null);
        }
        ficha.setMovilidad(movilidad);
        ficha.setPalpacionBolsa(unir(opciones(datos.getPalpacionBolsa(), PALPACION_BOLSA, "palpación y bolsa")));
        ficha.setPercusion(unir(opciones(datos.getPercusion(), PERCUSION, "percusión")));

        ficha.setTestFrio(una(datos.getTestFrio(), TEST_TERMICO, "test de frío"));
        ficha.setTestCalor(una(datos.getTestCalor(), TEST_TERMICO, "test de calor"));
        ficha.setTestsPulpares(unir(opciones(datos.getTestsPulpares(), TESTS_PULPARES, "tests pulpares")));

        Set<String> camara = opciones(datos.getCamaraPulpar(), CAMARA_PULPAR, "cámara pulpar");
        if (camara.contains("NORMAL") && camara.size() > 1) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "\"Normal\" no se puede combinar con otros hallazgos de la cámara pulpar");
        }
        ficha.setCamaraPulpar(unir(camara));

        // Ítems libres: se descartan las filas vacías
        List<FichaEndodonciaDTO.ItemRadiografico> items = new ArrayList<>();
        if (datos.getRadiograficoItems() != null) {
            for (FichaEndodonciaDTO.ItemRadiografico item : datos.getRadiograficoItems()) {
                if (item == null) {
                    continue;
                }
                String nombre = recortar(item.getNombre(), 100);
                String descripcion = recortar(item.getDescripcion(), 500);
                if (nombre != null || descripcion != null) {
                    items.add(new FichaEndodonciaDTO.ItemRadiografico(nombre, descripcion));
                }
            }
        }
        if (items.size() > MAXIMO_ITEMS_RADIOGRAFICOS) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST,
                    "El examen radiográfico admite hasta " + MAXIMO_ITEMS_RADIOGRAFICOS + " filas");
        }
        ficha.setRadiograficoItems(DTOConverter.itemsRadiograficosAJson(items));

        Set<String> tejidos = opciones(datos.getTejidosPerirradiculares(), TEJIDOS_PERIRRADICULARES, "tejidos perirradiculares");
        if (tejidos.contains("NORMAL") && tejidos.size() > 1) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "\"Normal\" no se puede combinar con otros hallazgos de los tejidos perirradiculares");
        }
        String tejidosOtro = recortar(datos.getTejidosPerirradicularesOtro(), 255);
        if (tejidos.contains("OTROS") && tejidosOtro == null) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "Escribí el hallazgo en \"Otros\" de los tejidos perirradiculares");
        }
        ficha.setTejidosPerirradiculares(unir(tejidos));
        ficha.setTejidosPerirradicularesOtro(tejidos.contains("OTROS") ? tejidosOtro : null);
        ficha.setFechaActualizacion(LocalDateTime.now());
    }

    // FDI: cuadrantes 1-4 con dientes 1-8 (permanentes) y 5-8 con dientes 1-5 (temporales)
    static boolean dienteValido(Integer diente) {
        if (diente == null) {
            return false;
        }
        int cuadrante = diente / 10;
        int numero = diente % 10;
        if (cuadrante >= 1 && cuadrante <= 4) {
            return numero >= 1 && numero <= 8;
        }
        if (cuadrante >= 5 && cuadrante <= 8) {
            return numero >= 1 && numero <= 5;
        }
        return false;
    }

    private static Set<String> opciones(List<String> valores, List<String> validos, String campo) {
        Set<String> resultado = new LinkedHashSet<>();
        if (valores == null) {
            return resultado;
        }
        for (String valor : valores) {
            if (valor == null || valor.isBlank()) {
                continue;
            }
            if (!validos.contains(valor)) {
                throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "Valor no válido en " + campo + ": " + valor);
            }
            resultado.add(valor);
        }
        return resultado;
    }

    private static String una(String valor, List<String> validos, String campo) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        if (!validos.contains(valor)) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "Valor no válido en " + campo + ": " + valor);
        }
        return valor;
    }

    private static String unir(Set<String> valores) {
        return valores.isEmpty() ? null : String.join(",", valores);
    }

    private static String recortar(String texto, int maximo) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        String limpio = texto.trim();
        return limpio.length() > maximo ? limpio.substring(0, maximo) : limpio;
    }
}
