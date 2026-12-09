-- Migración para producción (Railway), donde ddl-auto=validate no crea el esquema solo.
-- Aplicar ANTES de deployar el backend con la ficha de endodoncia.
-- radiografico_items guarda en JSON la lista de ítems del examen radiográfico ([{"nombre", "descripcion"}]).
-- Las opciones múltiples (motivos, sensibilidad, tumefacción, examen clínico, etc.) se guardan separadas por coma.

CREATE TABLE fichas_endodoncia (
  id BIGINT NOT NULL AUTO_INCREMENT,
  paciente_id BIGINT NOT NULL,
  usuario_id BIGINT NULL,
  diente INT NOT NULL,
  motivos VARCHAR(100) NOT NULL,
  motivo_otro VARCHAR(255) NULL,
  dolor_tipo VARCHAR(20) NULL,
  dolor_zona VARCHAR(500) NULL,
  dolor_provocado VARCHAR(30) NULL,
  dolor_espontaneo VARCHAR(30) NULL,
  sensibilidad VARCHAR(60) NULL,
  tumefaccion VARCHAR(60) NULL,
  examen_clinico VARCHAR(150) NULL,
  examen_clinico_otro VARCHAR(255) NULL,
  movilidad BIT(1) NULL,
  movilidad_grado INT NULL,
  palpacion_bolsa VARCHAR(30) NULL,
  percusion VARCHAR(30) NULL,
  test_frio VARCHAR(20) NULL,
  test_calor VARCHAR(20) NULL,
  tests_pulpares VARCHAR(100) NULL,
  camara_pulpar VARCHAR(100) NULL,
  radiografico_items TEXT NULL,
  tejidos_perirradiculares VARCHAR(60) NULL,
  tejidos_perirradiculares_otro VARCHAR(255) NULL,
  fecha_creacion DATETIME(6) NOT NULL,
  fecha_actualizacion DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  INDEX idx_fichas_endodoncia_paciente (paciente_id),
  CONSTRAINT fk_fichas_endodoncia_paciente FOREIGN KEY (paciente_id) REFERENCES pacientes (id) ON DELETE CASCADE,
  CONSTRAINT fk_fichas_endodoncia_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
);
