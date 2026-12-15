# Receiptly local Docker environment

This Compose setup runs the Angular frontend, Spring Boot API, and MySQL 9.1 for local development. The API and database are not published to the host; the frontend is available at `http://localhost:4200`.

## Requirements

- Docker Desktop with the Linux container engine enabled
- Docker Compose v2 or newer
- A Gemini API key to enable receipt analysis

## Initial configuration

Do not create a real `.env` inside this repository or a OneDrive-synced directory. Copy the example to a private location outside both, then edit that copy:

```powershell
$envFile = Join-Path $env:LOCALAPPDATA 'Receiptly\receiptly-docker.env'
New-Item -ItemType Directory -Force (Split-Path $envFile) | Out-Null
Copy-Item .\.env.example $envFile
notepad $envFile
```

Replace every `CHANGE_ME` value with a unique, strong value. Keep the MySQL root password, application database password, JWT secret, and Gemini API key distinct. `JWT_SECRET` must contain at least 32 UTF-8 bytes. The local env file contains plaintext secrets: protect access to it and never commit or share it.

The `.env.example` contains placeholders only and cannot be used unchanged. `AI_ENABLED=true` requires a valid Gemini API key. To run without configuring Gemini, set `AI_ENABLED=false` and leave a non-empty placeholder for `GEMINI_API_KEY`; receipt-analysis routes will then be disabled.

## Start the services

From the repository root:

```powershell
docker compose --env-file "$envFile" up --build -d
```

Compose waits for MySQL's healthcheck before starting the API, and for the API's healthcheck before starting the frontend. The frontend is bound to `127.0.0.1` on `FRONTEND_PORT` (4200 by default).

## Verify

Check service state and health:

```powershell
docker compose --env-file "$envFile" ps
```

Open `http://localhost:4200`. The Nginx container serves Angular and proxies `/api/` to the API while preserving that prefix. Check the API through the same proxy:

```powershell
Invoke-WebRequest http://localhost:4200/api/health
```

The API health endpoint reports application availability; MySQL has a separate container healthcheck. No receipt-analysis request is needed to verify the proxy.

## Logs and rebuilds

View all logs or a single service:

```powershell
docker compose --env-file "$envFile" logs -f
docker compose --env-file "$envFile" logs -f api
docker compose --env-file "$envFile" logs -f mysql
docker compose --env-file "$envFile" logs -f frontend
```

Rebuild after changing source or Docker configuration:

```powershell
docker compose --env-file "$envFile" up --build -d
```

## Stop and preserve database contents

Stop and remove the containers and Compose network while retaining the named MySQL data volume:

```powershell
docker compose --env-file "$envFile" down
```

MySQL data is stored in the Compose-managed `mysql_data` volume at `/var/lib/mysql`. Restart with the same env file so its database credentials continue to match the initialized volume.

**Do not run `docker compose down -v` unless you intentionally want to permanently delete the Compose MySQL volume and its data.** Changing `MYSQL_DATABASE`, `DB_USERNAME`, or passwords in the env file does not reconfigure a volume that MySQL has already initialized.

This Compose stack uses its own Docker volume and does not connect to, migrate, or delete a MySQL installation running directly on Windows.
