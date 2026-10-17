# Informe de ciberseguridad — Consultorio Odontológico AQUA

**Fecha:** 16/10/2026 · **Rama:** `rebuildAqua` · **Alcance:** aplicación web (backend Spring Boot en Railway, frontend React en Vercel)

## Resumen

La aplicación ya tenía una base de seguridad bien armada: login con JWT y refresh token rotativo, contraseñas con bcrypt, registro con código por mail y aprobación de un administrador, y todos los endpoints protegidos salvo `/api/auth/**`.

Sobre esa base se hicieron dos revisiones:

- **Primera revisión:** se corrigieron 9 problemas de configuración, manejo de errores y dependencias.
- **Segunda revisión:** se encontraron 12 problemas más. Se corrigieron 3 (los puntos 10, 13 y 15) y los otros 9 quedan pendientes, en la sección "Pendientes".

Los cambios se compilaron y se probaron levantando el backend. También se levantó la versión anterior para confirmar que los problemas eran reales (ver "Verificación").

Todavía no hay nada desplegado, así que ninguno de estos problemas llegó a exponer datos reales. La app de escritorio (Electron) quedó fuera del alcance porque no se va a usar.

> El detalle técnico de cada revisión, incluidas las anteriores a este informe, está en `auditoria_seguridad_aqua.md`.

---

## Cambios realizados

### Primera revisión

| # | Problema | Riesgo | Dónde | Solución |
|---|---|---|---|---|
| 1 | El administrador caía por defecto en `marco@gmail.com` si faltaba `ADMIN_EMAIL` | Crítico: el dueño de esa casilla podía registrarse y quedar como ADMIN | `application.properties`, `AdminBootstrap.java` | Sin valor por defecto; el backend no arranca si falta `ADMIN_EMAIL` |
| 2 | Contraseñas de MySQL locales escritas en el código y la documentación de un repo público | Alto si se reutilizan en otro servicio | `application*.properties`, `CLAUDE.md`, `SETUP_GUIDE.md`, `INSTRUCCIONES_LOCALHOST.md` | Se leen de `DB_USER` / `DB_PASSWORD` (variables de entorno o `~/.consultorioAqua/config.properties`, fuera del repo) |
| 3 | La IP del cliente se tomaba de un encabezado que el atacante puede inventar | Alto: se salteaban el bloqueo de login y el límite de registros, y se podía usar el Gmail del consultorio para spam | `application-prod.properties`, `AuthController.java` | `forward-headers-strategy=native` (solo confía en proxies internos) y tope total de 30 mails de registro por hora |
| 4 | Conexión a la base de producción sin cifrar (`useSSL=false`) | Alto: datos de pacientes y contraseña de la base viajaban en texto plano | `application-prod.properties` | `sslMode=${DB_SSL_MODE:PREFERRED}`; usar `REQUIRED` si la base es pública |
| 5 | Los errores internos (SQL, Hibernate) llegaban al navegador y no quedaba ningún log | Medio: expone la estructura interna y un ataque pasa inadvertido | 9 controllers, `Errores.java` (nuevo) | Las 89 excepciones se registran en el log y al cliente solo llegan mensajes escritos a propósito |
| 6 | Sin registro de intentos de login | Medio: no se detecta fuerza bruta | `AuthController.java` | Log de logins exitosos, fallidos y bloqueados, sin contraseñas y sin saltos de línea inyectados |
| 7 | CORS aceptaba cualquier `*.vercel.app` y el origen `null` | Medio | `SecurityConfig.java` | Solo las URLs exactas de `CORS_ALLOWED_ORIGINS` |
| 8 | Frontend sin encabezados de seguridad | Medio: sin CSP, un XSS podría robar el refresh token | `vercel.json` | CSP, HSTS, X-Frame-Options, nosniff, Referrer-Policy y Permissions-Policy |
| 9 | Dependencias con vulnerabilidades conocidas | Alto: `axios` y `react-router` tenían fallas publicadas | `package.json`, `package-lock.json` | `axios` 1.20.0, `react-router-dom` 7.18.4, `dompurify` y `vite` actualizados; `npm audit` de producción en 0 |

### Segunda revisión

| # | Problema | Riesgo | Dónde | Solución |
|---|---|---|---|---|
| 10 | Al crear o editar una cita o una historia clínica, la respuesta incluía al usuario completo y, con él, todas sus historias clínicas | Alto: la respuesta traía datos de salud de otros pacientes (≈289 KB por pedido) y se cortaba por recursión infinita | `Usuario.java`, `CitaController.java`, `HistoriaClinicaController.java` | `@JsonIgnore` en `Usuario.historiaClinicas`; las respuestas devuelven `CitaDTO` e `HistoriaClinicaDTO` |
| 13 | La historia clínica se recibía como entidad completa | Medio: un "crear" con `id` pisaba otra historia (y podía pasarla a otro paciente); el cliente podía fijar doctor y fechas; no había validación | `HistoriaClinicaController.java`, `HistoriaClinicaService.java`, `HistoriaClinicaRequest.java` (nuevo) | Se recibe un DTO solo con los campos clínicos, validado (textos de hasta 255 caracteres); id, doctor y fechas los pone el backend. Se eliminó `POST /crear-o-actualizar`, que el frontend no usaba |
| 15 | No quedaba registro de quién consultaba o modificaba datos clínicos | Medio: son datos sensibles según la Ley 18.331; sin registro no se puede investigar un acceso indebido | `AuditoriaInterceptor.java`, `RegistroAuditoria.java`, `WebConfig.java` (nuevos), `AdminController.java` | Tabla `auditoria` con usuario, acción, sección, paciente, ruta, resultado, IP y fecha de cada pedido a datos clínicos; el admin la consulta en `GET /api/admin/auditoria` |

También se corrigió el `.gitignore` de `odontologia/`, que apuntaba a una carpeta del frontend que ya no existe, y los errores de validación ahora le dicen al usuario qué campo corregir.

---

## Verificación

**Frontend.** Compila (`vite build`). Se probó con los nuevos encabezados de seguridad en Chromium (login, dashboard, pacientes, periodontograma, finanzas y usuarios) y la CSP no bloqueó nada. `npm audit --omit=dev` da 0 vulnerabilidades.

**Backend.** Compila y arranca con los cambios. Se probaron 17 casos contra una base de prueba y todos dieron el resultado esperado. Para confirmar que los problemas eran reales, se repitieron las mismas operaciones sobre la versión anterior:

| Prueba | Versión anterior | Versión actual |
|---|---|---|
| Respuesta al crear una historia clínica o una cita | ≈289 KB, cortada por recursión, con historias de otros pacientes | 300–400 bytes, solo los datos de lo creado |
| "Crear" una historia mandando `id=1` | Pisaba la historia 1 y la pasaba a otro paciente | Crea una historia nueva; la 1 queda intacta |
| Registro de accesos | No existía | Cada consulta y cambio queda registrado, filtrable por paciente o usuario |

Otros casos probados en la versión actual:

- El doctor de una historia nueva es siempre el usuario que inició sesión, aunque el pedido mande otro `usuario`.
- Un texto de 300 caracteres se rechaza con "Datos inválidos: El motivo de consulta no puede tener más de 255 caracteres".
- Una historia sin paciente se rechaza con "Datos inválidos: El paciente es requerido".
- Editar una historia (PUT) modifica la de la ruta, aunque el cuerpo traiga otro `id`.
- `POST /api/historia-clinica/crear-o-actualizar` ya no existe (405).
- Crear y editar citas devuelve solo los datos de la cita.
- El registro de auditoría no incluye el login ni las consultas al propio panel de admin.
- Consultar la auditoría sin iniciar sesión devuelve 401.

Ejemplo del registro de auditoría generado en las pruebas:

```
admin@aqua.test  CONSULTA      historia-clinica  paciente=1  GET   /api/historia-clinica/paciente/1/fechas  200
admin@aqua.test  CONSULTA      pacientes         paciente=1  GET   /api/pacientes/1                         200
admin@aqua.test  MODIFICACION  citas                         PUT   /api/citas/1                             200
admin@aqua.test  ALTA          historia-clinica              POST  /api/historia-clinica                    200
```

En las altas (POST), el paciente viaja en el cuerpo del pedido y no en la ruta, así que en esos registros `paciente` queda vacío. La ruta y la hora permiten igual reconstruir qué pasó.

---

## Pendientes

| # | Severidad | Problema | Dónde | Cómo corregirlo |
|---|---|---|---|---|
| 11 | Alta | Cualquier usuario aprobado puede borrar pacientes, y el borrado se lleva en cascada toda su historia clínica, odontogramas, presupuestos y citas | `Paciente.java` (`CascadeType.ALL`, `orphanRemoval`), `PacienteController.java` | Borrado solo para ADMIN, borrado lógico (marcar como inactivo) y backups de la base |
| 12 | Alta | El administrador no tiene forma de quitarle el acceso a un usuario ya aprobado | `AdminController.java` | Endpoint para desactivar usuarios que además cierre sus sesiones (sube `tokenVersion` y borra sus refresh tokens) |
| 14 | Media | Si en producción faltan `MAIL_USERNAME` / `MAIL_PASSWORD`, el registro igual funciona y los códigos de verificación se escriben en el log | `EmailService.java` | En el perfil `prod`, que el backend no arranque sin la configuración de mail |
| 16 | Media | Falta validación de entrada en el resto de los DTOs | Presupuesto, gastos, periodoncia, tratamientos, diagnósticos | `@Valid` con `@Size`, `@NotNull`, etc., como ya tienen paciente, cita e historia clínica |
| 17 | Media | Spring Boot 3.4.5 ya no recibe parches de seguridad | `pom.xml` | Actualizar a la última 3.5.x y probar |
| 18 | Baja | El refresh token (7 días) se guarda en `localStorage` | `config.js` | A futuro, cookie `HttpOnly`; mientras tanto la CSP reduce el riesgo |
| 19 | Baja | El registro responde "ese email ya tiene cuenta" | `RegistroService.java` | Responder igual en todos los casos |
| 20 | Baja | Con 3 contraseñas incorrectas la cuenta se bloquea 1 minuto | `LoginRateLimiter.java` | Subir a 5 intentos o bloquear por email + IP |
| 21 | Baja | Restos de código: migración de contraseñas en texto plano, dependencia H2 de la app de escritorio y `System.out.println` de depuración | `UsuarioService.java`, `pom.xml`, `DiagnosticoService.java` | Sacarlos |

---

## Antes del deploy

1. Resolver los pendientes 11, 12 y 14.
2. Actualizar Spring Boot (17).
3. Pasar el repositorio a privado. Railway y Vercel despliegan igual desde repos privados. Además, no reutilizar ninguna clave que haya aparecido en el historial de git.
4. Crear el esquema en la base de Railway antes del primer arranque, porque `ddl-auto=validate` no crea tablas. Aplicar también las migraciones de `odontologia/migraciones/`:
   - `2026-09-29_auth_roles_registro.sql`: roles, refresh tokens y registro.
   - `2026-10-16_auditoria.sql`: tabla de auditoría.
   - `2026-10-16_odontograma_mediumtext.sql`: amplía las columnas JSON del odontograma y el periodontograma (TEXT cortaba en 64 KB). Esta hay que aplicarla también en la base local de cada uno.
5. Que el usuario de base de la aplicación solo tenga permisos de INSERT y SELECT sobre la tabla `auditoria`, para que el registro no se pueda alterar.
6. Después del deploy, revisar en los logs de Railway que los logins muestren la IP real de cada cliente. Si todos muestran la misma IP, hay que configurar `server.tomcat.remoteip.internal-proxies`.

### Variables de entorno

| Dónde | Variable | Valor |
|---|---|---|
| Railway | `SPRING_PROFILES_ACTIVE` | `prod` (si falta, usa la configuración local) |
| Railway | `JWT_SECRET` | Clave nueva generada con `openssl rand -base64 32`; nunca la de desarrollo |
| Railway | `ADMIN_EMAIL` | Mail real del administrador |
| Railway | `CORS_ALLOWED_ORIGINS` | URL exacta del frontend en Vercel |
| Railway | `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` | Los de la base MySQL de Railway |
| Railway | `DB_SSL_MODE` | `REQUIRED` si `DB_HOST` es una dirección pública |
| Railway | `MAIL_USERNAME`, `MAIL_PASSWORD` | Gmail del consultorio y su contraseña de aplicación |
| Vercel | `VITE_API_URL` | `https://<backend>.up.railway.app/api` |

Si el frontend usa un dominio propio en lugar de `*.up.railway.app` para el backend, hay que agregarlo en `connect-src` de la CSP en `vercel.json`.

### Desarrollo local

Las credenciales locales van en `~/.consultorioAqua/config.properties` (en Windows, `C:\Users\<usuario>\.consultorioAqua\config.properties`), que queda fuera del repo:

```properties
DB_USER=root
DB_PASSWORD=tu-contraseña-de-mysql
ADMIN_EMAIL=tu-mail@ejemplo.com
JWT_SECRET=una-clave-generada-con-openssl-rand-base64-32
```

Sin `MAIL_USERNAME` / `MAIL_PASSWORD`, el código de verificación del registro se muestra en la consola del backend en lugar de enviarse por mail.
