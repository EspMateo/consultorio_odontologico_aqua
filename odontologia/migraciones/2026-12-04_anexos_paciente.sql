-- Migración para producción (Railway), donde ddl-auto=validate no crea el esquema solo.
-- Aplicar ANTES de deployar el backend con los anexos de la historia clínica.
-- El contenido se guarda en la base: revisar que max_allowed_packet de MySQL sea >= 32M
-- (en MySQL 8 el valor por defecto es 64M).

CREATE TABLE anexos_paciente (
  id BIGINT NOT NULL AUTO_INCREMENT,
  paciente_id BIGINT NOT NULL,
  usuario_id BIGINT NULL,
  nombre_archivo VARCHAR(255) NOT NULL,
  tipo_contenido VARCHAR(150) NOT NULL,
  tamanio_bytes BIGINT NOT NULL,
  descripcion VARCHAR(500) NULL,
  fecha_subida DATETIME(6) NOT NULL,
  contenido LONGBLOB NOT NULL,
  PRIMARY KEY (id),
  INDEX idx_anexos_paciente_paciente (paciente_id),
  CONSTRAINT fk_anexos_paciente_paciente FOREIGN KEY (paciente_id) REFERENCES pacientes (id) ON DELETE CASCADE,
  CONSTRAINT fk_anexos_paciente_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
);
