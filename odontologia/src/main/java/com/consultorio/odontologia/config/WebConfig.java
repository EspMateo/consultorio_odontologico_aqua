package com.consultorio.odontologia.config;

import com.consultorio.odontologia.security.AuditoriaInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    // Secciones de la API con datos de pacientes: todo acceso queda auditado.
    // Al agregar un controller nuevo con datos clínicos, sumar su ruta acá.
    private static final String[] RUTAS_CLINICAS = {
            "/api/pacientes/**",
            "/api/historia-clinica/**",
            "/api/diagnosticos/**",
            "/api/tratamientos/**",
            "/api/odontogramas/**",
            "/api/periodoncia/**",
            "/api/periodontograma/**",
            "/api/presupuesto/**",
            "/api/citas/**"
    };

    private final AuditoriaInterceptor auditoriaInterceptor;

    public WebConfig(AuditoriaInterceptor auditoriaInterceptor) {
        this.auditoriaInterceptor = auditoriaInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(auditoriaInterceptor).addPathPatterns(RUTAS_CLINICAS);
    }
}
