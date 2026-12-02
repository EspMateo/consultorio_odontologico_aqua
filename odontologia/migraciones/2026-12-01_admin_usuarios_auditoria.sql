-- Migración para producción (Railway), donde ddl-auto=validate no crea el esquema solo.
-- Aplicar ANTES de deployar el backend con el nuevo modo ADMIN (gestión de usuarios,
-- supervisión de solo lectura y auditoría).

-- Baja lógica, fecha de alta, último login y contraseña temporal.
-- NULL en los usuarios existentes: activo NULL cuenta como activo.
ALTER TABLE usuarios
  ADD COLUMN activo BIT(1) NULL,
  ADD COLUMN creado_en DATETIME(6) NULL,
  ADD COLUMN ultimo_login DATETIME(6) NULL,
  ADD COLUMN debe_cambiar_password BIT(1) NULL;

UPDATE usuarios SET activo = b'1' WHERE activo IS NULL;

-- Registro de cada consulta del ADMIN al detalle de un paciente o una historia clínica
CREATE TABLE auditoria_admin (
  id BIGINT NOT NULL AUTO_INCREMENT,
  admin_id BIGINT NOT NULL,
  admin_email VARCHAR(255) NOT NULL,
  fecha_hora DATETIME(6) NOT NULL,
  tipo_dato VARCHAR(30) NOT NULL,
  recurso_id BIGINT NOT NULL,
  PRIMARY KEY (id),
  INDEX idx_auditoria_admin_fecha (fecha_hora),
  INDEX idx_auditoria_admin_admin (admin_id)
);

-- "Olvidé mi contraseña": código de 6 dígitos por mail (solo se guarda el hash)
CREATE TABLE recuperaciones_password (
  id BIGINT NOT NULL AUTO_INCREMENT,
  usuario_id BIGINT NOT NULL,
  codigo_hash VARCHAR(255) NOT NULL,
  codigo_expira DATETIME(6) NOT NULL,
  intentos INT NOT NULL,
  ultimo_envio DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_recuperaciones_password_usuario (usuario_id)
);
