# Registro de cambios

Qué se subió en cada entrega. Lo más nuevo arriba.

---

## 2026-12-14 — producción en Railway + Vercel, mails por Brevo y admins por defecto

- Backend deployado en un proyecto nuevo de Railway (`consultorio-aqua`, con su MySQL) y frontend en Vercel apuntando a él.
- Railway (plan Hobby) bloquea SMTP: si está `BREVO_API_KEY`, los mails salen por la API HTTPS de Brevo con remitente `MAIL_USERNAME` (verificado en Brevo). Sin esa variable siguen saliendo por Gmail, como en local.
- Los mails de `ADMIN_EMAIL` tienen cuenta ADMIN desde el arranque: si no existe, se crea con una contraseña temporal enviada por mail. El registro público queda para los doctores.
- Bot de WhatsApp: "Hablar con alguien" solo aparece si está `WHATSAPP_TELEFONO_CONTACTO`, y deriva a ese número. Antes prometía que alguien iba a responder por el chat, pero ese chat no lo lee nadie.
- Bot de WhatsApp: "Mis turnos" tiene el botón "Cancelar un turno": el paciente elige el turno, confirma y la cita se borra (la historia clínica de esa cita se conserva). Solo puede cancelar turnos próximos de su propio número. Sin cambios en la base.
- Bot de WhatsApp: botón "No, gracias" en el menú (el bot se despide). Un texto suelto en el menú ("ok", "gracias") ya no reenvía el menú; vuelve con "menu"/"hola" o tras 30 minutos sin hablar.

---

## 2026-12-09 — historial en la historia clínica, ficha de ortodoncia y carga con skeleton

### Historia clínica: historial y trabajo realizado
- Arriba de la historia clínica, una tabla con todas las historias del paciente (fecha, trabajo realizado, áreas trabajadas, profesional). Tocar una fila amplía el detalle de esa historia; "Ver" la abre completa en el formulario.
- Las áreas trabajadas no se marcan a mano: se registran solas cuando se guarda cada ficha del paciente (odontograma, periodontograma, periodoncia, endodoncia, ortodoncia y sus archivos, diagnóstico, plan de tratamiento, presupuesto, anexos) y el historial muestra las del día de cada consulta. Periodoncia, presupuesto y diagnóstico cuentan en su propia fecha; el resto, el día en que se guardó.
- Tocar un área del historial abre esa pestaña en esa fecha: periodoncia y presupuesto con el registro de ese día, endodoncia con la ficha creada o modificada ese día; diagnóstico y plan de tratamiento abren su ventana y anexos baja a esa sección.
- Sección nueva "Trabajo realizado": texto con qué se le hizo al paciente en la consulta.
- Periodoncia: el selector de fechas mostraba el día anterior (zona horaria); ahora muestra la fecha guardada.
- **Base de datos:** columna nueva `historia_clinica.trabajo_realizado` y tabla nueva `actividad_paciente`, que la migración llena con las fechas reales de lo ya guardado (los tratamientos no, porque su fecha es la de inicio planificada). En producción aplicar `migraciones/2026-12-09_historia_trabajo_realizado.sql` después de `2026-12-09_fichas_ortodoncia.sql` y antes de deployar el backend.

### Ortodoncia (nuevo)
- Pantalla `/dashboard/pacientes/ortodoncia/:id`, una ficha por paciente: estudios complementarios (fotos e imagenología, con subida de archivos, miniaturas de las primeras 8 imágenes y visor dentro de la página), preparación / pretratamiento, instalación (tipo de brackets, arcos), primera fase de alineación y nivelamiento (arco y observaciones), segunda fase de cierre de espacios (arco), tercera fase de asentamiento (arco) y contenciones. Todo en texto libre.
- Se abre desde la tabla de pacientes cuando el paciente tiene un tratamiento activo "Ortodoncia".
- API nueva `/api/ortodoncia/paciente/{id}` (GET y PUT). Los anexos aceptan una `categoria` (`ORTODONCIA_FOTOS`, `ORTODONCIA_IMAGENOLOGIA`); los de la historia clínica siguen sin categoría y no muestran los de ortodoncia.
- **Base de datos:** tabla nueva `fichas_ortodoncia` y columna `anexos_paciente.categoria`. En producción aplicar `migraciones/2026-12-09_fichas_ortodoncia.sql` antes de deployar el backend.

### Carga con skeleton
- Historia clínica, odontograma, presupuesto, periodoncia, endodoncia, ortodoncia y editar paciente muestran su skeleton la primera vez que se abren en la sesión, como las pestañas principales.

---

## 2026-12-09 — ficha de endodoncia, plan de tratamiento y tabla de pacientes

### Endodoncia (nuevo)
- Pantalla `/dashboard/pacientes/endodoncia/:id`: una ficha por diente (numeración FDI, permanentes y temporales) con motivo de consulta (dolor, caries, traumatismo, estética, otros), descripción del dolor (localizado/difuso, zona, provocado, espontáneo), sensibilidad (frío, calor, masticación), tumefacción (facial, intraoral, fístula, no presenta), examen clínico (aspecto normal, caries, fracturado, cambio de color, restaurado, comunicación bucocameral, sangrado, otro), examen perirradicular y periodontal (movilidad con grado 1 a 3, palpación, bolsa, percusión vertical u horizontal), test de sensibilidad pulpar (frío y calor: cesa, persiste o alivia; tests de fresado, mordida, eléctrico y anestesia) examen radiográfico (cámara pulpar: normal, amplia, atrésica, calcificada, cálculos, obturada; más 4 filas de nombre de conducto con su descripción, ampliables con "Agregar fila") y tejidos perirradiculares (normal, ensanche de ligamento, otros). Lista de fichas guardadas para verlas, modificarlas o eliminarlas.
- Se abre desde la tabla de pacientes cuando el paciente tiene un tratamiento activo "Endodoncia".
- API nueva `/api/endodoncia` (listar por paciente, crear, modificar, eliminar).
- **Base de datos:** tabla nueva `fichas_endodoncia`. En producción aplicar `migraciones/2026-12-09_fichas_endodoncia.sql` antes de deployar el backend.

### Plan de tratamiento
- El formulario está directo en la pantalla, sin el botón "Crear nuevo tratamiento". Los tratamientos se eligen tocando opciones (endodoncia, ortodoncia, periodoncia, prótesis, urgencia, implante; "Otro" deja escribir el nombre) y se pueden marcar varios: se crea uno por cada uno, con la misma descripción y datos.
- Editar un tratamiento usa las mismas opciones.
- Corregido: con más de un tratamiento activo, "Editar" abría los datos de otro.

### Tabla de pacientes
- Las acciones quedan: Historia clínica (con una flecha que despliega Odontograma, Presupuesto y los tratamientos activos del paciente), Editar, Expediente y Eliminar, todos con el mismo estilo.
- Periodoncia y Endodoncia aparecen en la flecha solo si el paciente tiene ese tratamiento activo; los demás tratamientos abren el plan de tratamiento.
- El menú ya no queda cortado en las últimas filas.

### Anexos
- "Ver" abre el anexo en un visor dentro de la misma página, no en otra pestaña. Imágenes (JPG, PNG, GIF, WEBP, BMP), PDF y TXT se ven ahí; con las flechas (o las teclas izquierda/derecha) se pasa al siguiente anexo, Escape cierra. Los tipos que el navegador no muestra (Word, DICOM, TIFF, HEIC) ofrecen Descargar.

### Odontograma
- Sin el logo de la librería al lado del título.

---

## 2026-12-09 — carga con skeleton, introducción en cada pantalla y menos texto

### Carga con skeleton
- La primera vez que se abre cada pestaña en la sesión se ve un esqueleto de la pantalla (0,8 a 1,2 s) mientras se cargan los datos. Las visitas siguientes son instantáneas. Se reinicia al iniciar o cerrar sesión.
- Pestañas: Inicio, Pacientes, Control Financiero, Horarios, Mi perfil y, para el admin, Usuarios y Supervisión.

### Introducción
- Botón "i" al lado del título de cada pantalla (Inicio, Pacientes, Historia clínica, Periodoncia, Presupuesto, Editar paciente, Control Financiero, Horarios, Mi perfil, Usuarios y Supervisión): recorre la pantalla resaltando cada parte y explicando qué hace, como el del odontograma.

### Menos texto
- Se quitaron los subtítulos descriptivos (Horarios, Control Financiero, Mi perfil, Editar paciente, Supervisión) y la ayuda de "Se atiende ahora"; lo que explicaban quedó en la introducción.
- Odontograma y periodontograma: el título dice solo "Odontograma", sin el subtítulo de idioma/numeración, sin el selector de idioma y sin el botón de modo oscuro.

---

## 2026-12-09 — sin emojis ni mensajes de éxito

- Se quitaron los emojis de toda la app y del bot de WhatsApp. En el resumen del turno del bot ahora dice "Fecha:", "Hora:", "Profesional:" y "Motivo:".
- Al guardar, editar o eliminar ya no aparece "... exitosamente": se cierra el modal o se vuelve a la pantalla anterior. Los errores se siguen mostrando.
- Login, editar paciente y cambiar contraseña pasan a la siguiente pantalla enseguida, sin esperar 1,5 s.
- Sin cambios de base ni de API.

---

## 2026-12-05 — estilo más sobrio, calendario y Mi perfil

### Estilo
- Toda la app con un look más serio: esquinas casi rectas (máx. 4px), sin degradados, sombras suaves, sin "saltitos" al pasar el mouse, sin barritas de color decorativas y fondo gris neutro.
- Control Financiero: encabezados de tabla claros, tarjetas de resumen sin borde de color, títulos sin mayúsculas.
- Historia clínica: se quitó el texto de ayuda bajo el selector de cita.

### Calendario (Inicio)
- En la vista **Mes** los días con citas se marcan con un tono y la cantidad de citas; el detalle se ve al hacer click en el día. Semana y Día siguen mostrando cada cita.

### Mi perfil
- El botón "Contraseña" del encabezado se reemplazó por el nombre/avatar, que lleva a **Mi perfil** (`/dashboard/perfil`, y `/admin/perfil` para el admin).
- Se puede cambiar el nombre; el mail se muestra pero no se edita. Desde ahí se accede a "Cambiar contraseña".
- API: `GET/PUT /api/perfil` (USER y ADMIN). Sin cambios de base.

---

## 2026-12-04 — editar horarios y anexos de la historia clínica

### Horarios de atención
- Botón **Editar** en cada horario: carga el horario en el formulario, que pasa a "Guardar cambios" / "Cancelar". Nuevo `PUT /api/horarios/{id}` con las mismas validaciones (sin superponerse con los otros horarios del mismo día).

### Anexos de la historia clínica
- Nueva sección **Anexos** al final de la historia clínica: subir (click o arrastrar, varios a la vez, con descripción opcional), ver, descargar y eliminar archivos del paciente.
- Se aceptan PDF, imágenes (JPG, PNG, TIFF, HEIC...), DICOM (`.dcm`), Word y TXT, hasta 20 MB cada uno.
- Los anexos son del paciente (no de una consulta) y se guardan en la base (`anexos_paciente`, LONGBLOB), porque el disco de Railway no es persistente. Si se borra el paciente se borran sus anexos.
- API: `GET/POST /api/anexos/paciente/{pacienteId}`, `GET /api/anexos/{id}/archivo`, `DELETE /api/anexos/{id}` (solo USER).
- **Deploy:** aplicar `migraciones/2026-12-04_anexos_paciente.sql` antes de subir el backend.

---

## 2026-12-01 — seguridad y nuevo modo ADMIN

### Secretos fuera del repo
- Toda la configuración sensible (DB, `JWT_SECRET`, mail, WhatsApp) se lee de **variables de entorno**, sin valores por defecto. Si falta una obligatoria, el backend **no arranca** y dice cuáles faltan (`ValidadorConfiguracion`).
- Prod usa `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` (antes `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`).
- `.env.example` en el backend y en el frontend; `.env` no se versiona. Las docs ya no tienen credenciales.
- `app.admin-email` (`ADMIN_EMAIL`) acepta varios mails separados por coma.

### El ADMIN pasa a ser administrador de la aplicación
- **Ya no usa el consultorio:** pacientes, citas, historias, horarios, etc. son solo para usuarios normales (403 para el ADMIN). Al loguearse va a `/admin`.
- **Usuarios** (`/admin/usuarios`):
  - Listado con filtro por estado (pendiente, activo, inactivo) y búsqueda.
  - Aprobar/rechazar registros, alta manual, editar nombre/email/rol.
  - **Baja lógica** (no se borra nada; no puede entrar y sus sesiones se cierran), reactivar.
  - Resetear contraseña: se manda una temporal por mail y hay que cambiarla al entrar (`/cambiar-password`).
  - Un admin no puede darse de baja ni quitarse el rol, y siempre queda al menos un ADMIN activo.
- **Supervisión** (`/admin/supervision`), **solo lectura**:
  - Resumen general, y pestañas de pacientes, citas, historias clínicas, actividad por usuario y auditoría, con tablas paginadas y filtros.
  - En el backend solo acepta GET; cualquier otro método se rechaza.
  - Ver el detalle de un paciente o de una historia clínica queda **auditado** (admin, fecha y hora, tipo de dato e id).
  - Las citas canceladas no se pueden contar: cancelar una cita la borra.
- Se guarda la fecha de alta y la del último login de cada usuario.

### Contraseñas
- **Cambiar mi contraseña:** botón "Contraseña" en el dashboard y "Cambiar contraseña" en el panel admin. Pide la actual y la nueva (mínimo 8); cierra las otras sesiones.
- **¿Olvidaste tu contraseña?** en el login: llega un código de 6 dígitos al mail (vence en 15 minutos, 5 intentos) y con él se elige una contraseña nueva, sin depender de un admin. La respuesta es la misma exista o no la cuenta.
- El login ya no muestra el error de email encima del campo de contraseña.

### Para deployar
- Aplicar `migraciones/2026-12-01_admin_usuarios_auditoria.sql` en Railway antes de deployar el backend.
- Cargar las variables de entorno nuevas (ver `SETUP_GUIDE.md`, Paso 2).

---

## 2026-11-30 — branch `feature/usuarios-ambientes`

Parte de `agenteAgenda`. Commits: `9a63c11`, `26340c1`, `762125c`, `c821314`, `2338bcb`.

### Registro y login
- El registro pide **nombre completo**.
- La contraseña pide **mínimo 5 caracteres**, tanto en la web como en el backend (antes eran 8).
- Hay un botón para **ver u ocultar la contraseña** (componente `PasswordInput`) en el registro y en el login.

### Agenda y citas
- **No se pueden agendar citas en fechas u horas que ya pasaron**: lo bloquea la web y también el backend.
  - Una cita pasada se puede corregir sin cambiarle la fecha.
  - En el calendario, los días pasados aparecen en gris y no muestran "Agendar Nueva Cita".
- **Turnos de 30 minutos:**
  - Para elegir la hora (`HoraTurnoSelect`) solo se ofrecen los turnos libres según los horarios de atención.
  - Cada cita ocupa un turno.
  - El backend rechaza las citas que se superponen con otra (409 "Ese horario ya está ocupado").
  - `GET /api/citas/disponibles?fecha=` toma por defecto al usuario logueado y acepta `excluirCitaId` para cuando se edita una cita.
- **Al dar de alta un paciente se crea su cita:**
  - Con "Se atiende ahora" (opción por defecto), la consulta queda como una cita de este momento.
  - Si no, se agenda una cita para la fecha y hora elegidas.
- **Corrección:** el día de "hoy" se calcula con la hora local de Uruguay, no en UTC (antes, después de las 21 h la app ya tomaba el día siguiente).

### Historia clínica
- **Una historia por cita:**
  - Arriba se elige la **consulta** (las citas del paciente hasta hoy) y la historia se guarda para esa cita.
  - Las citas que ya tienen historia se marcan con ✓.
  - Por defecto se abre la más reciente.
- **"+ Atención sin turno (ahora)"**: crea una cita para este momento cuando el paciente vino sin turno.
- Una cita sin historia arranca con su motivo y con los **antecedentes de la última historia** del paciente.
- **Antecedentes:**
  - Está más arriba (justo después del motivo).
  - Se llama solo "Antecedentes".
  - Es **obligatorio**.
- **Barra de secciones** fija arriba para saltar a cada parte de la historia.
- Si se borra una cita, su historia no se pierde: queda como "Historia sin cita asociada".
- Queda un solo botón **Guardar**; se sacó "Modificar".

### Odontograma (versión móvil)
- La grilla de dientes se puede deslizar con el dedo (antes se cortaba).
- En "Estado periodontal" la columna de nombres es más angosta en el celular.

### Recordatorio de citas por WhatsApp
- Cada 10 minutos el backend busca las citas de las próximas 24 horas y le avisa al paciente por WhatsApp, una sola vez por cita (`RecordatorioCitaService`).
- Si la cita cambia de fecha u hora, se vuelve a recordar.
- **Número usado:** el WhatsApp con el que el paciente habló con el bot o, si no tiene, su celular uruguayo (09XXXXXXX).
- **Plantilla de Meta:**
  - Usa la plantilla **`recordatorio_cita`** (idioma `es`, categoría UTILITY), creada en la WABA el 2026-11-30.
  - Hasta que Meta la apruebe, los envíos fallan con #132001 y se reintentan solos.
- **Configuración:**
  - `RECORDATORIOS_HABILITADOS`
  - `RECORDATORIOS_HORAS_ANTES` (24)
  - `RECORDATORIOS_INTERVALO_MS` (600000)
  - `WHATSAPP_PLANTILLA_RECORDATORIO`
  - `WHATSAPP_PLANTILLA_IDIOMA`

### Desarrollo
- `npm run dev:movil` (con `.env.movil`) sirve para abrir la app desde el celular por un túnel: Vite reenvía `/api` al backend local.

### Para producción (Railway, `ddl-auto=validate`)
Aplicar antes de deployar:
- `migraciones/2026-11-30_historia_clinica_por_cita.sql`: agrega `historia_clinica.cita_id` (única, FK a `citas`).
- `migraciones/2026-11-30_recordatorio_citas.sql`: agrega `citas.recordatorio_enviado`.

### Datos locales (solo la base de desarrollo, no van al repo)
- Se borraron todos los pacientes y sus datos. Hay un backup previo en el scratchpad de la sesión.
- Se crearon 3 pacientes de prueba: Lucía Fernández, Martín Rodríguez y Sofía Pereira.
- Hay un usuario temporal `qa.movil@test.localhost` para pruebas. Se borra cuando se creen los usuarios definitivos.

---

## 2026-11-27 — branch `agenteAgenda`

- `155d658`: bot de WhatsApp para agendar turnos y horarios de atención.
- `95d4c76`: se eliminó la versión de escritorio (Electron); la app es solo web.
- `6291b1a`: versión móvil (pestañas abajo, pacientes en tarjetas).
- `0267481`: modo `dev:movil`.
