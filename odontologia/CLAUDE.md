# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Consultorio Odontológico AQUA — a dental clinic management web app. Monorepo with two independent runtimes that must run simultaneously:

- **Backend**: Spring Boot 3.4.5 (Java 17/18) — REST API on `http://localhost:8080`
- **Frontend**: React 19 + Vite — served on `http://localhost:5173` in dev
- **Deploy**: frontend on Vercel, backend on Railway. There is no desktop/Electron version anymore — do not reintroduce it.

## Commands

### Backend (run from repo root)
```bash
./mvnw spring-boot:run          # start backend
./mvnw test                     # run all tests
./mvnw test -Dtest=ClassName    # run single test class
./mvnw package                  # build JAR
```

### Frontend (run from `fronendvite/consultorioOdontologicoAqua/`)
```bash
npm run dev              # Vite dev server (http://localhost:5173)
npm run build            # production build → dist/
npm run lint             # ESLint
```

## Architecture

### Data flow (per patient)
`Paciente` is the root entity. All clinical data hangs off it:
- `HistoriaClinica` → clinical history form
- `Odontograma` → tooth-by-tooth chart
- `Periodontograma` / `Periodoncia` → periodontal data
- `FichaEndodoncia` → endodontic record per tooth (FDI number); multi-choice fields stored as comma-separated codes validated in `FichaEndodonciaService`
- `FichaOrtodoncia` → one orthodontic record per patient (free text); its photos/imaging are `AnexoPaciente` rows with a `categoria` (null = clinical-history attachments)
- `ActividadPaciente` → which area had saved changes for a patient on which day; written automatically by `RegistroActividadListener` (JPA listener on every `DelPaciente` entity) and shown in the clinical-history timeline by the date of each appointment. Add new per-patient entities to `ActividadPacienteService.areaDe`
- `Diagnostico` → diagnoses
- `Tratamiento` → treatments
- `Presupuesto` → budget (links `Tratamiento` via `TratamientoPresupuesto` join entity)
- `Cita` → appointments (also linked to `Usuario`)
- `Gasto` → clinic expenses (financial control, not per-patient)

### Backend layers
Standard Spring layering: `Controller → Service → Repository (JPA)`.  
All entity↔DTO conversions go through `service/util/DTOConverter.java` — add new conversions there, not inline in services.

### Frontend routing
Routes are defined in `src/App.jsx`. `ProtectedRoute` takes the allowed `roles` and redirects a user to their own view if the role doesn't match (it only adapts the UI; the backend enforces authorization):
- `/admin/*` (ADMIN only): `AdminLayout` with `usuarios` (account management) and `supervision` (global read-only view).
- `/dashboard/*` (USER only): all clinic functionality (patients, appointments, clinical history, finances, schedules).
- `/cambiar-password`: password change for the logged-in user, both voluntary ("Contraseña" button in the dashboard header, "Cambiar contraseña" in /admin) and forced after a manual account creation or an admin reset (temporary password).
- `/recuperar-password` (public): "forgot password" — a 6-digit code is emailed (`RecuperacionPasswordService`, `/api/auth/recuperar` and `/api/auth/recuperar/confirmar`); requesting a code always answers the same so it doesn't reveal which emails have an account.
- `/register` is the sign-up flow (email code + admin approval).
After login, `rutaInicio()` in `src/config.js` sends ADMIN to `/admin` and USER to `/dashboard`.

### API communication
All frontend HTTP calls use Axios via `buildApiUrl()` from `src/config.js`. That function reads `VITE_API_URL` env var or falls back to `http://localhost:8080/api`. Do not hardcode API URLs anywhere else.

### Security
`SecurityConfig.java` — CSRF disabled (REST API). Every endpoint requires a JWT (30 min, renewed with a refresh token) except `/api/auth/**`, the WhatsApp webhook `/api/whatsapp/webhook` (validated by Meta's HMAC signature) and the public legal pages `/privacidad.html`, `/eliminacion-datos.html`. Role model: **ADMIN administers the application, it does not use the clinic**. `/api/admin/**` is ADMIN only; every other `/api/**` endpoint (patients, appointments, clinical history, schedules...) is USER only, so an ADMIN gets 403 there. `/api/admin/supervision/**` is read-only: only GET is allowed and any other method is rejected (`denyAll`) even for an ADMIN. Opening a patient or a clinical history detail from Supervision writes an `AuditoriaAdmin` row (admin, timestamp, data type, id), listed at `GET /api/admin/supervision/auditoria`. Deactivated users (`usuarios.activo = false`, logical deletion) can't log in and their JWT/refresh tokens stop working; a user with `debeCambiarPassword` can only call `/api/auth/**` until they change it. Passwords use BCrypt. Required env vars (DB, `JWT_SECRET`, mail, WhatsApp) are checked at startup by `ValidadorConfiguracion`; the app refuses to start if one is missing. CORS allows `localhost:5173`, `localhost:3000`, and the production Railway/Vercel domains.

## Database
MySQL on `localhost:3306`, database `consultorio_aqua`.  
Credentials and secrets come from env vars (see .env.example); never commit real values.  
`ddl-auto=update` locally (schema auto-updated on startup); production uses `validate`, so schema changes need a SQL file in `migraciones/` applied before deploying.

## Key constraints
- Web only: the Electron desktop version was removed (Nov 2026).
- Registration: `/register` asks for full name, email and password (min 5); the email is validated with a 6-digit code and an admin approves the account (`RegistroService`). Approved accounts are USER.
- Account management (`AdminUsuarioService`, `/api/admin/usuarios`): an admin can't deactivate themselves or remove their own ADMIN role, and there must always be at least one active ADMIN. Users are never hard-deleted (keeps their appointments and clinical histories).
- Supervision (`SupervisionService`, `/api/admin/supervision`) is GET-only and must stay read-only; conversions go in `DTOConverter`.
- Production schema changes go in `migraciones/` (Railway uses `ddl-auto=validate`).
- Clinical history is per appointment (`historia_clinica.cita_id`, one per cita). Appointments can't be in the past nor overlap (30-min slots from `HorarioAtencion`).
- Changes per release are logged in `CAMBIOS.md` — add an entry when shipping.
- **Never commit secrets**: no passwords, tokens, API keys, JWT secrets, app secrets, SMTP credentials or URLs with user:password — not in code, `.properties`, docs, examples, tests or commit messages. They only live in env vars / the local `.env` (git-ignored); `.env.example` holds names with empty or fake values. Before committing, check the diff for secrets; if one was committed, stop and tell the user (it has to be rotated, and the history cleaned).
- Never `git push --force` (the history was rewritten in Dec 2026 to remove leaked secrets; an old clone would push them back).
- Do not add Co-Authored-By or any Claude attribution to commit messages or PRs.
- No emojis anywhere user-facing (UI text, CSS `content`, emails, WhatsApp bot messages): the owner finds them too "AI-looking". Use plain words instead (e.g. "Fecha:" rather than a calendar icon).
- No descriptive subtitles under page titles ("Gestión y seguimiento de..."). Explanations go in the page's introduction tour instead: every screen has a `BotonIntroduccion` next to its title (`src/Components/Introduccion/`, steps in `pasos.js`); add one when creating a new screen.
- No success messages after saving/updating/deleting ("... guardado exitosamente", "Cambios guardados", etc.): on success just clear any previous message, close the modal or navigate. Only show errors, and info the user actually needs (e.g. "le enviamos una contraseña temporal por mail").
