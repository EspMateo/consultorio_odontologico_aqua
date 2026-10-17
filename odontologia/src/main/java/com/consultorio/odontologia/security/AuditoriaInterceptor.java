package com.consultorio.odontologia.security;

import com.consultorio.odontologia.entity.RegistroAuditoria;
import com.consultorio.odontologia.repository.RegistroAuditoriaRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.lang.NonNull;
import org.springframework.lang.Nullable;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Guarda un RegistroAuditoria por cada pedido a las secciones con datos de
 * pacientes (las rutas se configuran en WebConfig): quién, qué acción, sobre qué
 * paciente, cuándo, desde qué IP y con qué resultado.
 *
 * Se ejecuta al terminar el pedido, así queda también el código de respuesta.
 * Si guardar el registro falla, se escribe en el log pero el pedido del usuario
 * no se ve afectado.
 */
@Component
public class AuditoriaInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(AuditoriaInterceptor.class);

    private final RegistroAuditoriaRepository auditoriaRepository;

    public AuditoriaInterceptor(RegistroAuditoriaRepository auditoriaRepository) {
        this.auditoriaRepository = auditoriaRepository;
    }

    @Override
    public void afterCompletion(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
                                @NonNull Object handler, @Nullable Exception ex) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return;
        }
        try {
            String ruta = request.getRequestURI();
            String recurso = recursoDe(ruta);

            RegistroAuditoria registro = new RegistroAuditoria();
            registro.setFecha(LocalDateTime.now());
            registro.setUsuarioId(SecurityUtils.getUsuarioIdActual());
            registro.setUsuarioEmail(emailActual());
            registro.setMetodo(request.getMethod().toUpperCase());
            registro.setAccion(accionPara(request.getMethod()));
            registro.setRecurso(recortar(recurso, 50));
            registro.setPacienteId(pacienteIdDe(request, recurso));
            registro.setRuta(recortar(ruta, 255));
            registro.setEstado(response.getStatus());
            registro.setIp(recortar(request.getRemoteAddr(), 45));

            auditoriaRepository.save(registro);
        } catch (Exception e) {
            log.error("No se pudo guardar el registro de auditoría de {} {}",
                    request.getMethod(), request.getRequestURI(), e);
        }
    }

    private static String accionPara(String metodo) {
        switch (metodo.toUpperCase()) {
            case "GET":
                return "CONSULTA";
            case "POST":
                return "ALTA";
            case "PUT":
            case "PATCH":
                return "MODIFICACION";
            case "DELETE":
                return "BAJA";
            default:
                return metodo.toUpperCase();
        }
    }

    // "/api/historia-clinica/paciente/5" -> "historia-clinica"
    private static String recursoDe(String ruta) {
        String resto = ruta.startsWith("/api/") ? ruta.substring(5) : ruta;
        int barra = resto.indexOf('/');
        return barra >= 0 ? resto.substring(0, barra) : resto;
    }

    // Toma el paciente de la ruta: {pacienteId} en cualquier sección, o {id} en /api/pacientes/{id}
    @SuppressWarnings("unchecked")
    private static Long pacienteIdDe(HttpServletRequest request, String recurso) {
        Object atributo = request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        if (!(atributo instanceof Map)) {
            return null;
        }
        Map<String, String> variables = (Map<String, String>) atributo;
        String valor = variables.get("pacienteId");
        if (valor == null && "pacientes".equals(recurso)) {
            valor = variables.get("id");
        }
        if (valor == null) {
            return null;
        }
        try {
            return Long.valueOf(valor);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String emailActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return recortar(auth.getName(), 255);
    }

    private static String recortar(String valor, int maximo) {
        return valor == null || valor.length() <= maximo ? valor : valor.substring(0, maximo);
    }
}
