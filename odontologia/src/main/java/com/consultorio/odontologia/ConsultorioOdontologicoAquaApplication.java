package com.consultorio.odontologia;

import com.consultorio.odontologia.config.ValidadorConfiguracion;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableAsync
public class ConsultorioOdontologicoAquaApplication {

	public static void main(String[] args) {
		SpringApplication app = new SpringApplication(ConsultorioOdontologicoAquaApplication.class);
		// Corta el arranque si falta un secreto obligatorio (variables de entorno)
		app.addListeners(new ValidadorConfiguracion());
		app.run(args);
	}

}