-- Registro de auditoría de accesos a datos clínicos (entidad RegistroAuditoria).
-- Aplicar en producción (Railway) ANTES de deployar esta versión: con
-- ddl-auto=validate el backend no arranca si la tabla no existe.

CREATE TABLE auditoria (
  id BIGINT NOT NULL AUTO_INCREMENT,
  accion VARCHAR(20) NOT NULL,
  estado INT NOT NULL,
  fecha DATETIME(6) NOT NULL,
  ip VARCHAR(45) NULL,
  metodo VARCHAR(10) NOT NULL,
  paciente_id BIGINT NULL,
  recurso VARCHAR(50) NOT NULL,
  ruta VARCHAR(255) NOT NULL,
  usuario_email VARCHAR(255) NULL,
  usuario_id BIGINT NULL,
  PRIMARY KEY (id),
  KEY idx_auditoria_fecha (fecha),
  KEY idx_auditoria_paciente (paciente_id),
  KEY idx_auditoria_usuario (usuario_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Recomendado: que el usuario de base que usa la aplicación solo tenga permisos
-- de INSERT y SELECT sobre esta tabla (sin UPDATE ni DELETE), así el registro no
-- se puede alterar ni con una cuenta comprometida.
