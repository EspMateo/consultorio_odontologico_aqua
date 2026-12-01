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
- `Diagnostico` → diagnoses
- `Tratamiento` → treatments
- `Presupuesto` → budget (links `Tratamiento` via `TratamientoPresupuesto` join entity)
- `Cita` → appointments (also linked to `Usuario`)
- `Gasto` → clinic expenses (financial control, not per-patient)

### Backend layers
Standard Spring layering: `Controller → Service → Repository (JPA)`.  
All entity↔DTO conversions go through `service/util/DTOConverter.java` — add new conversions there, not inline in services.

### Frontend routing
Routes are defined in `src/App.jsx`. Everything under `/dashboard` is protected by `ProtectedRoute` (checks localStorage for user session). `/register` is the sign-up flow (email code + admin approval).

### API communication
All frontend HTTP calls use Axios via `buildApiUrl()` from `src/config.js`. That function reads `VITE_API_URL` env var or falls back to `http://localhost:8080/api`. Do not hardcode API URLs anywhere else.

### Security
`SecurityConfig.java` — CSRF disabled (REST API). Every endpoint requires a JWT (30 min, renewed with a refresh token) except `/api/auth/**`, the WhatsApp webhook `/api/whatsapp/webhook` (validated by Meta's HMAC signature) and the public legal pages `/privacidad.html`, `/eliminacion-datos.html`. `/api/admin/**` is ADMIN only. Passwords use BCrypt. Required env vars (DB, `JWT_SECRET`, mail, WhatsApp) are checked at startup by `ValidadorConfiguracion`; the app refuses to start if one is missing. CORS allows `localhost:5173`, `localhost:3000`, and the production Railway/Vercel domains.

## Database
MySQL on `localhost:3306`, database `consultorio_aqua`.  
Credentials and secrets come from env vars (see .env.example); never commit real values.  
`ddl-auto=update` — schema is auto-updated on startup, no migration files.

## Key constraints
- Web only: the Electron desktop version was removed (Nov 2026).
- Registration: `/register` asks for full name, email and password (min 5); the email is validated with a 6-digit code and an admin approves the account (`RegistroService`).
- Clinical history is per appointment (`historia_clinica.cita_id`, one per cita). Appointments can't be in the past nor overlap (30-min slots from `HorarioAtencion`).
- Changes per release are logged in `CAMBIOS.md` — add an entry when shipping.
- Do not add Co-Authored-By or any Claude attribution to commit messages or PRs.
