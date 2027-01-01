# kukdoo-koo: Troubleshooting

### `Cannot connect to the Docker daemon`
Colima isn't running: `colima start`. Check it with `colima status` and `docker ps`.

### `docker: 'compose' is not a docker command`
The Compose plugin path is missing from `~/.docker/config.json`. See [setup.md §1](setup.md#1-prerequisites-one-time).

### Oracle container keeps restarting or is never "healthy"
- `docker compose logs -f oracle`
- Out of memory: Oracle Free needs about 2 GB. Check `docker info --format '{{.MemTotal}}'` and restart Colima with more memory: `colima stop && colima start --memory 6`.

### Backend: `KUKDOO_REMEMBER_ME_KEY must be set…`
`.env` is missing or wasn't found. The backend looks for `../.env` and `./.env` relative to the folder you start it from, so run `./mvnw spring-boot:run` from `kukdoo-koo-backend/`.

### Backend: `No user exists yet: set KUKDOO_ADMIN_USERNAME and KUKDOO_ADMIN_PASSWORD`
First start with an empty database needs both variables in `.env`.

### Backend: `ORA-12514` / `ORA-12541` / connection refused
The database isn't up yet or the URL is wrong. Wait for `docker compose ps` to show healthy, and check that `KUKDOO_DB_URL` uses service `FREEPDB1`.

### Backend: `ORA-01017 invalid username/password`
Usually `.env` was replaced (for example by copying `.env.example` over it) or `KUKDOO_DB_PASSWORD` was edited. The container creates the `KUKDOO_KOO` user only the **first** time the volume is initialised. If you changed `KUKDOO_DB_PASSWORD` afterwards, either change it back, or reset the volume (deletes data): `docker compose down -v && docker compose up -d`.

### Backend: Hibernate `Schema-validation: missing column/table`
An entity changed without a matching Flyway migration. Add `V<n>__….sql`; never edit applied migrations.

### Integration tests: `Could not find a valid Docker environment`
`~/.testcontainers.properties` must point at the Colima socket (see setup.md), and Colima must be running.

### Integration tests: container `OOMKilled`
The dev database and the test database together need about 5 GB. Run Colima with `--memory 6`, or stop the dev DB during tests: `docker compose stop`.

### Login page: "Can't reach the kukdoo-koo server"
The backend isn't running on :8080, or you opened the built app without the proxy. Use `yarn start` (it proxies `/api` and `/actuator`).

### Login always says 403
The CSRF cookie was blocked or is stale. The app fetches a fresh token automatically and retries once. If it persists, clear cookies for `localhost:4200`.

### `yarn` reports version 1.22 inside the frontend folder
Corepack isn't active. Run `npm i -g corepack && corepack enable`. The frontend pins Yarn 4.19 in `package.json → packageManager`.
