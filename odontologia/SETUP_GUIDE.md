# Guía de Setup — Consultorio Odontológico AQUA

La app es **web**: backend Spring Boot + frontend React (Vite). En producción el frontend va en Vercel y el backend en Railway.

---

## Estructura del repositorio

```
odontologia/                        ← raíz del repo
├── src/                            ← Backend Spring Boot (Java 17)
│   └── main/resources/
│       ├── application.properties      ← perfil por defecto (MySQL)
│       ├── application-dev.properties  ← perfil dev (MySQL local, logs verbose)
│       └── application-prod.properties ← perfil prod (Railway)
├── fronendvite/consultorioOdontologicoAqua/ ← Frontend React + Vite
│   └── src/            ← código React
├── migraciones/        ← SQL a aplicar en producción (donde ddl-auto no crea el esquema)
└── pom.xml
```

---

## Desarrollo local

### Requisitos previos

| Herramienta | Versión mínima | Descarga |
|-------------|---------------|---------|
| Java JDK    | 17            | https://adoptium.net |
| Node.js     | 18            | https://nodejs.org |
| MySQL       | 8             | https://dev.mysql.com/downloads/ |
| Git         | cualquiera    | https://git-scm.com |

### Paso 1 — Base de datos MySQL

```sql
CREATE DATABASE consultorio_aqua CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Las credenciales de MySQL no están en el repo: se pasan por variables de entorno (Paso 2).
En local el esquema se crea solo con `ddl-auto=update`.

### Paso 2 — Variables y secretos

Ningún secreto vive en el repo. Toda la configuración sensible se lee de variables de entorno y **el backend no arranca si falta una obligatoria** (`ValidadorConfiguracion` dice cuáles faltan). La lista completa, con valores de ejemplo, está en `.env.example`.

| Variable | Obligatoria | Qué es |
|---|---|---|
| `DB_URL` | solo en prod | JDBC de MySQL. En local tiene valor por defecto (`localhost:3306/consultorio_aqua`) |
| `DB_USERNAME` / `DB_PASSWORD` | sí | usuario y contraseña de MySQL |
| `JWT_SECRET` | sí | clave de firma de los JWT: `openssl rand -base64 64` |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | sí | cuenta de Gmail y su "contraseña de aplicación" |
| `WHATSAPP_VERIFY_TOKEN`, `WHATSAPP_ACCESS_TOKEN`, `WHATSAPP_PHONE_NUMBER_ID`, `WHATSAPP_APP_SECRET` | sí | bot de WhatsApp (Meta) |
| `ADMIN_EMAIL` | no | mails de administradores, separados por coma |
| resto (`WHATSAPP_*`, `RECORDATORIOS_*`, `APP_ZONA_HORARIA`, ...) | no | tienen valor por defecto |

**En local**, cualquiera de estas opciones (no se suben a GitHub):
1. Copiar `.env.example` a `.env` (en `odontologia/`, al lado del `pom.xml`) y completar los valores. Spring lo lee solo al arrancar desde esa carpeta.
2. Ponerlas en `~/.consultorioAqua/config.properties` con el formato `NOMBRE=valor`.
3. Variables de entorno del sistema (PowerShell: `setx JWT_SECRET "..."`, y abrir una terminal nueva).

**En Railway (backend):** proyecto → servicio del backend → *Variables* → cargar todas las obligatorias, más `SPRING_PROFILES_ACTIVE=prod`. `DB_URL` se arma con los datos del plugin de MySQL de Railway: `jdbc:mysql://<MYSQLHOST>:<MYSQLPORT>/<MYSQLDATABASE>?useSSL=false&serverTimezone=UTC`.

**En Vercel (frontend):** proyecto → *Settings* → *Environment Variables* → `VITE_API_URL=https://<backend>.up.railway.app/api` (ver `fronendvite/consultorioOdontologicoAqua/.env.example`). Es la única variable del frontend y no es secreta: todo lo que empieza con `VITE_` termina en el JavaScript público.

### Paso 3 — Backend (Terminal 1)

```bash
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

Queda escuchando en `http://localhost:8080`.

### Paso 4 — Frontend (Terminal 2)

```bash
cd fronendvite/consultorioOdontologicoAqua
npm install
npm run dev
```

Abrir `http://localhost:5173` en el navegador.

---

## Comandos útiles

```bash
# Frontend
npm run dev       # servidor de desarrollo (http://localhost:5173)
npm run build     # build de producción → dist/
npm run lint      # ESLint

# Backend
./mvnw spring-boot:run                                   # perfil default (MySQL)
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev    # perfil dev (más logs)
./mvnw test                                              # tests
./mvnw package -DskipTests                               # JAR sin tests
```

---

## Puertos y CORS

- Backend: `8080`
- Frontend dev: `5173`
- CORS permitido para: `localhost:5173`, `localhost:3000` y los dominios de Vercel/Railway.

---

## Problemas comunes

**El backend no arranca: "Faltan variables de entorno obligatorias: ..."**
→ Definir las variables que nombra el mensaje (ver Paso 2).

**Error de CORS en dev**
→ Confirmar que `SecurityConfig.java` tenga `http://localhost:5173` en los origins permitidos (ya está configurado).

**MySQL: "Access denied"**
→ Revisar `DB_USERNAME` / `DB_PASSWORD` (ver Paso 2).
