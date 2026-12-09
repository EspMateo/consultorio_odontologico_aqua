-- Ficha de ortodoncia (una por paciente) y categoría de los anexos, para separar
-- las fotos e imagenología de ortodoncia de los anexos de la historia clínica.
-- Aplicar antes de desplegar (producción usa ddl-auto=validate).

ALTER TABLE anexos_paciente
    ADD COLUMN categoria VARCHAR(40) NULL;

CREATE TABLE fichas_ortodoncia (
    id BIGINT NOT NULL AUTO_INCREMENT,
    paciente_id BIGINT NOT NULL,
    usuario_id BIGINT NULL,
    preparacion TEXT NULL,
    tipo_brackets TEXT NULL,
    arcos TEXT NULL,
    alineacion_arco TEXT NULL,
    alineacion_observaciones TEXT NULL,
    cierre_espacios_arco TEXT NULL,
    asentamiento_arco TEXT NULL,
    contenciones TEXT NULL,
    fecha_actualizacion DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_fichas_ortodoncia_paciente UNIQUE (paciente_id),
    CONSTRAINT fk_fichas_ortodoncia_paciente FOREIGN KEY (paciente_id) REFERENCES pacientes (id) ON DELETE CASCADE,
    CONSTRAINT fk_fichas_ortodoncia_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
);
