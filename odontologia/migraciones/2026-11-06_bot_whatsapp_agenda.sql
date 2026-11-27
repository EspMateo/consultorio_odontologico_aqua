-- Migración para producción (Railway), donde ddl-auto=validate no crea el esquema solo.
-- Aplicar ANTES de deployar el backend con el bot de WhatsApp y los horarios de atención.

ALTER TABLE citas
  ADD COLUMN origen ENUM('APP','WHATSAPP') NULL;

ALTER TABLE pacientes
  ADD COLUMN whatsapp VARCHAR(20) NULL;

CREATE INDEX idx_pacientes_whatsapp ON pacientes (whatsapp);

CREATE TABLE horarios_atencion (
  id BIGINT NOT NULL AUTO_INCREMENT,
  usuario_id BIGINT NOT NULL,
  dia_semana ENUM('MONDAY','TUESDAY','WEDNESDAY','THURSDAY','FRIDAY','SATURDAY','SUNDAY') NOT NULL,
  hora_inicio TIME(6) NOT NULL,
  hora_fin TIME(6) NOT NULL,
  duracion_minutos INT NOT NULL,
  PRIMARY KEY (id),
  KEY idx_horarios_atencion_usuario (usuario_id),
  CONSTRAINT fk_horarios_atencion_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE conversaciones_whatsapp (
  id BIGINT NOT NULL AUTO_INCREMENT,
  telefono VARCHAR(20) NOT NULL,
  estado ENUM('MENU','ELIGIENDO_DOCTOR','ELIGIENDO_FECHA','ELIGIENDO_HORA','PIDIENDO_NOMBRE','PIDIENDO_CI','PIDIENDO_MOTIVO','CONFIRMANDO') NOT NULL,
  doctor_id BIGINT NULL,
  fecha DATE NULL,
  hora TIME(6) NULL,
  offset_horas INT NULL,
  nombre VARCHAR(100) NULL,
  apellido VARCHAR(100) NULL,
  ci BIGINT NULL,
  motivo VARCHAR(200) NULL,
  paciente_id BIGINT NULL,
  actualizado DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_conversaciones_whatsapp_telefono (telefono)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE mensajes_whatsapp_procesados (
  id BIGINT NOT NULL AUTO_INCREMENT,
  wamid VARCHAR(128) NOT NULL,
  recibido DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mensajes_whatsapp_procesados_wamid (wamid)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
