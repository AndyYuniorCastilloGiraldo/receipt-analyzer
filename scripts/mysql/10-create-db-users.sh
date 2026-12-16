#!/bin/bash
set -euo pipefail

validate_identifier() {
    if [[ ! "$1" =~ ^[A-Za-z0-9_]+$ ]]; then
        echo "MySQL database and user names may contain only letters, numbers, and underscores." >&2
        exit 1
    fi
}

sql_quote() {
    local value="${1//\\/\\\\}"
    value="${value//\'/\'\'}"
    printf '%s' "$value"
}

validate_identifier "${MYSQL_DATABASE:?MYSQL_DATABASE is required}"
validate_identifier "${DB_USERNAME:?DB_USERNAME is required}"
validate_identifier "${DB_MIGRATION_USERNAME:?DB_MIGRATION_USERNAME is required}"

if [[ "$DB_USERNAME" == "$DB_MIGRATION_USERNAME" ]]; then
    echo "The application and migration database users must be different." >&2
    exit 1
fi

if [[ -z "${DB_PASSWORD:-}" || -z "${DB_MIGRATION_PASSWORD:-}" || -z "${MYSQL_ROOT_PASSWORD:-}" ]]; then
    echo "MySQL root, application, and migration passwords must be configured." >&2
    exit 1
fi

app_password="$(sql_quote "$DB_PASSWORD")"
migration_password="$(sql_quote "$DB_MIGRATION_PASSWORD")"

MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql --protocol=socket --user=root --database="$MYSQL_DATABASE" <<SQL
CREATE USER IF NOT EXISTS '${DB_USERNAME}'@'%' IDENTIFIED BY '${app_password}';
ALTER USER '${DB_USERNAME}'@'%' IDENTIFIED BY '${app_password}';
GRANT SELECT, INSERT, UPDATE, DELETE ON \`${MYSQL_DATABASE}\`.* TO '${DB_USERNAME}'@'%';

CREATE USER IF NOT EXISTS '${DB_MIGRATION_USERNAME}'@'%' IDENTIFIED BY '${migration_password}';
ALTER USER '${DB_MIGRATION_USERNAME}'@'%' IDENTIFIED BY '${migration_password}';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, DROP, INDEX, REFERENCES
    ON \`${MYSQL_DATABASE}\`.* TO '${DB_MIGRATION_USERNAME}'@'%';
SQL
