# Receiptly database operations

## Schema migrations

Production uses Flyway and Hibernate schema validation. Migrations live in `receipt-analyzer-api/src/main/resources/db/migration`; Hibernate never updates the production schema.

- A new empty database applies `V1__baseline_schema.sql`, `V2__account_email_actions.sql`, `V3__EnsureReceiptMetadata`, and `V4__ai_daily_usage_quota.sql` during API startup.
- An existing Receiptly database with no Flyway history must be backed up and checked first. Set `DB_FLYWAY_BASELINE_ON_MIGRATE=true` for the first migration startup. Flyway records version 1 as the baseline, then applies later migrations. V2 checks for the email-verification column and token table, V3 adds missing optional receipt/product metadata columns without replacing existing values, and V4 creates the per-user daily AI quota table. This accommodates databases already run with the previous local `ddl-auto: update`.
- After the first successful migration, set `DB_FLYWAY_BASELINE_ON_MIGRATE=false` again. Never baseline an unknown or unrelated schema.
- `DB_MIGRATION_USERNAME` / `DB_MIGRATION_PASSWORD` are for schema changes. `DB_USERNAME` / `DB_PASSWORD` are the runtime account. Do not configure the application to use MySQL root.

The Compose MySQL initialization script creates a runtime user with only `SELECT`, `INSERT`, `UPDATE`, and `DELETE`, and a separate migration user with the additional DDL permissions required by Flyway. MySQL init scripts run only when the data directory is first initialized. On a database that already exists, review existing grants and update them under an administrator account before switching the application to the runtime user. Example grants for an existing database (replace names and enter passwords interactively; do not save credentials in this file):

```sql
REVOKE ALL PRIVILEGES, GRANT OPTION FROM 'receiptly_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE
    ON receipt_analyzer.* TO 'receiptly_app'@'%';

CREATE USER 'receiptly_migrator'@'%' IDENTIFIED BY '<unique migration password>';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, DROP, INDEX, REFERENCES
    ON receipt_analyzer.* TO 'receiptly_migrator'@'%';
```

Keep MySQL private to the application network or provider private network. Do not expose port 3306 to the public Internet.

## Backup and restore

Take a backup before the first Flyway migration, before changing database versions, and on a scheduled basis. Store backups encrypted and outside the repository and OneDrive. Keep the corresponding encryption key separate, restrict access, and periodically test restoration into an isolated database.

For the local Compose database, set `$envFile` to the private external environment file used to start Compose and choose a protected destination outside this repository:

```powershell
$backupFile = Join-Path $env:LOCALAPPDATA ("Receiptly\backups\receipt_analyzer-{0}.sql" -f (Get-Date -Format 'yyyyMMdd-HHmmss'))
New-Item -ItemType Directory -Force (Split-Path $backupFile) | Out-Null
docker compose --env-file "$envFile" exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysqldump --user=root --single-transaction --routines --triggers --hex-blob "$MYSQL_DATABASE"' > $backupFile
```

The dump contains personal receipt data. Encrypt it before transferring or storing it, and verify that the output file is non-empty.

To restore, stop API writes, take a fresh backup of the current target, then stream the chosen dump into the selected database:

```powershell
Get-Content -Raw $backupFile | docker compose --env-file "$envFile" exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql --user=root "$MYSQL_DATABASE"'
```

Start the API and verify health, account access, receipt counts, and representative receipt/product reads before returning the service to users. For production MySQL, use the provider's encrypted backup and point-in-time recovery procedures; test the provider-specific restore process in a separate database. Do not use `docker compose down -v` as a backup or restore step.
