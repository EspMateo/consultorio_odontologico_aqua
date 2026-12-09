-- Historia clínica: qué se le hizo al paciente en la consulta, y registro de las
-- áreas trabajadas por día (actividad_paciente), que el historial muestra según la
-- fecha de cada consulta. Aplicar antes de desplegar (producción usa ddl-auto=validate).

ALTER TABLE historia_clinica
    ADD COLUMN trabajo_realizado TEXT NULL;

CREATE TABLE actividad_paciente (
    id BIGINT NOT NULL AUTO_INCREMENT,
    paciente_id BIGINT NOT NULL,
    fecha DATE NOT NULL,
    area VARCHAR(30) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_actividad_paciente_dia_area UNIQUE (paciente_id, fecha, area),
    CONSTRAINT fk_actividad_paciente_paciente FOREIGN KEY (paciente_id) REFERENCES pacientes (id) ON DELETE CASCADE
);

-- Actividad de lo que ya estaba guardado, con las fechas reales de cada registro.
-- Los tratamientos no se cargan: su fecha de inicio es la planificada, no la del cambio.
INSERT IGNORE INTO actividad_paciente (paciente_id, fecha, area)
SELECT paciente_id, DATE(fecha_creacion), 'ODONTOGRAMA' FROM odontogramas WHERE paciente_id IS NOT NULL AND fecha_creacion IS NOT NULL
UNION SELECT paciente_id, DATE(fecha_modificacion), 'ODONTOGRAMA' FROM odontogramas WHERE paciente_id IS NOT NULL AND fecha_modificacion IS NOT NULL
UNION SELECT paciente_id, DATE(fecha_creacion), 'PERIODONTOGRAMA' FROM periodontogramas WHERE paciente_id IS NOT NULL AND fecha_creacion IS NOT NULL
UNION SELECT paciente_id, DATE(fecha_modificacion), 'PERIODONTOGRAMA' FROM periodontogramas WHERE paciente_id IS NOT NULL AND fecha_modificacion IS NOT NULL
UNION SELECT paciente_id, fecha_registro, 'PERIODONCIA' FROM periodoncia WHERE paciente_id IS NOT NULL AND fecha_registro IS NOT NULL
UNION SELECT paciente_id, DATE(fecha_creacion), 'ENDODONCIA' FROM fichas_endodoncia
UNION SELECT paciente_id, DATE(fecha_actualizacion), 'ENDODONCIA' FROM fichas_endodoncia
UNION SELECT paciente_id, DATE(fecha_actualizacion), 'ORTODONCIA' FROM fichas_ortodoncia
UNION SELECT paciente_id, fecha_diagnostico, 'DIAGNOSTICO' FROM diagnosticos WHERE paciente_id IS NOT NULL AND fecha_diagnostico IS NOT NULL
UNION SELECT paciente_id, fecha_registro, 'PRESUPUESTO' FROM presupuestos WHERE paciente_id IS NOT NULL AND fecha_registro IS NOT NULL
UNION SELECT paciente_id, DATE(fecha_subida), IF(categoria LIKE 'ORTODONCIA%', 'ORTODONCIA', 'ANEXOS') FROM anexos_paciente;
