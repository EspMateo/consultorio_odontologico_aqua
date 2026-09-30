-- Migración para producción (Railway), donde ddl-auto=validate no crea el esquema solo.
-- Aplicar ANTES de deployar el backend con roles, refresh tokens y registro con verificación.

ALTER TABLE usuarios
  ADD COLUMN rol ENUM('ADMIN','USER') NULL,
  ADD COLUMN token_version INT NULL;

CREATE TABLE registros_pendientes (
  id BIGINT NOT NULL AUTO_INCREMENT,
  codigo_expira DATETIME(6) NULL,
  codigo_hash VARCHAR(255) NULL,
  creado DATETIME(6) NOT NULL,
  email VARCHAR(255) NOT NULL,
  email_verificado BIT(1) NOT NULL,
  intentos_codigo INT NOT NULL,
  name VARCHAR(100) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  ultimo_envio DATETIME(6) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_registros_pendientes_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE refresh_tokens (
  id BIGINT NOT NULL AUTO_INCREMENT,
  expira DATETIME(6) NOT NULL,
  token_hash VARCHAR(64) NOT NULL,
  usuario_id BIGINT NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_refresh_tokens_hash (token_hash)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
