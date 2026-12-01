-- Migración para producción (Railway), donde ddl-auto=validate no crea el esquema solo.
-- Aplicar ANTES de deployar el backend con los recordatorios de cita por WhatsApp.

ALTER TABLE citas
  ADD COLUMN recordatorio_enviado BIT(1) NULL;

-- Las citas que ya pasaron no se recuerdan
UPDATE citas SET recordatorio_enviado = b'1' WHERE fecha < CURDATE();
