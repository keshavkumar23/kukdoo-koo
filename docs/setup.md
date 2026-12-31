# kukdoo-koo: Local setup

Everything runs on your machine: Oracle Database Free in a container, the Spring Boot backend, and the Angular dev server.

## 1. Prerequisites (one-time)

| Tool | Version used | Install |
|---|---|---|
| macOS on Apple Silicon | 26.x | (Intel and Linux work too; use the same commands) |
| Homebrew | any | https://brew.sh |
| JDK | 25 or newer (27 is installed) | `brew install openjdk@25` if you need one |
| Node.js | 26 | already installed |
| Corepack | 0.36 (global) | provides `yarn` and honours the `packageManager` field (Yarn 4.19) |
| Colima + Docker CLI + Compose | Colima 0.x, Compose 5.x | `brew install colima docker docker-compose` |

You don't need a global Maven. The backend ships the Maven Wrapper (`./mvnw`).

Docker Compose plugin path (already done on this machine): `~/.docker/config.json` contains
```json
{ "cliPluginsExtraDirs": ["/opt/homebrew/lib/docker/cli-plugins"] }
```

Testcontainers needs to find the Colima socket (already done on this machine): `~/.testcontainers.properties` contains
```properties
docker.host=unix:///Users/<you>/.colima/default/docker.sock
```

## 2. Configuration

```bash
cd kukdoo-koo
cp .env.example .env      # already created with random secrets on this machine
```

`.env` is git-ignored. Both `compose.yaml` and the backend (`spring.config.import`) read it.

| Variable | Used by | Notes |
|---|---|---|
| `ORACLE_SYS_PASSWORD` | Oracle container | SYS/SYSTEM password |
| `KUKDOO_DB_USER` / `KUKDOO_DB_PASSWORD` | container + backend | the container creates this schema user (`KUKDOO_KOO`) in `FREEPDB1` on first start |
| `KUKDOO_DB_URL` | backend | `jdbc:oracle:thin:@localhost:1521/FREEPDB1` |
| `KUKDOO_ADMIN_USERNAME` / `KUKDOO_ADMIN_PASSWORD` | backend | your login, created on the backend's first start (BCrypt-hashed). Changing it later doesn't update an existing user |
| `KUKDOO_ADMIN_DISPLAY_NAME` | backend | shown in greetings |
| `KUKDOO_REMEMBER_ME_KEY` | backend | at least 32 random characters. The backend refuses to start without it |
| `KUKDOO_CORS_ALLOWED_ORIGINS` | backend | leave empty for local dev (the Angular proxy keeps everything same-origin) |
| `KUKDOO_VAPID_*` | backend | Phase 6 (Web Push) |

## 3. Start everything

```bash
# 1) Container runtime (after a reboot)
colima start --cpu 4 --memory 6 --vm-type vz --arch aarch64

# 2) Database (first start takes about 1 minute; data persists in the `oracle-data` volume)
cd kukdoo-koo
docker compose up -d
docker compose ps           # wait for "healthy"

# 3) Backend on http://localhost:8080 (applies Flyway migrations automatically)
cd kukdoo-koo-backend
./mvnw spring-boot:run

# 4) Frontend on http://localhost:4200 (in another terminal)
cd kukdoo-koo-frontend
yarn install                # first time only
yarn start
```

Open http://localhost:4200 and log in with `KUKDOO_ADMIN_USERNAME` / `KUKDOO_ADMIN_PASSWORD` from `.env`.

Stop: `Ctrl+C` the backend and frontend, `docker compose stop`, and optionally `colima stop`.

## 4. Tests

```bash
cd kukdoo-koo-backend && ./mvnw test        # unit + integration (starts a throwaway Oracle container)
cd kukdoo-koo-frontend && yarn test:ci      # Vitest unit tests
```

Backend integration tests use Testcontainers with the same `gvenzl/oracle-free:23-slim-faststart` image. They need about 2.5 GB of free VM memory on top of the dev database, which is why Colima runs with 6 GB.

## 5. Build

```bash
cd kukdoo-koo-backend && ./mvnw package     # target/kukdoo-koo-backend-0.0.1-SNAPSHOT.jar
cd kukdoo-koo-frontend && yarn build        # dist/kukdoo-koo-frontend/browser
```

## 6. Database access

```bash
docker exec -it kukdoo-koo-oracle sqlplus KUKDOO_KOO/"$KUKDOO_DB_PASSWORD"@FREEPDB1
```
Or connect any SQL client to `localhost:1521`, service `FREEPDB1`, user `KUKDOO_KOO`.

Schema changes go **only** through new Flyway files in `kukdoo-koo-backend/src/main/resources/db/migration` (`V2__description.sql`, …). Never edit an applied migration.

Reset the database completely (deletes all data): `docker compose down -v && docker compose up -d`.

See [troubleshooting.md](troubleshooting.md) if something doesn't start.
