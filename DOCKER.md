# Receiptly Docker environments

`compose.yaml` is the local development stack. `compose.prod.yaml` is a hardened single-host production starting point with the API and MySQL un-published, segmented networks, a persistent MySQL volume, health checks, and read-only application containers. It still requires a trusted public TLS reverse proxy and a protected environment file.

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

Set the blank required values before starting the stack. Keep the MySQL root password, application database password, migration database password, and JWT secret distinct. Generate a JWT key with at least 32 random bytes (for example, `openssl rand -base64 48`). `JWT_SECRET` must contain at least 32 UTF-8 bytes. The local env file contains plaintext secrets: protect access to it and never commit or share it.

The `.env.example` contains blank required secrets and cannot be used unchanged. `AI_ENABLED=true` requires a valid Gemini API key. To run without configuring Gemini, set `AI_ENABLED=false` and leave `GEMINI_API_KEY` blank; receipt-analysis routes and Gemini auto-configuration will then be disabled. The API applies a persistent per-user daily quota (`AI_DAILY_QUOTA_PER_USER`, 20 by default) in addition to the per-IP minute limit. Validated requests count toward the daily quota even if the provider later fails.

Gemini calls use a 15-second HTTP timeout by default (`GEMINI_HTTP_TIMEOUT_MILLIS`) and disable automatic provider retries to avoid duplicate calls and unexpected cost. A malformed structured response may still trigger one deliberate correction request. Provider rate limits return HTTP 429; temporary provider failures/timeouts return HTTP 503.

## Gmail SMTP configuration

Receiptly sends branded HTML and plain-text email for account verification, password recovery, password-change confirmation, and security notices. Set `EMAIL_FLOWS_ENABLED=true` only after configuring Gmail SMTP and a reachable public HTTPS frontend URL. Existing accounts are kept verified; new registrations must verify their address before login when email flows are enabled.

To prepare Gmail delivery, first create the project's dedicated Gmail account manually and enable Google's 2-Step Verification. Generate an App Password in that Google account's security settings; do not use the account's normal password. App Password availability depends on Google's account/security eligibility. Never send the App Password to anyone or commit it.

Set these values in the private external env file:

- `MAIL_USERNAME`: the dedicated Gmail address used to authenticate.
- `MAIL_PASSWORD`: that account's Google App Password.
- `MAIL_FROM`: `Receiptly <your-account@gmail.com>`; use the authenticated Gmail address or an alias authorized in Gmail.
- `MAIL_HOST`: `smtp.gmail.com`.
- `MAIL_PORT`: `587` (SMTP with required STARTTLS).
- `APP_PUBLIC_URL`: the public frontend origin used by future account links. Keep the local value at `http://localhost:4200`; production must use the real HTTPS origin.

Keep these values in the external env file, not in application YAML or the repository. Gmail variables may remain empty during local development when email delivery is not being used. The production Spring profile requires them to be supplied by its runtime secret manager.

## MySQL migrations and backups

The API applies the checked-in Flyway migrations at startup and validates the JPA schema. Runtime SQL uses a restricted database account; migrations use a separate account. For an existing schema, baseline and migration safety, backup commands, restore steps, and privilege guidance are in [DATABASE.md](./DATABASE.md). MySQL initialization scripts do not run again for an already initialized data volume.

## Security settings

- Production must use the `prod` Spring profile, an exact HTTPS frontend origin in `APP_CORS_ALLOWED_ORIGINS`, and an HTTPS `APP_PUBLIC_URL`.
- The API enforces HTTPS based on trusted forwarded headers in production. The public reverse proxy must terminate TLS, overwrite forwarded headers, and keep the API port private; `/api/health` remains available for internal health checks.
- `AUTH_RATE_LIMIT_PER_MINUTE` and `AI_RATE_LIMIT_PER_MINUTE` control per-IP API request windows. The application limiter is process-local; a multi-instance deployment also needs equivalent limits at its shared reverse proxy or gateway.
- Logout removes the JWT from this browser. JWTs remain valid until their configured expiry (`JWT_EXPIRATION`, one hour by default); server-side token revocation is not part of the current JWT contract.

## Start the services

From the repository root:

```powershell
docker compose --env-file "$envFile" up --build -d
```

Compose waits for MySQL's healthcheck before starting the API, and for the API's healthcheck before starting the frontend. The frontend is bound to `127.0.0.1` on `FRONTEND_PORT` (4200 by default).

## Production Docker Compose

Use the production file only after filling the private env file with unique passwords, a strong JWT secret, the exact HTTPS frontend origin/URL, and the real Gmail/Gemini credentials required by the enabled features. Set `AI_ENABLED=false` to omit Gemini; set `EMAIL_FLOWS_ENABLED=false` only if account email flows are intentionally unavailable.

Start and inspect the production stack:

```powershell
docker compose --env-file "$envFile" -f .\compose.prod.yaml up --build -d
docker compose --env-file "$envFile" -f .\compose.prod.yaml ps
```

Only the frontend is published, bound to loopback by default (`FRONTEND_BIND_ADDRESS=127.0.0.1`) for a host TLS proxy. The production Compose default is port 8081 when `FRONTEND_PORT` is unset; the example env file sets 4200 for local development, so choose the port your host proxy will use. MySQL and the API have no host port. The host proxy must overwrite untrusted `X-Forwarded-*` headers and forward the original HTTPS scheme; the frontend Nginx passes that scheme to the API. Do not expose the frontend port directly to the Internet or trust client-supplied forwarding headers.

The production file uses a dedicated persistent volume named `receiptly-production-mysql-data`; it does not reuse the local Compose volume. Never use `docker compose down -v` on production data. Compose environment variables are not a full secrets manager: inject secrets through the platform's secret facility for multi-host or managed production deployments, and keep the external env file private if using single-host Compose.

This file is a single-host baseline, not a substitute for a managed database, TLS proxy, monitoring, or tested disaster recovery. Before production, configure encrypted off-host backups and test restore and rollback procedures from [DATABASE.md](./DATABASE.md).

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
