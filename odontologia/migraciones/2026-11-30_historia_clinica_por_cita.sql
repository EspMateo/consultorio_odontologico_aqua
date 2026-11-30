-- Migración para producción (Railway), donde ddl-auto=validate no crea el esquema solo.
-- Aplicar ANTES de deployar el backend con la historia clínica ligada a citas.
-- Una historia por cita; las historias viejas quedan con cita_id NULL.

ALTER TABLE historia_clinica
  ADD COLUMN cita_id BIGINT NULL,
  ADD CONSTRAINT uk_historia_clinica_cita UNIQUE (cita_id),
  ADD CONSTRAINT fk_historia_clinica_cita FOREIGN KEY (cita_id) REFERENCES citas (id);
