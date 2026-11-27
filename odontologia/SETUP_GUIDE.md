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

Credenciales configuradas en `application.properties`: usuario `root`, contraseña `***REMOVED***`, puerto `3306`.
En local el esquema se crea solo con `ddl-auto=update`.

### Paso 2 — Variables y secretos

- `JWT_SECRET` (variable de entorno): string random en Base64 (`openssl rand -base64 32`). Sin ella el backend no arranca.
- Mail y bot de WhatsApp: se cargan en `~/.consultorioAqua/config.properties` (fuera del repo; lo importa `application.properties`). Ver los comentarios de `application.properties` para los nombres.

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

**El backend no arranca: "Falta configurar la variable de entorno JWT_SECRET"**
→ Definir `JWT_SECRET` (ver Paso 2).

**Error de CORS en dev**
→ Confirmar que `SecurityConfig.java` tenga `http://localhost:5173` en los origins permitidos (ya está configurado).

**MySQL: "Access denied"**
→ Verificar credenciales en `application.properties`. Por defecto: `root` / `***REMOVED***`.
